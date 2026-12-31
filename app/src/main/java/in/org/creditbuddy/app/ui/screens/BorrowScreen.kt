package `in`.org.creditbuddy.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.data.RemoteBanner
import `in`.org.creditbuddy.app.data.RemoteBorrowConfig
import `in`.org.creditbuddy.app.data.UserEntity
import `in`.org.creditbuddy.app.theme.*
import `in`.org.creditbuddy.app.ui.components.*

@Composable
fun BorrowScreen(
    user: UserEntity,
    initialProductType: String = "",
    launchRequestId: Int = 0,
    isDarkTheme: Boolean = user.isDarkTheme,
    bottomNavPadding: Dp = 96.dp,
    borrowEnabled: Boolean = true,
    remoteBorrowConfig: RemoteBorrowConfig = RemoteBorrowConfig(),
    borrowBanner: RemoteBanner? = null,
    onDismissBanner: (String) -> Unit = {},
    onRemoteAction: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    hasJoinedWaitlist: Boolean = false,
    onJoinWaitlist: (String, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
    onDisburseOneDay: (Double) -> Unit,
    onDisbursePersonal: (amount: Double, tenureDays: Int, purpose: String, nbfcPartner: String) -> Unit,
    onDisburseEmergency: (category: String, amount: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scrollState = rememberScrollState()
    var isJoiningWaitlist by remember { mutableStateOf(false) }
    var joinedLocally by remember(hasJoinedWaitlist) { mutableStateOf(hasJoinedWaitlist) }
    val waitlistLocked = hasJoinedWaitlist || joinedLocally
    var expandedCard by remember { mutableStateOf<String?>(null) }

    // Only auto-expand when explicitly navigated from a specific card on Home
    LaunchedEffect(launchRequestId, initialProductType) {
        if (launchRequestId > 0 && initialProductType.isNotBlank()) {
            expandedCard = initialProductType
        }
    }

    val availablePersonal = (user.creditLimit - user.activeBalance).coerceAtLeast(0.0)
    val isOneDayUnlocked = user.coins >= 550

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = bottomNavPadding + 28.dp)
    ) {
        // Clean Top Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = "NBFC onboarding",
                backgroundColor = if (palette.isDark) SurfaceDarkAlt else BrandCarbon,
                textColor = BrandLime,
                leadingIcon = Icons.Rounded.Lock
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

        // Exact mirror of Left Reference Phone headline
        EditorialHeadline(
            mainText = "What do you\nwant to borrow",
            accentItalic = "today?",
            mainColor = palette.textPrimary,
            accentColor = palette.purpleTextOnSurface,
            fontSize = 38.sp,
            lineHeight = 40.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = remoteBorrowConfig.disbursalNotice.ifBlank {
                "We are onboarding RBI-regulated NBFC partners for instant, zero-collateral credit straight to your bank."
            },
            color = palette.textSecondary,
            fontFamily = BodyFontFamily,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        if (borrowBanner != null && borrowBanner.title.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            RemoteBannerCard(
                banner = borrowBanner,
                onDismiss = onDismissBanner,
                onAction = { link ->
                    if (link.startsWith("https://")) {
                        `in`.org.creditbuddy.app.security.SecurityManager.openSafeHttpsUrl(context, link)
                    } else {
                        onRemoteAction(link)
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (!borrowEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.PauseCircle, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(32.dp))
                    Text("Borrowing temporarily paused", color = palette.textPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Check back shortly — existing loans and history remain safe.", color = palette.textSecondary, fontFamily = BodyFontFamily, fontSize = 12.sp)
                }
            }
            return@Column
        }

        // Stacked alternating Action Pill Cards (respecting remote `enabled`, limits, APR, fee, NBFC & KFS!)
        if (remoteBorrowConfig.oneDay.enabled) {
        StaggeredEntrance(index = 0) {
            Column {
                ActionPillCard(
                    title = remoteBorrowConfig.oneDay.displayName.ifBlank { "One Day Cash" },
                    subtitle = if (remoteBorrowConfig.oneDay.comingSoon) "Coming soon • Tap to preview terms" else "LIVE • ${remoteBorrowConfig.oneDay.aprPercent}% APR • Up to ₹${user.oneDayLimit.toInt()}",
                    icon = Icons.Rounded.Add,
                    backgroundColor = BrandLime,
                    onClick = { expandedCard = if (expandedCard == "one-day") null else "one-day" },
                    trailingGraphic = {
                        Box(contentAlignment = Alignment.Center) {
                            CoinStackGraphic(
                                primary = BrandCarbon,
                                secondary = BrandCarbon,
                                modifier = Modifier.size(52.dp)
                            )
                            StickerTag(
                                text = "0% APR",
                                backgroundColor = BrandWhite,
                                textColor = BrandCarbon,
                                rotation = -8f,
                                fontSize = 8.sp,
                                horizontalPadding = 6.dp,
                                verticalPadding = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 2.dp, y = 2.dp)
                            )
                        }
                    }
                )
                ExpandableProductDetails(
                    visible = expandedCard == "one-day",
                    palette = palette,
                    rows = listOf(
                        "Range" to "₹${remoteBorrowConfig.oneDay.minAmount} – ₹${remoteBorrowConfig.oneDay.maxAmount}",
                        "APR / Fee" to "${remoteBorrowConfig.oneDay.aprPercent}% APR • ${remoteBorrowConfig.oneDay.processingFeePercent}% fee",
                        "Tenures" to remoteBorrowConfig.oneDay.tenuresDays.joinToString(", ") { "${it}d" },
                        "Partner" to remoteBorrowConfig.oneDay.nbfcPartner,
                        "Status" to if (remoteBorrowConfig.oneDay.comingSoon) (remoteBorrowConfig.oneDay.comingSoonTitle.ifBlank { "Coming soon" }) else "LIVE"
                    )
                )
            }
        }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (remoteBorrowConfig.personal.enabled) {
        StaggeredEntrance(index = 1) {
            Column {
                ActionPillCard(
                    title = remoteBorrowConfig.personal.displayName.ifBlank { "Personal Cash Loan" },
                    subtitle = if (remoteBorrowConfig.personal.comingSoon) "Coming soon • Tap to preview terms" else "LIVE • ${remoteBorrowConfig.personal.aprPercent}% APR • ₹${availablePersonal.toInt()} eligible",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    backgroundColor = BrandWhite,
                    borderColor = if (palette.isDark) null else BorderLight,
                    onClick = { expandedCard = if (expandedCard == "personal") null else "personal" },
                    trailingGraphic = {
                        CardFanGraphic(modifier = Modifier.size(width = 66.dp, height = 50.dp))
                    }
                )
                ExpandableProductDetails(
                    visible = expandedCard == "personal",
                    palette = palette,
                    rows = listOf(
                        "Range" to "₹${remoteBorrowConfig.personal.minAmount} – ₹${remoteBorrowConfig.personal.maxAmount}",
                        "APR / Fee" to "${remoteBorrowConfig.personal.aprPercent}% APR • ${remoteBorrowConfig.personal.processingFeePercent}% fee",
                        "Tenures" to remoteBorrowConfig.personal.tenuresDays.joinToString(", ") { "${it}d" },
                        "Partner" to remoteBorrowConfig.personal.nbfcPartner,
                        "Status" to if (remoteBorrowConfig.personal.comingSoon) (remoteBorrowConfig.personal.comingSoonTitle.ifBlank { "Coming soon" }) else "LIVE"
                    )
                )
            }
        }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (remoteBorrowConfig.emergency.enabled) {
        StaggeredEntrance(index = 2) {
            Column {
                ActionPillCard(
                    title = remoteBorrowConfig.emergency.displayName
                        .replace("Emergency Medical", "Emergency Line")
                        .ifBlank { "Emergency Line" },
                    subtitle = if (remoteBorrowConfig.emergency.comingSoon) "Coming soon • Tap to preview terms" else "LIVE • Up to ₹${user.emergencyLimit.toInt()}",
                    icon = Icons.Rounded.MedicalServices,
                    backgroundColor = EmergencyRed,
                    onClick = { expandedCard = if (expandedCard == "emergency") null else "emergency" },
                    trailingGraphic = {
                        CrownBadgeGraphic(
                            crownColor = BrandLime,
                            inkColor = BrandCarbon,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                )
                ExpandableProductDetails(
                    visible = expandedCard == "emergency",
                    palette = palette,
                    rows = listOf(
                        "Range" to "₹${remoteBorrowConfig.emergency.minAmount} – ₹${remoteBorrowConfig.emergency.maxAmount}",
                        "APR / Fee" to "${remoteBorrowConfig.emergency.aprPercent}% APR • ${remoteBorrowConfig.emergency.processingFeePercent}% fee",
                        "Tenures" to remoteBorrowConfig.emergency.tenuresDays.joinToString(", ") { "${it}d" },
                        "Partner" to remoteBorrowConfig.emergency.nbfcPartner,
                        "Status" to if (remoteBorrowConfig.emergency.comingSoon) (remoteBorrowConfig.emergency.comingSoonTitle.ifBlank { "Coming soon" }) else "LIVE"
                    )
                )
            }
        }
        }

        Spacer(modifier = Modifier.height(14.dp))

        StaggeredEntrance(index = 3) {
            Column {
                ActionPillCard(
                    title = "Digital KFS Rights",
                    subtitle = "RBI-mandated Key Fact Statement",
                    icon = Icons.Rounded.Shield,
                    backgroundColor = BrandWhite,
                    borderColor = if (palette.isDark) null else BorderLight,
                    onClick = { expandedCard = if (expandedCard == "kfs") null else "kfs" },
                    trailingGraphic = {
                        StickerTag(
                            text = "3-DAY\nCOOLING\nOFF",
                            backgroundColor = BrandPurple,
                            textColor = BrandCarbon,
                            rotation = -7f,
                            fontSize = 8.sp,
                            horizontalPadding = 8.dp,
                            verticalPadding = 5.dp
                        )
                    }
                )
                ExpandableProductDetails(
                    visible = expandedCard == "kfs",
                    palette = palette,
                    rows = listOf(
                        "Cooling-off" to "${remoteBorrowConfig.personal.coolingOffDays}-day penalty-free exit window",
                        "Partner" to remoteBorrowConfig.personal.nbfcPartner,
                        "Terms" to remoteBorrowConfig.personal.kfsTerms.ifBlank { "Full APR disclosure before sign" }
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // One-way Priority Waitlist Pill CTA (writes live to Firestore waitlist collection; locked permanently once joined)
        if (remoteBorrowConfig.globalWaitlistEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .pressScale(enabled = !waitlistLocked && !isJoiningWaitlist) {
                        isJoiningWaitlist = true
                        onJoinWaitlist(expandedCard ?: "all") { ok ->
                            isJoiningWaitlist = false
                            if (ok) {
                                joinedLocally = true
                            }
                        }
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (waitlistLocked) (if (palette.isDark) SurfaceDarkAlt else BrandCarbon)
                        else BrandLime
                    )
                    .border(
                        width = if (waitlistLocked) 1.dp else 0.dp,
                        color = if (waitlistLocked) BrandLime else Color.Transparent,
                        shape = RoundedCornerShape(999.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (waitlistLocked) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (waitlistLocked) BrandLime else BrandCarbon,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            waitlistLocked -> "Joined priority waitlist"
                            isJoiningWaitlist -> "Joining waitlist..."
                            else -> "Notify me when lending launches"
                        },
                        color = if (waitlistLocked) BrandLime else BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Signature bottom flourish row matching left phone
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (palette.isDark) SurfaceDark else BrandCarbon),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HourglassTop,
                    contentDescription = null,
                    tint = BrandLime,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "COMING\nSOON",
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            CurvedArrowGraphic(
                color = if (palette.isDark) BrandLime else BrandCarbon,
                modifier = Modifier.size(width = 72.dp, height = 24.dp)
            )
        }
    }
}

@Composable
private fun ExpandableProductDetails(
    visible: Boolean,
    palette: AppPalette,
    rows: List<Pair<String, String>>
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 4.dp, end = 4.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (palette.isDark) SurfaceDark else BrandWhite)
                .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp
                    )
                    Text(
                        text = value,
                        color = palette.textPrimary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
