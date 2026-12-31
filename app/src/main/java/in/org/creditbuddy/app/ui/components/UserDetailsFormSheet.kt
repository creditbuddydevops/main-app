package `in`.org.creditbuddy.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.data.AuthManager
import `in`.org.creditbuddy.app.data.UserEntity
import `in`.org.creditbuddy.app.data.WhatsAppOtpRepository
import `in`.org.creditbuddy.app.theme.*
import `in`.org.creditbuddy.app.utils.RateLimiter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailsFormSheet(
    initialUser: UserEntity,
    onSaveProfile: (name: String, phone: String, email: String, dob: String) -> Unit,
    onLinkGoogleAccount: (idToken: String, onResult: (String?, String?) -> Unit) -> Unit = { _, cb -> cb(null, null) },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val coroutineScope = rememberCoroutineScope()

    var name by remember(initialUser.id) {
        mutableStateOf(initialUser.name.takeIf { it.isNotBlank() && it != "Member" } ?: "")
    }
    var phone by remember(initialUser.id) { mutableStateOf(initialUser.phone) }
    var email by remember(initialUser.id) { mutableStateOf(initialUser.email) }
    var dobDisplay by remember(initialUser.id) { mutableStateOf("") }
    var dobIso by remember(initialUser.id) { mutableStateOf("") }
    var dobAgeYears by remember(initialUser.id) { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }

    val hasInitialPhone = initialUser.phone.filter { it.isDigit() }.length >= 10
    val hasInitialEmail = initialUser.email.contains("@")
    var isPhoneVerified by remember(initialUser.id) { mutableStateOf(hasInitialPhone) }
    var isEmailBound by remember(initialUser.id) { mutableStateOf(hasInitialEmail) }
    var isLinkingGoogle by remember { mutableStateOf(false) }
    var linkError by remember { mutableStateOf<String?>(null) }

    val googleLinkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                isLinkingGoogle = true
                linkError = null
                onLinkGoogleAccount(idToken) { linkedEmail, err ->
                    isLinkingGoogle = false
                    if (!linkedEmail.isNullOrBlank()) {
                        email = linkedEmail
                        isEmailBound = true
                    } else if (!err.isNullOrBlank()) {
                        linkError = err
                    }
                }
            }
        } catch (_: Exception) {
            isLinkingGoogle = false
            linkError = "Google sign-in cancelled."
        }
    }

    val calendar18YearsAgo = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { add(Calendar.YEAR, -18) }
    }
    val maxSelectableDateMs = remember { calendar18YearsAgo.timeInMillis }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = maxSelectableDateMs,
        initialDisplayMode = DisplayMode.Picker,
        yearRange = 1940..calendar18YearsAgo.get(Calendar.YEAR),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxSelectableDateMs
            override fun isSelectableYear(year: Int): Boolean = year <= calendar18YearsAgo.get(Calendar.YEAR)
        }
    )

    val isEmailValid = remember(email) {
        val e = email.trim()
        e.contains("@") && e.contains(".") && e.length >= 6
    }

    var otpSent by remember { mutableStateOf(false) }
    var enteredOtp by remember { mutableStateOf("") }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var otpErrorMessage by remember { mutableStateOf<String?>(null) }
    var countdown by remember { mutableIntStateOf(0) }
    var remainingToday by remember(phone, otpSent) {
        mutableIntStateOf(if (phone.length == 10) RateLimiter.getRemainingOtpRequests(phone) else 3)
    }

    val sheetBg = if (palette.isDark) BrandCarbon else CanvasLight
    val cardBg = if (palette.isDark) SurfaceDark else BrandWhite
    val accentInk = if (palette.isDark) BrandLime else BrandCarbon

    LaunchedEffect(otpSent, countdown) {
        if (otpSent && countdown > 0) {
            delay(1000)
            countdown--
        }
    }

    LaunchedEffect(phone) {
        if (phone.length == 10) {
            countdown = RateLimiter.getCooldownSeconds(phone)
            remainingToday = RateLimiter.getRemainingOtpRequests(phone)
        }
    }

    fun requestOtp() {
        if (phone.length != 10 || isSendingOtp || countdown > 0) return
        val check = RateLimiter.canRequestOtp(phone)
        if (!check.first) {
            otpErrorMessage = check.second
            remainingToday = RateLimiter.getRemainingOtpRequests(phone)
            return
        }
        isSendingOtp = true
        otpErrorMessage = null
        coroutineScope.launch {
            val res = WhatsAppOtpRepository.sendWhatsAppOtp(phone)
            isSendingOtp = false
            res.onSuccess {
                otpSent = true
                enteredOtp = ""
                countdown = RateLimiter.getCooldownSeconds(phone).coerceAtLeast(60)
                remainingToday = RateLimiter.getRemainingOtpRequests(phone)
            }.onFailure { err ->
                otpErrorMessage = err.localizedMessage ?: "Unable to send OTP."
                remainingToday = RateLimiter.getRemainingOtpRequests(phone)
            }
        }
    }

    val canDismiss = hasInitialPhone && hasInitialEmail
    val headingText = when {
        hasInitialEmail && !isPhoneVerified -> "Bind mobile number"
        hasInitialPhone && !hasInitialEmail -> "Bind email or Google"
        else -> "Complete your profile"
    }

    ModalBottomSheet(
        onDismissRequest = { if (canDismiss) onDismiss() },
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BrandLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = BrandCarbon,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = headingText,
                            color = palette.textPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "One-time setup to keep your account recoverable",
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Name (always clear and saved to Firestore + Firebase Auth)
            Text(
                text = "Full name",
                color = palette.textSecondary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Enter your full name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentInk,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Email / Google Binding Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .border(
                        width = 1.dp,
                        color = if (isEmailValid) BrandLime else palette.border,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Email / Google account",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = if (isEmailValid) "Ready" else "Required",
                        backgroundColor = if (isEmailValid) BrandLime else BrandPurple,
                        textColor = BrandCarbon
                    )
                }

                if (hasInitialEmail || isEmailBound) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = palette.limeTextOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = email,
                            color = palette.textPrimary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim() },
                        placeholder = { Text("Enter your email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentInk,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .pressScale(enabled = !isLinkingGoogle) {
                                linkError = null
                                val client = AuthManager.getGoogleSignInClient(context)
                                googleLinkLauncher.launch(client.signInIntent)
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLinkingGoogle) "Linking Google..." else "Link Google account",
                            color = BrandCarbon,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    linkError?.let { err ->
                        Text(text = err, color = SemanticDangerSoft, fontFamily = BodyFontFamily, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mobile WhatsApp OTP Verification Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .border(
                        width = 1.dp,
                        color = if (isPhoneVerified) BrandLime else palette.border,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mobile number (OTP)",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = if (isPhoneVerified) "Verified" else "Required",
                        backgroundColor = if (isPhoneVerified) BrandLime else BrandPurple,
                        textColor = BrandCarbon
                    )
                }

                if (isPhoneVerified) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.limeTextOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "+91 ${phone.filter { it.isDigit() }.takeLast(10)} verified",
                            color = palette.textPrimary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else if (!otpSent) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { c -> c.isDigit() }.take(10)
                            otpErrorMessage = null
                        },
                        placeholder = { Text("10-digit WhatsApp number") },
                        prefix = {
                            Text("+91 ", color = palette.limeTextOnSurface, fontWeight = FontWeight.Bold)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentInk,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    if (phone.length == 10) {
                        Text(
                            text = "$remainingToday OTP request${if (remainingToday == 1) "" else "s"} left today (60s cooldown)",
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .pressScale(enabled = phone.length == 10 && !isSendingOtp && countdown == 0 && remainingToday > 0) {
                                requestOtp()
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (phone.length == 10 && countdown == 0 && remainingToday > 0) BrandLime
                                else (if (palette.isDark) SurfaceDarkAlt else BorderLight)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isSendingOtp -> "Sending OTP..."
                                countdown > 0 -> "Wait ${countdown}s"
                                remainingToday == 0 -> "Daily limit reached"
                                else -> "Send 6-digit WhatsApp OTP"
                            },
                            color = if (phone.length == 10 && countdown == 0 && remainingToday > 0) BrandCarbon else palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Code sent to +91 $phone",
                            color = palette.textPrimary,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Change",
                            color = palette.purpleTextOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                otpSent = false
                                enteredOtp = ""
                                otpErrorMessage = null
                            }
                        )
                    }

                    BasicTextField(
                        value = enteredOtp,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(6)
                            enteredOtp = digits
                            if (digits.length == 6 && !isVerifyingOtp) {
                                isVerifyingOtp = true
                                coroutineScope.launch {
                                    val res = WhatsAppOtpRepository.verifyOtpWithServer(phone, digits)
                                    isVerifyingOtp = false
                                    res.onSuccess {
                                        isPhoneVerified = true
                                        otpErrorMessage = null
                                    }.onFailure { err ->
                                        otpErrorMessage = err.message ?: "Invalid or expired OTP."
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(6) { i ->
                                    val digit = enteredOtp.getOrNull(i)?.toString() ?: ""
                                    val focused = enteredOtp.length == i
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (palette.isDark) BrandCarbon else CanvasLight)
                                            .border(
                                                width = if (focused) 2.dp else 1.dp,
                                                color = if (focused) BrandLime else if (digit.isNotEmpty()) BrandPurple else palette.border,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = digit,
                                            color = palette.textPrimary,
                                            fontFamily = DisplayFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (countdown > 0) "Resend in ${countdown}s" else "$remainingToday left today",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                        if (countdown == 0 && remainingToday > 0) {
                            Text(
                                text = "Resend OTP",
                                color = palette.limeTextOnSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { requestOtp() }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .pressScale(enabled = enteredOtp.length == 6 && !isVerifyingOtp) {
                                isVerifyingOtp = true
                                coroutineScope.launch {
                                    val res = WhatsAppOtpRepository.verifyOtpWithServer(phone, enteredOtp)
                                    isVerifyingOtp = false
                                    res.onSuccess {
                                        isPhoneVerified = true
                                        otpErrorMessage = null
                                    }.onFailure { err ->
                                        otpErrorMessage = err.message ?: "Invalid or expired OTP."
                                    }
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (enteredOtp.length == 6) BrandLime else (if (palette.isDark) SurfaceDarkAlt else BorderLight)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isVerifyingOtp) "Verifying..." else "Verify phone OTP",
                            color = if (enteredOtp.length == 6) BrandCarbon else palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                otpErrorMessage?.let { err ->
                    Text(text = err, color = SemanticDangerSoft, fontFamily = BodyFontFamily, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Material 3 DatePicker selector (replaces clunky manual DD/MM/YYYY typing)
            Text(
                text = "Date of birth (optional, 18+)",
                color = palette.textSecondary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale { showDatePicker = true }
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Choose date of birth",
                        tint = palette.purpleTextOnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (dobDisplay.isNotBlank()) "$dobDisplay ($dobAgeYears yrs)" else "Tap to choose date of birth",
                        color = if (dobDisplay.isNotBlank()) palette.textPrimary else palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontWeight = if (dobDisplay.isNotBlank()) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 14.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { selectedUtc ->
                                val utc = TimeZone.getTimeZone("UTC")
                                dobDisplay = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
                                    timeZone = utc
                                }.format(Date(selectedUtc))
                                dobIso = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                                    timeZone = utc
                                }.format(Date(selectedUtc))
                                val sel = Calendar.getInstance(utc).apply { timeInMillis = selectedUtc }
                                val now = Calendar.getInstance(utc)
                                var age = now.get(Calendar.YEAR) - sel.get(Calendar.YEAR)
                                if (now.get(Calendar.DAY_OF_YEAR) < sel.get(Calendar.DAY_OF_YEAR)) age--
                                dobAgeYears = age.coerceAtLeast(0)
                            }
                            showDatePicker = false
                        }) { Text("Confirm", color = accentInk, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Cancel", color = palette.textSecondary)
                        }
                    },
                    colors = DatePickerDefaults.colors(containerColor = cardBg)
                ) {
                    DatePicker(
                        state = datePickerState,
                        showModeToggle = false,
                        title = {
                            Text(
                                text = "Select date of birth",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val canSubmit = name.trim().isNotBlank() && isEmailValid && isPhoneVerified
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .pressScale(enabled = canSubmit) {
                        onSaveProfile(name.trim(), phone.trim(), email.trim(), dobIso)
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (canSubmit) BrandLime else (if (palette.isDark) SurfaceDarkAlt else BorderLight)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        name.trim().isBlank() -> "Enter your full name"
                        !isEmailValid -> "Bind your email or Google account"
                        !isPhoneVerified -> "Verify your mobile via OTP"
                        else -> "Save & continue"
                    },
                    color = if (canSubmit) BrandCarbon else palette.textSecondary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
