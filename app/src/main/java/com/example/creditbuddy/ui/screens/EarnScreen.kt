package com.example.creditbuddy.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.creditbuddy.data.RemoteAdSlot
import com.example.creditbuddy.data.RemoteBanner
import com.example.creditbuddy.data.RemoteEarnConfig
import com.example.creditbuddy.data.UserEntity
import com.example.creditbuddy.data.parseHexColor
import com.example.creditbuddy.security.SecurityManager
import com.example.creditbuddy.theme.*
import com.example.creditbuddy.ui.components.*

@Composable
fun EarnScreen(
    user: UserEntity,
    isDarkTheme: Boolean = user.isDarkTheme,
    bottomNavPadding: Dp = 96.dp,
    earnEnabled: Boolean = true,
    adsEnabled: Boolean = true,
    remoteEarnConfig: RemoteEarnConfig = RemoteEarnConfig(),
    remoteAds: List<RemoteAdSlot> = emptyList(),
    earnBanner: RemoteBanner? = null,
    onDismissBanner: (String) -> Unit = {},
    onRemoteAction: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onEarnCoins: (Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val scrollState = rememberScrollState()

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
                text = "Preview",
                backgroundColor = if (palette.isDark) SurfaceDarkAlt else BrandCarbon,
                textColor = BrandLime,
                leadingIcon = Icons.Rounded.HourglassTop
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

        Spacer(modifier = Modifier.height(20.dp))

        EditorialHeadline(
            mainText = "Rewards",
            accentItalic = "coming soon",
            mainColor = palette.textPrimary,
            accentColor = palette.purpleTextOnSurface,
            fontSize = 36.sp,
            lineHeight = 38.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Preview upcoming games, partner offers, and campus tasks. Interactive rewards unlock at launch.",
            color = palette.textSecondary,
            fontFamily = BodyFontFamily,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        if (earnBanner != null && earnBanner.title.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            val bBg = when (earnBanner.tone) {
                "lime" -> BrandLime
                "red" -> EmergencyRed
                "carbon" -> BrandCarbon
                "white" -> BrandWhite
                else -> BrandPurple
            }
            val bInk = if (earnBanner.tone == "red" || earnBanner.tone == "carbon") BrandWhite else BrandCarbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bBg)
                    .clickable(enabled = earnBanner.ctaLink.isNotBlank()) {
                        val link = earnBanner.ctaLink.trim()
                        if (link.startsWith("https://")) {
                            SecurityManager.openSafeHttpsUrl(context, link)
                        } else {
                            onRemoteAction(link)
                        }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(earnBanner.title, color = bInk, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (earnBanner.body.isNotBlank()) {
                        Text(earnBanner.body, color = bInk.copy(alpha = 0.8f), fontFamily = BodyFontFamily, fontSize = 12.sp)
                    }
                }
                if (earnBanner.dismissible) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = bInk,
                        modifier = Modifier.size(18.dp).clickable { onDismissBanner(earnBanner.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Top Visible Sponsored Offers (above the fold on Earn!)
        if (adsEnabled) {
            val earnBannerAds = remoteAds.filter {
                (it.placement == "earn_banner" || it.placement == "home_native" || it.placement == "watch_earn") && it.title.isNotBlank()
            }
            if (earnBannerAds.isNotEmpty()) {
                earnBannerAds.take(2).forEach { ad ->
                    NativeAdCard(
                        sponsorLabel = if (ad.sponsor.isNotBlank()) "SPONSORED · ${ad.sponsor.uppercase()}" else "SPONSORED",
                        title = ad.title,
                        subtitle = ad.description.ifBlank { "Partner offer spotlight" },
                        ctaLabel = ad.ctaText.ifBlank { "Open" },
                        mediaUrl = ad.mediaUrl,
                        onAdClick = {
                            if (ad.targetUrl.startsWith("https://")) {
                                SecurityManager.openSafeHttpsUrl(context, ad.targetUrl)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            } else {
                NativeAdCard(
                    sponsorLabel = "SPONSORED",
                    title = "Partner rewards coming soon",
                    subtitle = "Featured brand offers and sponsored tasks will show right here",
                    ctaLabel = "Soon",
                    onAdClick = {}
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Hero Preview Card (no fake spendable balance clutter)
        StaggeredEntrance(index = 0) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(BrandPurple)
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "REWARDS PROGRAM",
                            color = BrandCarbon.copy(alpha = 0.72f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Opening soon",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp,
                            letterSpacing = (-0.8).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Complete Learn quizzes today to grow your streak.",
                            color = BrandCarbon.copy(alpha = 0.78f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                    CoinStackGraphic(
                        primary = BrandLime,
                        secondary = BrandCarbon,
                        modifier = Modifier.size(64.dp)
                    )
                }

                StickerTag(
                    text = "PREVIEW",
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon,
                    rotation = -6f,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-14).dp, y = (-10).dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (!earnEnabled) {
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
                    Text("Rewards paused", color = palette.textPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Check back shortly when rewards reopen.", color = palette.textSecondary, fontFamily = BodyFontFamily, fontSize = 12.sp)
                }
            }
            return@Column
        }

        // Section 1: Daily Mini-Games (read-only preview)
        Text(
            text = "Daily mini-games",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Coin Flip", color = palette.textPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(BrandLime)
                        .border(2.5.dp, BrandCarbon, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CB", color = BrandCarbon, fontFamily = DisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (palette.isDark) SurfaceDarkAlt else CanvasLight),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Coming soon", color = palette.textSecondary, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Lucky Wheel", color = palette.textPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val fallbackColors = listOf(ChartLime, ChartPurple, ChartPink, ChartOrange, ChartBlue, ChartLime)
                        val colors = if (remoteEarnConfig.spinSlices.size >= 2) {
                            remoteEarnConfig.spinSlices.map { parseHexColor(it.colorHex, ChartLime) }
                        } else fallbackColors
                        val sweep = 360f / colors.size
                        colors.forEachIndexed { i, col ->
                            drawArc(color = col, startAngle = i * sweep, sweepAngle = sweep, useCenter = true)
                        }
                        drawCircle(color = BrandCarbon, style = Stroke(width = 2.dp.toPx()))
                    }
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(BrandCarbon)
                            .border(2.dp, BrandWhite, CircleShape)
                    )
                    Canvas(modifier = Modifier.size(12.dp).align(Alignment.TopCenter).offset(y = (-4).dp)) {
                        val tri = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(tri, color = if (palette.isDark) BrandWhite else BrandCarbon)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (palette.isDark) SurfaceDarkAlt else CanvasLight),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Coming soon", color = palette.textSecondary, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section 2: Referral Tiers Preview
        Text(
            text = "Referral limit tiers",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (palette.isDark) SurfaceDark else BrandWhite)
                .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (remoteEarnConfig.referralTiers.isNotEmpty()) {
                val tierColors = listOf(ChartLime, ChartPurple, ChartPink, ChartOrange, ChartBlue)
                remoteEarnConfig.referralTiers.forEachIndexed { idx, tier ->
                    BreakdownCategoryRow(
                        title = tier.label.ifBlank { "Tier ${idx + 1}" },
                        amountText = "Soon",
                        percentText = "${tier.minReferrals}+",
                        icon = Icons.Rounded.EmojiEvents,
                        badgeColor = tierColors[idx % tierColors.size],
                        titleColor = palette.textPrimary,
                        subColor = palette.textSecondary
                    )
                }
            } else {
                BreakdownCategoryRow("Starter Tier", "Soon", "1+", Icons.Rounded.Flag, ChartLime, palette.textPrimary, palette.textSecondary)
                BreakdownCategoryRow("Connector Tier", "Soon", "5+", Icons.Rounded.Groups, ChartPurple, palette.textPrimary, palette.textSecondary)
                BreakdownCategoryRow("Campus Lead", "Soon", "15+", Icons.Rounded.EmojiEvents, ChartOrange, palette.textPrimary, palette.textSecondary)
            }
        }
    }
}
