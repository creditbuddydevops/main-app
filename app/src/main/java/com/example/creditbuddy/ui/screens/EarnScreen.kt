package com.example.creditbuddy.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.creditbuddy.utils.ImageCompressor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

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
    val coroutineScope = rememberCoroutineScope()

    // Mini-Game 1: Real Animated Coin Flip State
    var isFlipping by remember { mutableStateOf(false) }
    var coinFlipResult by remember { mutableStateOf<String?>(null) }
    val coinRotation = remember { Animatable(0f) }

    // Mini-Game 2: Real Animated Lucky Spin Wheel State
    var isSpinning by remember { mutableStateOf(false) }
    var spinRewardMessage by remember { mutableStateOf<String?>(null) }
    val wheelRotation = remember { Animatable(0f) }

    // Campus Ambassador Upload State
    var uploadedTaskImageUri by remember { mutableStateOf<Uri?>(null) }
    var isTaskSubmitted by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            uploadedTaskImageUri = it
            val bytes = ImageCompressor.compressImageUri(context, it)
            if (bytes != null) {
                isTaskSubmitted = true
                onEarnCoins(50.0, "Campus Ambassador Task")
            }
        }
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
                text = "Rewards hub",
                backgroundColor = if (palette.isDark) SurfaceDarkAlt else BrandCarbon,
                textColor = BrandLime,
                leadingIcon = Icons.Rounded.AutoAwesome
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
            mainText = "Earn more",
            accentItalic = "rewards",
            mainColor = palette.textPrimary,
            accentColor = palette.purpleTextOnSurface,
            fontSize = 36.sp,
            lineHeight = 38.sp
        )

        if (earnBanner != null && earnBanner.title.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            val bannerBg = when (earnBanner.tone) {
                "lime" -> BrandLime
                "red" -> EmergencyRed
                "carbon" -> BrandCarbon
                "white" -> BrandWhite
                else -> BrandPurple
            }
            val bannerInk = if (earnBanner.tone == "red" || earnBanner.tone == "carbon") BrandWhite else BrandCarbon
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bannerBg)
                    .clickable(enabled = earnBanner.ctaLink.isNotBlank()) {
                        val link = earnBanner.ctaLink.trim()
                        if (link.startsWith("http://") || link.startsWith("https://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                            }
                        }
                    }
                    .padding(14.dp)
            ) {
                Text(
                    text = earnBanner.title,
                    color = bannerInk,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (earnBanner.body.isNotBlank()) {
                    Text(
                        text = earnBanner.body,
                        color = bannerInk.copy(alpha = 0.8f),
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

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
                    Text("Rewards temporarily paused", color = palette.textPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Your Buddy Coins balance is safe and will be right here when rewards reopen.", color = palette.textSecondary, fontFamily = BodyFontFamily, fontSize = 12.sp)
                }
            }
            return@Column
        }

        if (earnBanner != null && earnBanner.title.isNotBlank()) {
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
                    .clickable(enabled = earnBanner.ctaLink.isNotBlank()) { onRemoteAction(earnBanner.ctaLink) }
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
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Hero Coins Balance Card (Electric Purple + Lime sticker)
        StaggeredEntrance(index = 0) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(BrandPurple)
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BUDDY COINS BALANCE",
                            color = BrandCarbon.copy(alpha = 0.72f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${user.coins.toInt()}",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 42.sp,
                            letterSpacing = (-1.2).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Use coins to waive extension fees",
                            color = BrandCarbon.copy(alpha = 0.78f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                    CoinStackGraphic(
                        primary = BrandLime,
                        secondary = BrandCarbon,
                        modifier = Modifier.size(72.dp)
                    )
                }

                StickerTag(
                    text = "PLAY & UNLOCK",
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

        Spacer(modifier = Modifier.height(26.dp))

        // Section 1: Daily Mini-Games (respecting remote `coinFlipEnabled` & `spinWheelEnabled`)
        if (remoteEarnConfig.coinFlipEnabled || remoteEarnConfig.spinWheelEnabled) {
        Text(
            text = "Daily mini-games",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        StaggeredEntrance(index = 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Game 1: Animated Coin Flip
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (palette.isDark) SurfaceDark else BrandWhite)
                        .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Coin Flip",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .graphicsLayer {
                                rotationY = coinRotation.value
                                cameraDistance = 12f * density
                            }
                            .clip(CircleShape)
                            .background(BrandLime)
                            .border(3.dp, BrandCarbon, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = coinFlipResult ?: "CB",
                                color = BrandCarbon,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (coinFlipResult != null) 14.sp else 20.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .pressScale(enabled = !isFlipping && remoteEarnConfig.coinFlipEnabled) {
                                isFlipping = true
                                coinFlipResult = null
                                coroutineScope.launch {
                                    coinRotation.animateTo(
                                        targetValue = coinRotation.value + 1080f,
                                        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                                    )
                                    val isHeads = Random.nextBoolean()
                                    val reward = if (isHeads) remoteEarnConfig.coinFlipRewardWin.toDouble() else remoteEarnConfig.coinFlipRewardLose.toDouble()
                                    coinFlipResult = if (isHeads) "HEADS" else "TAILS"
                                    onEarnCoins(reward, "Coin Flip ($coinFlipResult)")
                                    isFlipping = false
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isFlipping) SurfaceDarkAlt else BrandLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isFlipping) "Flipping..." else "Flip coin",
                            color = if (isFlipping) TextMutedDark else BrandCarbon,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                // Game 2: Animated Lucky Spin Wheel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (palette.isDark) SurfaceDark else BrandWhite)
                        .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = spinRewardMessage ?: "Lucky Wheel",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier.size(78.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .rotate(wheelRotation.value)
                        ) {
                            val fallbackColors = listOf(ChartLime, ChartPurple, ChartPink, ChartOrange, ChartBlue, ChartLime)
                            val colors = if (remoteEarnConfig.spinSlices.size >= 2) {
                                remoteEarnConfig.spinSlices.map { parseHexColor(it.colorHex, ChartLime) }
                            } else {
                                fallbackColors
                            }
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
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(BrandCarbon)
                                .border(2.dp, BrandWhite, CircleShape)
                        )
                        // Top pointer triangle
                        Canvas(
                            modifier = Modifier
                                .size(14.dp)
                                .align(Alignment.TopCenter)
                                .offset(y = (-5).dp)
                        ) {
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
                            .height(42.dp)
                            .pressScale(enabled = !isSpinning && remoteEarnConfig.spinWheelEnabled) {
                                isSpinning = true
                                coroutineScope.launch {
                                    val extra = 1080f + (Random.nextInt(6) * 60f)
                                    wheelRotation.animateTo(
                                        targetValue = wheelRotation.value + extra,
                                        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
                                    )
                                    val reward = if (remoteEarnConfig.spinSlices.size >= 2) {
                                        val totalW = remoteEarnConfig.spinSlices.sumOf { it.weight.coerceAtLeast(1) }
                                        var pick = Random.nextInt(totalW)
                                        var chosen = remoteEarnConfig.spinSlices.first()
                                        for (slice in remoteEarnConfig.spinSlices) {
                                            pick -= slice.weight.coerceAtLeast(1)
                                            if (pick < 0) {
                                                chosen = slice
                                                break
                                            }
                                        }
                                        chosen.coins.toDouble()
                                    } else {
                                        listOf(3.0, 5.0, 10.0, 15.0, 20.0, 25.0).random()
                                    }
                                    spinRewardMessage = if (reward > 0) "+${reward.toInt()} Coins" else "Try Again"
                                    if (reward > 0) {
                                        onEarnCoins(reward, "Lucky Wheel")
                                    }
                                    isSpinning = false
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSpinning) SurfaceDarkAlt else BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSpinning) "Spinning..." else "Spin wheel",
                            color = if (isSpinning) TextMutedDark else BrandCarbon,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Section 2: Watch & Earn Ads (respects global `enableAds` & `watchAdsEnabled`)
        if (adsEnabled && remoteEarnConfig.watchAdsEnabled) {
        Text(
            text = "Watch & earn",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        val adPalette = listOf(ChartLime, ChartPurple, ChartPink, ChartOrange)
        val remoteWatchAds = remoteAds.filter { it.placement == "watch_earn" }
        val adSlots = if (remoteWatchAds.isNotEmpty()) {
            remoteWatchAds.mapIndexed { idx, slot ->
                Triple(slot.title, slot.rewardCoins, adPalette[idx % adPalette.size])
            }
        } else {
            listOf(
                Triple("HDFC Credit Line", 15, ChartLime),
                Triple("KreditBee Partner", 10, ChartPurple),
                Triple("Bajaj Finserv Flexi", 12, ChartPink),
                Triple("Creditbuddy Promo", 15, ChartOrange)
            )
        }

        adSlots.chunked(2).forEachIndexed { rowIdx, row ->
            StaggeredEntrance(index = rowIdx + 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { (title, coins, accentColor) ->
                        AdCardItem(
                            title = title,
                            coins = coins,
                            accentColor = accentColor,
                            palette = palette,
                            onWatchComplete = { onEarnCoins(coins.toDouble(), title) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        val earnBannerAds = remoteAds.filter { it.placement == "earn_banner" && it.title.isNotBlank() }
        earnBannerAds.forEach { ad ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .clickable(enabled = ad.targetUrl.isNotBlank()) {
                        SecurityManager.openSafeHttpsUrl(context, ad.targetUrl)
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
                        letterSpacing = 0.6.sp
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
            Spacer(modifier = Modifier.height(12.dp))
        }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Section 3: Campus Ambassador Task (controlled live from Earn & Rewards dashboard)
        if (remoteEarnConfig.campusAmbassadorEnabled) {
        Text(
            text = "Campus task",
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(BrandLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = BrandCarbon,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = remoteEarnConfig.campusAmbassadorTitle.ifBlank { "College Ambassador" },
                            color = palette.textPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = remoteEarnConfig.campusAmbassadorPrompt.ifBlank { "Share a story or poster on campus & upload proof" },
                            color = palette.textSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScale { imagePickerLauncher.launch("image/*") }
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isTaskSubmitted) BrandLime else BrandCarbon)
                        .border(
                            width = if (palette.isDark && !isTaskSubmitted) 1.dp else 0.dp,
                            color = if (palette.isDark && !isTaskSubmitted) BrandLime else Color.Transparent,
                            shape = RoundedCornerShape(999.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isTaskSubmitted) Icons.Rounded.CheckCircle else Icons.Rounded.UploadFile,
                            contentDescription = null,
                            tint = if (isTaskSubmitted) BrandCarbon else BrandLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isTaskSubmitted) "Task submitted & verified" else "Upload proof screenshot",
                            color = if (isTaskSubmitted) BrandCarbon else BrandWhite,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            StickerTag(
                text = "+${remoteEarnConfig.campusAmbassadorRewardCoins} COINS",
                backgroundColor = BrandLime,
                textColor = BrandCarbon,
                rotation = 6f,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-12).dp, y = (-8).dp)
            )
        }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Section 4: Referral Tiers (live from dashboard Earn & Rewards!)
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
                        amountText = "+${tier.bonusCoins} coins",
                        percentText = "${tier.minReferrals}+",
                        icon = Icons.Rounded.EmojiEvents,
                        badgeColor = tierColors[idx % tierColors.size],
                        titleColor = palette.textPrimary,
                        subColor = palette.textSecondary
                    )
                }
            } else {
                BreakdownCategoryRow(
                    title = "Starter Tier",
                    amountText = "₹1,000",
                    percentText = "0-4",
                    icon = Icons.Rounded.Flag,
                    badgeColor = ChartLime,
                    titleColor = palette.textPrimary,
                    subColor = palette.textSecondary
                )
                BreakdownCategoryRow(
                    title = "Bronze Tier",
                    amountText = "₹3,000",
                    percentText = "5-14",
                    icon = Icons.Rounded.Groups,
                    badgeColor = ChartPurple,
                    titleColor = palette.textPrimary,
                    subColor = palette.textSecondary
                )
                BreakdownCategoryRow(
                    title = "Silver Tier",
                    amountText = "₹6,000",
                    percentText = "15-29",
                    icon = Icons.Rounded.WorkspacePremium,
                    badgeColor = ChartPink,
                    titleColor = palette.textPrimary,
                    subColor = palette.textSecondary
                )
                BreakdownCategoryRow(
                    title = "Gold Tier",
                    amountText = "₹10,000",
                    percentText = "30+",
                    icon = Icons.Rounded.EmojiEvents,
                    badgeColor = ChartOrange,
                    titleColor = palette.textPrimary,
                    subColor = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun AdCardItem(
    title: String,
    coins: Int,
    accentColor: Color,
    palette: AppPalette,
    onWatchComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isWatching by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(8) }
    var isWatched by remember { mutableStateOf(false) }

    LaunchedEffect(isWatching) {
        if (isWatching) {
            countdown = 8
            while (countdown > 0) {
                delay(1000)
                countdown--
            }
            isWatching = false
            isWatched = true
            onWatchComplete()
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (palette.isDark) SurfaceDark else BrandWhite)
            .border(
                width = 1.dp,
                color = if (isWatched) BrandLime else palette.border,
                shape = RoundedCornerShape(22.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = BrandCarbon,
                    modifier = Modifier.size(18.dp)
                )
            }
            StatusPill(
                text = "+$coins",
                backgroundColor = if (palette.isDark) SurfaceDarkAlt else CanvasLight,
                textColor = palette.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = title,
            color = palette.textPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (isWatching) {
            val progress = (8 - countdown) / 8f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(SurfaceDarkAlt)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(BrandLime)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pressScale(enabled = !isWatched && !isWatching) { isWatching = true }
                .clip(RoundedCornerShape(999.dp))
                .background(
                    when {
                        isWatched -> SurfaceDarkAlt
                        isWatching -> BrandPurple
                        else -> BrandLime
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    isWatched -> "Watched"
                    isWatching -> "${countdown}s left"
                    else -> "Watch ad"
                },
                color = if (isWatched) BrandLime else BrandCarbon,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}
