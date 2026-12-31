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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailsFormSheet(
    initialUser: UserEntity,
    onSaveProfile: (name: String, phone: String, email: String, dob: String) -> Unit,
    onLinkGoogleAccount: (idToken: String, onEmailLinked: (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val coroutineScope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialUser.name.takeIf { it.isNotBlank() && it != "Member" } ?: "") }
    var phone by remember { mutableStateOf(initialUser.phone) }
    var email by remember { mutableStateOf(initialUser.email) }
    var dob by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val hasInitialPhone = initialUser.phone.filter { it.isDigit() }.length >= 10
    val hasInitialEmail = initialUser.email.contains("@")
    val isPhoneVerifiedInit = hasInitialPhone
    var isPhoneVerified by remember { mutableStateOf(isPhoneVerifiedInit) }
    var isEmailBound by remember { mutableStateOf(hasInitialEmail) }
    var isLinkingGoogle by remember { mutableStateOf(false) }

    val googleLinkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                isLinkingGoogle = true
                onLinkGoogleAccount(idToken) { linkedEmail ->
                    isLinkingGoogle = false
                    if (!linkedEmail.isNullOrBlank()) {
                        email = linkedEmail
                        isEmailBound = true
                    }
                }
            }
        } catch (_: Exception) {
            isLinkingGoogle = false
        }
    }

    val calendar18YearsAgo = remember {
        java.util.Calendar.getInstance().apply { add(java.util.Calendar.YEAR, -18) }
    }
    val maxSelectableDateMs = remember { calendar18YearsAgo.timeInMillis }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = maxSelectableDateMs,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxSelectableDateMs
            override fun isSelectableYear(year: Int): Boolean = year <= calendar18YearsAgo.get(java.util.Calendar.YEAR)
        }
    )

    fun validateIs18Plus(dateStr: String): Boolean {
        if (dateStr.length != 10) return false
        return try {
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).apply {
                isLenient = false
            }
            val parsed = sdf.parse(dateStr)
            parsed != null && parsed.time <= maxSelectableDateMs
        } catch (_: Exception) {
            false
        }
    }

    val isAgeValid = remember(dob) { validateIs18Plus(dob) }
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
    var consentVerified by remember { mutableStateOf(false) }

    val sheetBg = if (palette.isDark) BrandCarbon else CanvasLight
    val cardBg = if (palette.isDark) SurfaceDark else BrandWhite
    val accentInk = if (palette.isDark) BrandLime else BrandCarbon

    LaunchedEffect(otpSent, countdown) {
        if (otpSent && countdown > 0) {
            delay(1000)
            countdown--
        }
    }

    val canDismiss = isPhoneVerified && isEmailValid
    val headingText = when {
        hasInitialEmail && !isPhoneVerified -> "Bind mobile number"
        hasInitialPhone && !hasInitialEmail -> "Bind email / Google"
        else -> "Complete account binding"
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(BrandLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = BrandCarbon,
                            modifier = Modifier.size(22.dp)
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
                            text = "Link both phone OTP and email to secure your profile",
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
                StatusPill(
                    text = "BIND",
                    backgroundColor = BrandPurple,
                    textColor = BrandCarbon
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Binding Step 1: Email / Google Binding Card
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
                        text = if (isEmailValid) "Bound" else "Required",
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
                                val client = AuthManager.getGoogleSignInClient(context)
                                googleLinkLauncher.launch(client.signInIntent)
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLinkingGoogle) "Linking Google..." else "Or bind Google account directly",
                            color = BrandCarbon,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Binding Step 2: Mobile WhatsApp OTP Verification Card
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
                            text = "+91 $phone verified & bound",
                            color = palette.textPrimary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else if (!otpSent) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .pressScale(enabled = phone.length == 10 && !isSendingOtp) {
                                isSendingOtp = true
                                otpErrorMessage = null
                                coroutineScope.launch {
                                    val res = WhatsAppOtpRepository.sendWhatsAppOtp(phone)
                                    isSendingOtp = false
                                    res.onSuccess {
                                        otpSent = true
                                        enteredOtp = ""
                                        countdown = 30
                                    }.onFailure { err ->
                                        otpErrorMessage = err.localizedMessage
                                    }
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (phone.length == 10) BrandLime else (if (palette.isDark) SurfaceDarkAlt else BorderLight)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSendingOtp) "Sending OTP..." else "Send 6-digit WhatsApp OTP",
                            color = if (phone.length == 10) BrandCarbon else palette.textSecondary,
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
                            text = if (countdown > 0) "Resend in ${countdown}s" else "Didn't receive OTP?",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                        if (countdown == 0) {
                            Text(
                                text = "Resend OTP",
                                color = palette.limeTextOnSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    coroutineScope.launch {
                                        WhatsAppOtpRepository.sendWhatsAppOtp(phone)
                                        countdown = 30
                                    }
                                }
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

            // Name & DOB
            Text(
                text = "Name as per PAN card",
                color = palette.textSecondary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Full legal name") },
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

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Date of birth (DD/MM/YYYY)",
                color = palette.textSecondary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = dob,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(8)
                    dob = when {
                        digits.length >= 5 -> "${digits.substring(0, 2)}/${digits.substring(2, 4)}/${digits.substring(4)}"
                        digits.length >= 3 -> "${digits.substring(0, 2)}/${digits.substring(2)}"
                        else -> digits
                    }
                },
                placeholder = { Text("DD/MM/YYYY") },
                trailingIcon = {
                    TextButton(onClick = { showDatePicker = true }) {
                        Text("Calendar", color = palette.purpleTextOnSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                isError = dob.length == 10 && !isAgeValid,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentInk,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { selectedUtc ->
                                val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).apply {
                                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                                }
                                dob = sdf.format(java.util.Date(selectedUtc))
                            }
                            showDatePicker = false
                        }) { Text("Select", color = accentInk, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Cancel", color = palette.textSecondary)
                        }
                    },
                    colors = DatePickerDefaults.colors(containerColor = cardBg)
                ) {
                    DatePicker(state = datePickerState)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { consentVerified = !consentVerified }
            ) {
                Checkbox(
                    checked = consentVerified,
                    onCheckedChange = { consentVerified = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = BrandLime,
                        checkmarkColor = BrandCarbon,
                        uncheckedColor = palette.textSecondary
                    )
                )
                Text(
                    text = "Bind this phone number and email/Google account permanently to my Creditbuddy ID.",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val canSubmit = name.isNotBlank() && isAgeValid && isEmailValid && isPhoneVerified && consentVerified
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .pressScale(enabled = canSubmit) {
                        onSaveProfile(name.trim(), phone.trim(), email.trim(), dob.trim())
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (canSubmit) BrandLime else (if (palette.isDark) SurfaceDarkAlt else BorderLight)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        !isEmailValid -> "Bind your email / Google account"
                        !isPhoneVerified -> "Verify your mobile via OTP"
                        !isAgeValid -> "Enter valid 18+ date of birth"
                        else -> "Confirm & save account binding"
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
