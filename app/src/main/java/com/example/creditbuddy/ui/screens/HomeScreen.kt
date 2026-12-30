package com.example.creditbuddy.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.creditbuddy.data.LoanEntity
import com.example.creditbuddy.data.RemoteAdSlot
import com.example.creditbuddy.data.RemoteAppConfig
import com.example.creditbuddy.data.RemoteBanner
import com.example.creditbuddy.data.RemoteFestival
import com.example.creditbuddy.data.TransactionEntity
import com.example.creditbuddy.data.UserEntity
import com.example.creditbuddy.data.parseHexColor
import com.example.creditbuddy.theme.*
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import com.example.creditbuddy.ui.components.*
import java.util.Locale

@Composable
fun HomeScreen(
    user: UserEntity,
    loans: List<LoanEntity>,
    formattedTime: String,
    transactions: List<TransactionEntity> = emptyList(),
    isDarkTheme: Boolean = user.isDarkTheme,
    bottomNavPadding: Dp = 96.dp,
    remoteAppConfig: RemoteAppConfig = RemoteAppConfig(),
    activeFestival: RemoteFestival? = null,
    homeBanner: RemoteBanner? = null,
    remoteAds: List<RemoteAdSlot> = emptyList(),
    onDismissBanner: (String) -> Unit = {},
    onRemoteAction: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToEarn: () -> Unit,
    onNavigateToLearn: () -> Unit = {},
    onNavigateToBorrow: (productType: String) -> Unit,
    onOpenRepaymentModal: (loanId: String, isExtend: Boolean) -> Unit,
    onAdvanceTime: (hours: Int, days: Int) -> Unit,
    onResetDb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val palette = LocalAppPalette.current
    val context = LocalContext.current

    // Interactive UI states
    var balanceVisible by remember { mutableStateOf(true) }
    var cardFlipped by remember { mutableStateOf(false) }
    var showSimulator by remember { mutableStateOf(false) }

    val personalAvailable = (user.creditLimit - user.activeBalance).coerceAtLeast(0.0)
    val totalLimit = user.creditLimit + user.oneDayLimit + user.emergencyLimit
    val totalAvailableCredit = (totalLimit - user.activeBalance).coerceAtLeast(0.0)
    val utilizationPct = if (totalLimit > 0) ((user.activeBalance / totalLimit) * 100).toInt().coerceIn(0, 100) else 0
    val wholePart = totalAvailableCredit.toInt()
    val decimalPart = String.format(Locale.US, ".%02d", ((totalAvailableCredit - wholePart) * 100).toInt().coerceIn(0, 99))

    val activeLoans = remember(loans) { loans.filter { it.status == "active" } }
    val reviewLoans = remember(loans) { loans.filter { it.status == "review" } }
    val totalDue = remember(activeLoans) { activeLoans.sumOf { it.remainingAmount } }

    val oneDayUnlockTarget = 550.0
    val isOneDayUnlocked = user.coins >= oneDayUnlockTarget
    val coinsNeeded = (oneDayUnlockTarget - user.coins).toInt().coerceAtLeast(0)

    val firstName = remember(user.name) {
        user.name.trim().split(" ").firstOrNull()?.takeIf { it.isNotBlank() } ?: "Member"
    }
    val initials = remember(user.name) {
        if (user.name.isNotBlank()) {
            user.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }.take(2).joinToString("")
        } else "CB"
    }

    val cardBg = if (palette.isDark) SurfaceDark else BrandWhite
    val recentTransactions = remember(transactions) { transactions.take(3) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = bottomNavPadding + 16.dp)
    ) {
        // 1. Clean Top Header: Avatar + Greeting + Streak/Activity + Theme
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .pressScale(onClick = onNavigateToProfile)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BrandPurple)
                        .border(2.dp, if (palette.isDark) BrandLime else BrandCarbon, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Hi, $firstName",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "CIBIL ${user.cibilScore}",
                            color = palette.limeTextOnSurface,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(palette.textSecondary)
                        )
                        Text(
                            text = "${user.coins.toInt()} coins",
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleIconButton(
                    icon = Icons.Rounded.NotificationsNone,
                    contentDescription = "Activity Ledger",
                    onClick = onNavigateToActivity,
                    containerColor = cardBg,
                    iconTint = palette.textPrimary,
                    borderColor = palette.border,
                    showDot = activeLoans.isNotEmpty() || reviewLoans.isNotEmpty() || transactions.isNotEmpty(),
                    dotColor = BrandPurple
                )
                CircleIconButton(
                    icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle Theme",
                    onClick = onToggleTheme,
                    containerColor = cardBg,
                    iconTint = palette.textPrimary,
                    borderColor = palette.border
                )
            }
        }

        if (remoteAppConfig.homeTickerText.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (palette.isDark) SurfaceDarkAlt else BrandCarbon)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = remoteAppConfig.homeTickerText,
                    color = BrandLime,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (activeFestival != null && activeFestival.greetingTitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            val festBg = parseHexColor(activeFestival.bannerBgHex, BrandCarbon)
            val festText = parseHexColor(activeFestival.bannerTextHex, BrandWhite)
            val festBadge = parseHexColor(activeFestival.secondaryHex, BrandPurple)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(festBg)
                    .border(1.dp, parseHexColor(activeFestival.accentHex, BrandLime).copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .clickable {
                        when (activeFestival.ctaRoute.lowercase()) {
                            "earn" -> onNavigateToEarn()
                            "learn" -> onNavigateToLearn()
                            "borrow" -> onNavigateToBorrow("")
                            else -> {}
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (activeFestival.badgeLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(festBadge)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = activeFestival.badgeLabel,
                                color = BrandCarbon,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = activeFestival.greetingTitle,
                        color = festText,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    if (activeFestival.greetingSubtitle.isNotBlank()) {
                        Text(
                            text = activeFestival.greetingSubtitle,
                            color = festText.copy(alpha = 0.78f),
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (activeFestival.ctaText.isNotBlank()) {
                    StatusPill(
                        text = activeFestival.ctaText,
                        backgroundColor = parseHexColor(activeFestival.accentHex, BrandLime),
                        textColor = BrandCarbon
                    )
                }
            }
        }

        if (homeBanner != null && homeBanner.title.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            val bannerBg = when (homeBanner.tone) {
                "lime" -> BrandLime
                "red" -> EmergencyRed
                "carbon" -> BrandCarbon
                "white" -> BrandWhite
                else -> BrandPurple
            }
            val bannerInk = if (homeBanner.tone == "red" || homeBanner.tone == "carbon") BrandWhite else BrandCarbon
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bannerBg)
                    .clickable {
                        val link = homeBanner.ctaLink.trim()
                        when (link.lowercase()) {
                            "earn" -> onNavigateToEarn()
                            "learn" -> onNavigateToLearn()
                            "borrow" -> onNavigateToBorrow("")
                            "profile" -> onNavigateToProfile()
                            else -> {
                                if (link.startsWith("http://") || link.startsWith("https://")) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                                    }
                                }
                            }
                        }
                    }
                    .padding(14.dp)
            ) {
                Text(
                    text = homeBanner.title,
                    color = bannerInk,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (homeBanner.body.isNotBlank()) {
                    Text(
                        text = homeBanner.body,
                        color = bannerInk.copy(alpha = 0.8f),
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Interactive Flippable Acid Lime Hero Card (tap to see full credit limit breakdown!)
        StaggeredEntrance(index = 0) {
            FlippableHeroCard(
                flipped = cardFlipped,
                user = user,
                totalLimit = totalLimit,
                availableCredit = totalAvailableCredit,
                personalAvailable = personalAvailable,
                utilizationPct = utilizationPct,
                activeLoanCount = activeLoans.size,
                isDarkSurface = palette.isDark,
                walletValidThru = remoteAppConfig.walletValidThru.ifBlank { "12/29" },
                walletTag = activeFestival?.walletTag ?: "",
                onToggleFlip = { cardFlipped = !cardFlipped }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. Available Balance Hero + Rotated Stamp Badge
        StaggeredEntrance(index = 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "AVAILABLE CREDIT",
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AnimatedContent(
                            targetState = balanceVisible,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f, animationSpec = tween(180))) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.8f, animationSpec = tween(120)))
                            },
                            label = "EyeToggleIcon"
                        ) { visible ->
                            Icon(
                                imageVector = if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (visible) "Hide balance" else "Show balance",
                                tint = if (visible) palette.textSecondary else palette.purpleTextOnSurface,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { balanceVisible = !balanceVisible }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    RollingBalanceText(
                        wholeText = wholePart.toString(),
                        decimalText = decimalPart,
                        visible = balanceVisible,
                        primaryColor = palette.textPrimary,
                        secondaryColor = palette.textSecondary,
                        modifier = Modifier.clickable { balanceVisible = !balanceVisible }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "of ₹${totalLimit.toInt()} across 3 lines • Tap card",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { cardFlipped = !cardFlipped }
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                StickerTag(
                    text = "SMALL\nSTEPS\nBIG CREDIT",
                    backgroundColor = if (palette.isDark) SurfaceDarkAlt else BrandCarbon,
                    textColor = BrandWhite,
                    rotation = -5f,
                    fontSize = 10.sp,
                    cornerRadius = 10.dp,
                    horizontalPadding = 12.dp,
                    verticalPadding = 11.dp,
                    modifier = Modifier.border(
                        width = if (palette.isDark) 1.dp else 0.dp,
                        color = if (palette.isDark) BorderDark else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                )
            }
        }

        // Active Loan Due Alert (shown only when the user actually has an active loan)
        if (activeLoans.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            StaggeredEntrance(index = 2) {
                val firstLoan = activeLoans.first()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale { onOpenRepaymentModal(firstLoan.id, false) }
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (palette.isDark) SurfaceDark else BrandCarbon)
                        .border(1.dp, SemanticDangerSoft.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SemanticDangerSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = BrandCarbon,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeLoans.size} active loan${if (activeLoans.size > 1) "s" else ""} due",
                            color = BrandWhite,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "₹${totalDue.toInt()} outstanding • Repay to boost limit",
                            color = TextMutedDark,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = "Pay now",
                        backgroundColor = BrandLime,
                        textColor = BrandCarbon
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 6. Your Credit Lines (compact staggered 2-column grid)
        Text(
            text = "Your credit lines",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.4).sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Show any active or under-review loans prominently above the staggered grid
            if (reviewLoans.isNotEmpty() || activeLoans.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(reviewLoans) { loan ->
                        CreditLineCard(
                            title = loan.title,
                            amount = loan.remainingAmount,
                            subtitle = "Under verification",
                            badge = "In review",
                            cardColor = cardBg,
                            borderColor = palette.border,
                            badgeBg = ChartOrange,
                            badgeText = BrandCarbon,
                            contentColor = palette.textPrimary,
                            subColor = palette.textSecondary,
                            ctaBg = palette.textPrimary,
                            ctaText = palette.background,
                            buttonText = "View status",
                            onButtonClick = onNavigateToActivity
                        )
                    }

                    items(activeLoans) { loan ->
                        CreditLineCard(
                            title = loan.title,
                            amount = loan.remainingAmount,
                            subtitle = "Disbursed ${loan.disbursedDate}",
                            badge = "Active",
                            cardColor = BrandCarbon,
                            borderColor = if (palette.isDark) BorderDark else BrandCarbon,
                            badgeBg = SemanticDangerSoft,
                            badgeText = BrandCarbon,
                            contentColor = BrandWhite,
                            subColor = TextMutedDark,
                            ctaBg = BrandLime,
                            ctaText = BrandCarbon,
                            buttonText = "Repay now",
                            secondaryButtonText = if (loan.extendCount < 2) "Extend 10d" else null,
                            onButtonClick = { onOpenRepaymentModal(loan.id, false) },
                            onSecondaryButtonClick = { onOpenRepaymentModal(loan.id, true) }
                        )
                    }
                }
            }

            // Staggered 2-column grid: 2 stacked tiles left | slightly taller Medical + rectangular CIBIL right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactCreditTile(
                        title = "One Day Cash",
                        amount = "₹${user.oneDayLimit.toInt()}",
                        subtitle = if (isOneDayUnlocked) "0% APR • midnight" else "Need $coinsNeeded coins",
                        badge = if (isOneDayUnlocked) "0% APR" else "Locked",
                        icon = Icons.Rounded.Bolt,
                        cardColor = BrandLime,
                        contentColor = BrandCarbon,
                        subColor = BrandCarbon.copy(alpha = 0.72f),
                        badgeBg = BrandCarbon,
                        badgeText = BrandLime,
                        ctaBg = BrandCarbon,
                        ctaText = BrandWhite,
                        buttonText = if (isOneDayUnlocked) "Get cash" else "Earn coins",
                        onClick = {
                            if (isOneDayUnlocked) onNavigateToBorrow("one-day") else onNavigateToEarn()
                        }
                    )

                    CompactCreditTile(
                        title = "Personal Cash",
                        amount = "₹${personalAvailable.toInt()}",
                        subtitle = "20 or 30 days tenure",
                        badge = "Popular",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        cardColor = BrandPurple,
                        contentColor = BrandCarbon,
                        subColor = BrandCarbon.copy(alpha = 0.76f),
                        badgeBg = BrandCarbon,
                        badgeText = BrandWhite,
                        ctaBg = BrandCarbon,
                        ctaText = BrandWhite,
                        buttonText = "Apply now",
                        onClick = { onNavigateToBorrow("personal") }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TallMedicalLineCard(
                        amount = "₹${user.emergencyLimit.toInt()}",
                        onClick = { onNavigateToBorrow("emergency") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.75f)
                    )

                    DailySpinMiniCard(
                        isDark = palette.isDark,
                        onClick = onNavigateToEarn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 7. Electric Purple "EARN MORE" Promo Banner (signature reference card + live streak/coin cue)
        StaggeredEntrance(index = 4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(onClick = onNavigateToEarn)
                    .clip(RoundedCornerShape(26.dp))
                    .background(BrandPurple)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = "${user.coins.toInt()} coins",
                            backgroundColor = BrandCarbon,
                            textColor = BrandLime
                        )
                        StatusPill(
                            text = "${user.streakDays}d streak",
                            backgroundColor = BrandWhite,
                            textColor = BrandCarbon
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "EARN MORE",
                        color = BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        lineHeight = 27.sp,
                        letterSpacing = (-0.8).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Spin, flip & finish quizzes to waive fees.",
                        color = BrandCarbon.copy(alpha = 0.8f),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                CrownBadgeGraphic(
                    crownColor = BrandLime,
                    inkColor = BrandCarbon,
                    modifier = Modifier.size(78.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 8. Recent Activity Peek (real user ledger — connects Home straight to the Donut Activity screen!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent activity",
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                letterSpacing = (-0.3).sp
            )
            Text(
                text = "See all",
                color = palette.purpleTextOnSurface,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onNavigateToActivity() }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (recentTransactions.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(onClick = onNavigateToActivity)
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (palette.isDark) SurfaceDarkAlt else CanvasLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DonutLarge,
                        contentDescription = null,
                        tint = palette.purpleTextOnSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "View your credit mix",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "No disbursals yet — tap to inspect limits & export CSV",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                recentTransactions.forEach { tx ->
                    val isRepayment = tx.type == "repayment"
                    val isExtension = tx.type == "extension"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToActivity() }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isRepayment -> ChartLime
                                        isExtension -> ChartBlue
                                        else -> ChartPurple
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isRepayment -> Icons.Rounded.ArrowUpward
                                    isExtension -> Icons.Rounded.Update
                                    else -> Icons.Rounded.ArrowDownward
                                },
                                contentDescription = null,
                                tint = BrandCarbon,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                color = palette.textPrimary,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tx.date,
                                color = palette.textSecondary,
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${if (isRepayment) "+" else "-"}₹${tx.amount.toInt()}",
                            color = if (isRepayment) palette.limeTextOnSurface else palette.textPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 9. Partner Offer Card + Live Activity Ticker
        NativeAdCard(onAdClick = { onNavigateToBorrow("personal") })
        Spacer(modifier = Modifier.height(12.dp))
        SocialProofTicker()

        Spacer(modifier = Modifier.height(16.dp))

        // 10. Clean Collapsible Simulator Controls (keeps testing power out of the main hero flow!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale { showSimulator = !showSimulator }
                .clip(RoundedCornerShape(999.dp))
                .background(if (palette.isDark) SurfaceDark else Color(0xFFEBEBE7))
                .border(1.dp, palette.border, RoundedCornerShape(999.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Simulator controls",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = if (showSimulator) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        if (remoteAppConfig.enableAds && remoteAppConfig.homeSponsorEnabled && remoteAppConfig.homeSponsorTitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .clickable(enabled = remoteAppConfig.homeSponsorUrl.isNotBlank()) {
                        val url = remoteAppConfig.homeSponsorUrl.trim()
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SPONSORED",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = remoteAppConfig.homeSponsorTitle,
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (remoteAppConfig.homeSponsorSubtitle.isNotBlank()) {
                        Text(
                            text = remoteAppConfig.homeSponsorSubtitle,
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp
                        )
                    }
                }
                StatusPill(
                    text = remoteAppConfig.homeSponsorCta.ifBlank { "View" },
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon
                )
            }
        }

        val homeNativeAds = if (remoteAppConfig.enableAds) {
            remoteAds.filter { it.placement == "home_native" && it.title.isNotBlank() }
        } else {
            emptyList()
        }
        homeNativeAds.forEach { ad ->
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .clickable(enabled = ad.targetUrl.isNotBlank()) {
                        val url = ad.targetUrl.trim()
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ad.sponsor.isNotBlank()) "SPONSORED · ${ad.sponsor.uppercase()}" else "SPONSORED",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ad.title,
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (ad.description.isNotBlank()) {
                        Text(
                            text = ad.description,
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp
                        )
                    }
                }
                StatusPill(
                    text = ad.ctaText.ifBlank { "View" },
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon
                )
            }
        }

        AnimatedVisibility(
            visible = showSimulator,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                TimeMachineBar(
                    formattedTime = formattedTime,
                    onAdvanceTime = onAdvanceTime,
                    onResetDb = onResetDb
                )
            }
        }
    }
}

/**
 * Interactive tilted Acid Lime hero card that flips on tap to reveal
 * a quick credit-line snapshot (limit, used, one-day, emergency, coins).
 */
@Composable
private fun FlippableHeroCard(
    flipped: Boolean,
    user: UserEntity,
    totalLimit: Double,
    availableCredit: Double,
    personalAvailable: Double,
    utilizationPct: Int,
    activeLoanCount: Int,
    isDarkSurface: Boolean,
    walletValidThru: String = "12/29",
    walletTag: String = "",
    onToggleFlip: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "HeroCardFlip"
    )
    val showBack = rotation > 90f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
    ) {
        if (!showBack) {
            HeroCreditCard(
                userName = user.name,
                cibilScore = user.cibilScore,
                creditLimit = totalLimit,
                activeBalance = user.activeBalance,
                isDarkSurface = isDarkSurface,
                onCardClick = onToggleFlip,
                userId = user.id,
                userPhone = user.phone,
                walletValidThru = walletValidThru,
                walletTag = walletTag
            )
        } else {
            val shortRef = remember(user.id, user.phone) {
                val src = user.phone.filter { it.isDigit() }.ifBlank { user.id.ifBlank { "CB00" } }
                val tail = if (src.length >= 4) src.takeLast(4) else "%04d".format((src.hashCode() and 0x7FFFFFFF) % 10000)
                "CB-$tail"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 6.dp)
                    .graphicsLayer { rotationY = 180f }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(206.dp)
                        .padding(horizontal = 4.dp)
                        .rotate(1.6f)
                        .pressScale(onClick = onToggleFlip)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isDarkSurface) SurfaceDark else BrandCarbon)
                        .border(1.dp, BrandLime, RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Magnetic stripe bar across top of card back
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(Color(0xFF0E0E0E))
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SnapshotMetric("Available", "₹${availableCredit.toInt()}", BrandLime)
                            SnapshotMetric("Used", "₹${user.activeBalance.toInt()}", BrandPurple)
                            SnapshotMetric("Active", "$activeLoanCount", BrandWhite)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SnapshotMetric("One Day", "₹${user.oneDayLimit.toInt()}", BrandWhite)
                            SnapshotMetric("Personal", "₹${personalAvailable.toInt()}", BrandWhite)
                            SnapshotMetric("Medical", "₹${user.emergencyLimit.toInt()}", EmergencyRed)
                        }
                    }

                    // Bottom signature / wallet reference strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SurfaceDarkAlt)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ID  $shortRef  •  VALID $walletValidThru",
                                color = BrandWhite,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Text(
                            text = "Tap to flip",
                            color = BrandLime,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotMetric(label: String, value: String, valueColor: Color) {
    Column {
        Text(
            text = label,
            color = TextMutedDark,
            fontFamily = BodyFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = DisplayFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun CreditLineCard(
    title: String,
    amount: Double,
    subtitle: String,
    badge: String,
    cardColor: Color,
    borderColor: Color,
    badgeBg: Color,
    badgeText: Color,
    contentColor: Color,
    subColor: Color,
    ctaBg: Color,
    ctaText: Color,
    buttonText: String,
    secondaryButtonText: String? = null,
    onButtonClick: () -> Unit,
    onSecondaryButtonClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .width(268.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cardColor)
            .border(
                width = if (borderColor == Color.Transparent) 0.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(24.dp)
            )
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = contentColor,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = badge,
                backgroundColor = badgeBg,
                textColor = badgeText
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "₹${amount.toInt()}",
            color = contentColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            letterSpacing = (-0.8).sp
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = subtitle,
            color = subColor,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .pressScale(onClick = onButtonClick)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ctaBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buttonText,
                    color = ctaText,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }

            if (secondaryButtonText != null && onSecondaryButtonClick != null) {
                OutlinedButton(
                    onClick = onSecondaryButtonClick,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                    border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Text(
                        text = secondaryButtonText,
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Compact left-column credit line card for the staggered grid.
 */
@Composable
private fun CompactCreditTile(
    title: String,
    amount: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    cardColor: Color,
    contentColor: Color,
    subColor: Color,
    badgeBg: Color,
    badgeText: Color,
    ctaBg: Color,
    ctaText: Color,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = contentColor,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeBg)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = badgeText,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = amount,
                    color = contentColor,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    letterSpacing = (-0.6).sp,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    color = subColor,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ctaBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = buttonText,
                    tint = ctaText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Bold solid red Emergency Medical card in the right column of the staggered grid,
 * paired with a rectangular DailySpinMiniCard below it.
 */
@Composable
private fun TallMedicalLineCard(
    amount: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .pressScale(onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(EmergencyRed)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(BrandCarbon),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MedicalServices,
                    contentDescription = "Medical Line",
                    tint = BrandWhite,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(BrandCarbon)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Medical",
                    color = EmergencyRed,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Emergency",
                    color = BrandCarbon,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Text(
                    text = amount,
                    color = BrandCarbon,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 25.sp,
                    letterSpacing = (-0.7).sp,
                    maxLines = 1
                )
                Text(
                    text = "Hospital & college bills",
                    color = BrandCarbon.copy(alpha = 0.78f),
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(BrandCarbon),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Apply medical",
                    tint = BrandWhite,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Cool rectangular Daily Spin mini-card beneath the red Medical card
 * featuring a crisp flat 6-slice wheel graphic and PLAY pill badge.
 */
@Composable
private fun DailySpinMiniCard(
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .pressScale(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) SurfaceDarkAlt else BrandCarbon)
            .border(
                width = 1.dp,
                color = if (isDark) Color(0xFF343434) else BrandCarbon,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(BrandLime)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "PLAY",
                    color = BrandCarbon,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 8.sp,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Daily Spin",
                color = BrandWhite,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = (-0.2).sp,
                maxLines = 1
            )
        }

        // Crisp flat 6-slice mini prize wheel (zero gradients/glows)
        Box(
            modifier = Modifier.size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val colors = listOf(ChartLime, ChartPurple, EmergencyRed, ChartOrange, ChartBlue, ChartPink)
                val sweep = 360f / colors.size
                colors.forEachIndexed { i, col ->
                    drawArc(
                        color = col,
                        startAngle = i * sweep,
                        sweepAngle = sweep,
                        useCenter = true
                    )
                }
                drawCircle(
                    color = BrandCarbon,
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(BrandCarbon)
                    .border(1.5.dp, BrandWhite, CircleShape)
            )
            Canvas(
                modifier = Modifier
                    .size(8.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (-3).dp)
            ) {
                val tri = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(tri, color = BrandWhite)
            }
        }
    }
}

/**
 * Right-to-left 3D rotating number-dial balance reveal/mask animation.
 * Each character slot spins inside a clipped drum, cascading from the
 * rightmost decimal digit toward the left with zero horizontal jitter.
 */
@Composable
private fun RollingBalanceText(
    wholeText: String,
    decimalText: String,
    visible: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val totalDigits = wholeText.length + decimalText.length

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = "₹",
            color = primaryColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 38.sp,
            letterSpacing = (-0.5).sp
        )
        Spacer(modifier = Modifier.width(1.dp))

        // Integer digits (cascade continues from right side including decimals)
        wholeText.forEachIndexed { idx, ch ->
            val indexFromRight = (totalDigits - 1) - idx
            DialDigitSlot(
                char = ch.toString(),
                maskedChar = "•",
                visible = visible,
                delayMs = indexFromRight * 40L,
                color = primaryColor,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Decimal digits (rightmost slots spin first!)
        decimalText.forEachIndexed { idx, ch ->
            val globalIdx = wholeText.length + idx
            val indexFromRight = (totalDigits - 1) - globalIdx
            DialDigitSlot(
                char = ch.toString(),
                maskedChar = if (ch == '.') "." else "•",
                visible = visible,
                delayMs = indexFromRight * 40L,
                color = secondaryColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun DialDigitSlot(
    char: String,
    maskedChar: String,
    visible: Boolean,
    delayMs: Long,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    // 0f = actual digit facing front, 1f = masked bullet facing front
    val progress = remember { Animatable(if (visible) 0f else 1f) }
    val isDotSeparator = char == "."

    LaunchedEffect(visible) {
        delay(delayMs)
        progress.animateTo(
            targetValue = if (visible) 0f else 1f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        // Invisible anchor keeps exact character width so the balance never shifts horizontally
        Text(
            text = char,
            fontFamily = DisplayFontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            modifier = Modifier.graphicsLayer { alpha = 0f }
        )

        if (isDotSeparator) {
            // Softly dim decimal separator while digits dial around it
            Text(
                text = char,
                color = color,
                fontFamily = DisplayFontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - (progress.value * 0.65f)
                }
            )
        } else {
            // Real digit rolls upward and rotates backward on hide
            Text(
                text = char,
                color = color,
                fontFamily = DisplayFontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                modifier = Modifier.graphicsLayer {
                    val p = progress.value
                    alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                    rotationX = p * 90f
                    translationY = -p * size.height * 0.65f
                    cameraDistance = 12f * density
                }
            )

            // Mask bullet rolls in from below and rotates to front on hide
            Text(
                text = maskedChar,
                color = color,
                fontFamily = DisplayFontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                modifier = Modifier.graphicsLayer {
                    val m = 1f - progress.value
                    alpha = (1f - m * 1.15f).coerceIn(0f, 1f)
                    rotationX = -m * 90f
                    translationY = m * size.height * 0.65f
                    cameraDistance = 12f * density
                }
            )
        }
    }
}
