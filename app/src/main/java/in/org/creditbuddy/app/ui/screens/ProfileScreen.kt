package `in`.org.creditbuddy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import `in`.org.creditbuddy.app.data.RemoteBanner
import `in`.org.creditbuddy.app.data.UserComplaint
import `in`.org.creditbuddy.app.data.UserEntity
import `in`.org.creditbuddy.app.security.SecurityManager
import `in`.org.creditbuddy.app.telemetry.Telemetry
import `in`.org.creditbuddy.app.theme.*
import `in`.org.creditbuddy.app.ui.components.*

@Composable
fun ProfileScreen(
    user: UserEntity,
    isDarkTheme: Boolean = user.isDarkTheme,
    bottomNavPadding: Dp = 96.dp,
    complaints: List<UserComplaint> = emptyList(),
    complaintsEnabled: Boolean = true,
    supportEmail: String = "support@creditbuddy.in",
    supportPhone: String = "",
    adminNote: String = "",
    profileBanner: RemoteBanner? = null,
    onDismissBanner: (String) -> Unit = {},
    onRemoteAction: (String) -> Unit = {},
    isReviewerAccount: Boolean = false,
    onOpenBindingSheet: () -> Unit = {},
    onSubmitComplaint: (category: String, subject: String, description: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, _, done -> done(false) },
    onLockNow: () -> Unit = {},
    onScreenPrivacyChanged: (Boolean) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onUpdateProfile: (name: String, email: String, phone: String, kycJson: String) -> Unit,
    onDeleteAccount: (onDone: (Boolean, String?) -> Unit) -> Unit = { done -> done(false, "Unavailable") },
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val scrollState = rememberScrollState()
    val securityStatus = remember { SecurityManager.checkDeviceIntegrity(context) }
    var biometricEnabled by remember { mutableStateOf(securityStatus.biometricLockEnabled) }
    var screenPrivacyEnabled by remember { mutableStateOf(securityStatus.screenPrivacyEnabled) }
    var diagnosticsEnabled by remember { mutableStateOf(Telemetry.isConsentEnabled(context)) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmInput by remember { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    var isEditing by remember { mutableStateOf(false) }
    var showComplaintForm by remember { mutableStateOf(false) }
    var ticketCategory by remember { mutableStateOf("General") }
    var ticketSubject by remember { mutableStateOf("") }
    var ticketDescription by remember { mutableStateOf("") }
    var isSubmittingTicket by remember { mutableStateOf(false) }
    var name by remember(user.name) { mutableStateOf(user.name) }
    var email by remember(user.email) { mutableStateOf(user.email) }
    var phone by remember(user.phone) { mutableStateOf(user.phone) }

    val initials = remember(user.name) {
        if (user.name.isNotBlank()) {
            user.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }.take(2).joinToString("")
        } else "CB"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = bottomNavPadding + 16.dp)
    ) {
        // Top Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = "Member profile",
                backgroundColor = if (palette.isDark) SurfaceDarkAlt else BrandCarbon,
                textColor = BrandLime,
                leadingIcon = Icons.Rounded.VerifiedUser
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleIconButton(
                    icon = Icons.Rounded.History,
                    contentDescription = "Activity Ledger",
                    onClick = onNavigateToActivity,
                    containerColor = if (palette.isDark) SurfaceDark else BrandWhite,
                    iconTint = palette.textPrimary,
                    borderColor = palette.border
                )
                CircleIconButton(
                    icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle Theme",
                    onClick = onToggleTheme,
                    containerColor = if (palette.isDark) SurfaceDark else BrandWhite,
                    iconTint = palette.textPrimary,
                    borderColor = palette.border
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Hero Profile Card (Acid Lime + Purple Sticker Tag)
        StaggeredEntrance(index = 0) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(BrandLime)
                        .padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(BrandCarbon),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = BrandLime,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = user.name.ifBlank { "Creditbuddy Member" },
                        color = BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = user.phone.ifBlank { user.email.ifBlank { "Add phone number" } },
                        color = BrandCarbon.copy(alpha = 0.72f),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = "CIBIL ${user.cibilScore}",
                            backgroundColor = BrandCarbon,
                            textColor = BrandLime
                        )
                        StatusPill(
                            text = "${user.coins.toInt()} Coins",
                            backgroundColor = BrandWhite,
                            textColor = BrandCarbon
                        )
                    }
                }

                StickerTag(
                    text = if (isReviewerAccount) "REVIEWER" else "MEMBER PASS",
                    backgroundColor = BrandPurple,
                    textColor = BrandCarbon,
                    rotation = -6f,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-12).dp, y = (-10).dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (profileBanner != null && profileBanner.title.isNotBlank()) {
            RemoteBannerCard(
                banner = profileBanner,
                onDismiss = onDismissBanner,
                onAction = { link ->
                    if (link.startsWith("https://")) {
                        SecurityManager.openSafeHttpsUrl(context, link)
                    } else {
                        onRemoteAction(link)
                    }
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (adminNote.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BrandPurple)
                    .padding(14.dp)
            ) {
                Text("Account notice", color = BrandCarbon, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(adminNote, color = BrandCarbon.copy(alpha = 0.85f), fontFamily = BodyFontFamily, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Account Bindings (Google / Email + Phone OTP) & Reviewer Notice
        if (isReviewerAccount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BrandPurple)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = BrandCarbon,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Play Console review mode (read-only)",
                        color = BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Loans, rewards, edits, and submissions are disabled on this verification ID.",
                        color = BrandCarbon.copy(alpha = 0.8f),
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Account bindings",
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            if (!isReviewerAccount) {
                StatusPill(
                    text = if (user.phone.isNotBlank() && user.email.isNotBlank()) "Linked" else "Action needed",
                    backgroundColor = if (user.phone.isNotBlank() && user.email.isNotBlank()) BrandLime else BrandPurple,
                    textColor = BrandCarbon,
                    modifier = Modifier.pressScale(onClick = onOpenBindingSheet)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(if (palette.isDark) SurfaceDark else BrandWhite)
                .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Google / Email", color = palette.textSecondary, fontFamily = BodyFontFamily, fontSize = 13.sp)
                Text(
                    text = user.email.ifBlank { "Tap to bind" },
                    color = if (user.email.isNotBlank()) palette.textPrimary else palette.purpleTextOnSurface,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.pressScale(enabled = !isReviewerAccount && user.email.isBlank(), onClick = onOpenBindingSheet)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mobile OTP", color = palette.textSecondary, fontFamily = BodyFontFamily, fontSize = 13.sp)
                Text(
                    text = if (user.phone.isNotBlank()) "+91 ${user.phone}" else "Tap to verify",
                    color = if (user.phone.isNotBlank()) palette.limeTextOnSurface else palette.purpleTextOnSurface,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.pressScale(enabled = !isReviewerAccount && user.phone.isBlank(), onClick = onOpenBindingSheet)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Personal & KYC Details
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Personal & KYC details",
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            CircleIconButton(
                icon = if (isEditing) Icons.Rounded.Close else Icons.Rounded.Edit,
                contentDescription = if (isEditing) "Cancel Edit" else "Edit Profile",
                onClick = { isEditing = !isEditing },
                containerColor = if (isEditing) BrandPurple else BrandLime,
                iconTint = BrandCarbon,
                size = 38.dp,
                iconSize = 18.dp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        StaggeredEntrance(index = 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                if (isEditing) {
                    ProfileLabeledInput("Legal Name", name, { name = it }, palette)
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileLabeledInput("Email Address", email, { email = it }, palette)
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileLabeledInput("Mobile Number", phone, { phone = it }, palette)
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .pressScale {
                                onUpdateProfile(name, email, phone, user.kycJson)
                                isEditing = false
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(BrandLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save profile changes",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    ProfileFieldRow("Legal name", user.name.ifBlank { "—" }, palette)
                    ProfileFieldRow("Mobile number", user.phone.ifBlank { "—" }, palette)
                    ProfileFieldRow("Email address", user.email.ifBlank { "—" }, palette)
                    ProfileFieldRow("Aadhaar number", "XXXX-XXXX-1234", palette)
                    ProfileFieldRow("Occupation", "Salaried Professional", palette)
                    ProfileFieldRow("Monthly income", "₹50,000 – ₹75,000", palette)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Linked Bank Account styled as mini dark card
        Text(
            text = "Linked bank account",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        StaggeredEntrance(index = 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(BrandCarbon)
                    .border(
                        width = if (palette.isDark) 1.dp else 0.dp,
                        color = if (palette.isDark) BorderDark else Color.Transparent,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardChipGraphic(
                    color = BrandLime,
                    modifier = Modifier.size(width = 40.dp, height = 28.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HDFC Bank Ltd",
                        color = BrandWhite,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "A/C •••• •••• 8892",
                        color = TextMutedDark,
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp
                    )
                }
                StatusPill(
                    text = "Primary",
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (complaintsEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Support & complaints",
                    color = palette.textPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                StatusPill(
                    text = if (showComplaintForm) "Close" else "New ticket",
                    backgroundColor = if (showComplaintForm) SurfaceDarkAlt else BrandPurple,
                    textColor = if (showComplaintForm) BrandWhite else BrandCarbon,
                    modifier = Modifier.pressScale { showComplaintForm = !showComplaintForm }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (showComplaintForm) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (palette.isDark) SurfaceDark else BrandWhite)
                        .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("General", "Loan", "Rewards", "Bug").forEach { cat ->
                            val selected = ticketCategory == cat
                            StatusPill(
                                text = cat,
                                backgroundColor = if (selected) BrandLime else (if (palette.isDark) SurfaceDarkAlt else CanvasLight),
                                textColor = if (selected) BrandCarbon else palette.textPrimary,
                                modifier = Modifier.pressScale { ticketCategory = cat }
                            )
                        }
                    }
                    ProfileLabeledInput("Subject", ticketSubject, { ticketSubject = it }, palette)
                    ProfileLabeledInput("Describe the issue", ticketDescription, { ticketDescription = it }, palette)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressScale(enabled = !isSubmittingTicket && ticketSubject.isNotBlank() && ticketDescription.isNotBlank()) {
                                isSubmittingTicket = true
                                onSubmitComplaint(ticketCategory, ticketSubject, ticketDescription) { ok ->
                                    isSubmittingTicket = false
                                    if (ok) {
                                        ticketSubject = ""
                                        ticketDescription = ""
                                        showComplaintForm = false
                                    }
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(BrandLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSubmittingTicket) "Sending..." else "Submit complaint",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (complaints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    complaints.take(5).forEach { ticket ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (palette.isDark) SurfaceDark else BrandWhite)
                                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ticket.subject,
                                    color = palette.textPrimary,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = ticket.status.uppercase(),
                                    backgroundColor = if (ticket.status == "resolved") BrandLime else (if (palette.isDark) SurfaceDarkAlt else CanvasLight),
                                    textColor = if (ticket.status == "resolved") BrandCarbon else palette.textPrimary
                                )
                            }
                            if (ticket.adminReply.isNotBlank()) {
                                Text(
                                    text = "Support: ${ticket.adminReply}",
                                    color = palette.purpleTextOnSurface,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Security & Privacy Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Security & privacy",
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            StatusPill(
                text = if (securityStatus.integrityOk) "Integrity OK" else "Check device",
                backgroundColor = if (securityStatus.integrityOk) BrandLime else EmergencyRed,
                textColor = if (securityStatus.integrityOk) BrandCarbon else BrandWhite
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (palette.isDark) SurfaceDark else BrandWhite)
                .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Biometric / PIN app lock",
                        color = palette.textPrimary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = if (securityStatus.hasDeviceLockCapability) "Auto-locks after 30s in background" else "Set a screen lock in Android settings first",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = biometricEnabled,
                    enabled = securityStatus.hasDeviceLockCapability,
                    onCheckedChange = { checked ->
                        biometricEnabled = checked
                        SecurityManager.setBiometricLockEnabled(context, checked)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Screen capture protection",
                        color = palette.textPrimary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Blocks screenshots & recent-app previews",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = screenPrivacyEnabled,
                    onCheckedChange = { checked ->
                        screenPrivacyEnabled = checked
                        onScreenPrivacyChanged(checked)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Usage & crash diagnostics",
                        color = palette.textPrimary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Optional logs and crash reports to improve app reliability",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = diagnosticsEnabled,
                    onCheckedChange = { checked ->
                        diagnosticsEnabled = checked
                        Telemetry.setConsentEnabled(context, checked)
                    }
                )
            }

            if (securityStatus.hasDeviceLockCapability) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .pressScale(onClick = onLockNow)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (palette.isDark) SurfaceDarkAlt else CanvasLight)
                        .border(1.dp, palette.border, RoundedCornerShape(999.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lock app now",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Log Out Pill Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .pressScale(onClick = onLogout)
                .clip(RoundedCornerShape(999.dp))
                .background(if (palette.isDark) SurfaceDark else BrandWhite)
                .border(1.dp, SemanticDangerSoft.copy(alpha = 0.6f), RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Logout,
                    contentDescription = null,
                    tint = SemanticDangerSoft,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Log out",
                    color = SemanticDangerSoft,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        if (!isReviewerAccount) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressScale {
                        deleteConfirmInput = ""
                        deleteError = null
                        showDeleteDialog = true
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Delete account & data",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) showDeleteDialog = false
            },
            containerColor = if (palette.isDark) SurfaceDark else BrandWhite,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(
                    text = "Delete account permanently?",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "This permanently removes your sign-in account, profile data, support tickets, waitlist entries, and diagnostics. Type DELETE to confirm.",
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    OutlinedTextField(
                        value = deleteConfirmInput,
                        onValueChange = {
                            deleteConfirmInput = it
                            deleteError = null
                        },
                        singleLine = true,
                        enabled = !isDeletingAccount,
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("DELETE", color = palette.textSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmergencyRed,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    if (!deleteError.isNullOrBlank()) {
                        Text(
                            text = deleteError!!,
                            color = EmergencyRed,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingAccount && deleteConfirmInput.trim() == "DELETE",
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmergencyRed,
                        contentColor = BrandWhite
                    ),
                    onClick = {
                        isDeletingAccount = true
                        deleteError = null
                        onDeleteAccount { ok, err ->
                            isDeletingAccount = false
                            if (ok) {
                                showDeleteDialog = false
                            } else {
                                deleteError = err ?: "Could not delete account."
                            }
                        }
                    }
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = BrandWhite,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Delete",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = { showDeleteDialog = false }
                ) {
                    Text(
                        text = "Cancel",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily
                    )
                }
            }
        )
    }
}

@Composable
private fun ProfileFieldRow(
    label: String,
    value: String,
    palette: AppPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontFamily = BodyFontFamily,
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = palette.textPrimary,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ProfileLabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    palette: AppPalette
) {
    Column {
        Text(
            text = label,
            color = palette.textSecondary,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (palette.isDark) BrandLime else BrandCarbon,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            )
        )
    }
}
