package com.example.creditbuddy.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.creditbuddy.data.RemoteBanner
import com.example.creditbuddy.data.RemoteLearnModule
import com.example.creditbuddy.data.UserEntity
import com.example.creditbuddy.theme.*
import com.example.creditbuddy.ui.components.*

@Composable
fun LearnScreen(
    user: UserEntity,
    streakDays: Int = 4,
    isDarkTheme: Boolean = user.isDarkTheme,
    bottomNavPadding: Dp = 96.dp,
    learnEnabled: Boolean = true,
    remoteModules: List<RemoteLearnModule> = emptyList(),
    learnBanner: RemoteBanner? = null,
    onDismissBanner: (String) -> Unit = {},
    onRemoteAction: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onQuizCompleted: (coins: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var selectedModuleIndex by remember { mutableStateOf<Int?>(null) }
    val completedModules = remember { mutableStateMapOf<Int, Boolean>() }

    val badgeColors = listOf(ChartLime, ChartPurple, ChartPink, ChartOrange, ChartBlue)

    val defaultModules = remember {
        listOf(
            LearnModule(
                title = "Understanding Credit Scores",
                subtitle = "What affects your CIBIL score & staying 750+",
                content = "Your credit score (300-900) measures creditworthiness. Key factors include Payment History (35%), Credit Utilization ratio under 30% (30%), Credit Mix (10%), and Credit Enquiries (10%). Always repay EMIs before the due date.",
                questions = listOf(
                    QuizQuestion("What percentage of your credit score depends on payment history?", listOf("35%", "10%", "50%"), 0),
                    QuizQuestion("What is the ideal recommended credit utilization ratio?", listOf("Under 30%", "Over 80%", "100%"), 0),
                    QuizQuestion("What score is generally considered excellent for credit approval?", listOf("750+", "400", "500"), 0)
                )
            ),
            LearnModule(
                title = "Personal Loans 101",
                subtitle = "Flat vs reducing balance interest math",
                content = "Flat interest rate applies interest on the full initial principal throughout the tenure. Reducing balance rate calculates interest only on the outstanding principal balance after every EMI repayment.",
                questions = listOf(
                    QuizQuestion("Which interest calculation yields lower total interest paid?", listOf("Reducing Balance", "Flat Rate", "Both identical"), 0),
                    QuizQuestion("Upfront interest deduction means:", listOf("Interest deducted before disbursal", "Paid at end of loan", "No interest charged"), 0),
                    QuizQuestion("Processing fees are typically:", listOf("One-time upfront fee", "Charged monthly", "Refundable"), 0)
                )
            ),
            LearnModule(
                title = "Debt Avalanche & Snowball",
                subtitle = "Two proven ways to clear debt faster",
                content = "The Debt Avalanche strategy prioritizes paying off high-interest loans first to minimize total interest paid. The Debt Snowball strategy focuses on paying off the smallest loan balance first to build momentum.",
                questions = listOf(
                    QuizQuestion("Debt Avalanche prioritizes paying which loans first?", listOf("Highest interest rate", "Smallest balance", "Longest tenure"), 0),
                    QuizQuestion("Debt Snowball prioritizes paying which loans first?", listOf("Smallest balance", "Highest interest rate", "Emergency loans"), 0),
                    QuizQuestion("Which method saves the most money mathematically?", listOf("Debt Avalanche", "Debt Snowball", "Random repayment"), 0)
                )
            ),
            LearnModule(
                title = "Building Credit History Safely",
                subtitle = "How micro-loans strengthen your profile",
                content = "Timely clearance of short-term lines of credit (like One Day Cash) builds positive bureau tradelines without incurring heavy interest debt.",
                questions = listOf(
                    QuizQuestion("How does timely loan clearance affect your CIBIL score?", listOf("Improves score", "Harms score", "No impact"), 0),
                    QuizQuestion("One Day Cash repayment is due when?", listOf("Midnight of same day", "30 days later", "Never"), 0),
                    QuizQuestion("Buddy Coins rewarded for timely clearance can be used to:", listOf("Subsidize extension penalties", "Cash withdrawal", "No use"), 0)
                )
            ),
            LearnModule(
                title = "APR & RBI Guidelines",
                subtitle = "Key Fact Statements & borrower rights",
                content = "APR represents the true total cost of borrowing annualized, including interest and processing fees. RBI mandates every borrower receives a Key Fact Statement (KFS) prior to loan disbursal.",
                questions = listOf(
                    QuizQuestion("What does APR stand for?", listOf("Annual Percentage Rate", "Automatic Payment Ratio", "Account Principal Return"), 0),
                    QuizQuestion("What document is mandated by RBI before loan disbursal?", listOf("Key Fact Statement (KFS)", "Tax Return", "Collateral Deed"), 0),
                    QuizQuestion("What is the mandatory RBI cooling-off period?", listOf("3 Days", "30 Days", "Zero"), 0)
                )
            )
        )
    }

    val modules = remember(remoteModules) {
        if (remoteModules.isNotEmpty()) {
            remoteModules.map { rm ->
                LearnModule(
                    title = rm.title,
                    subtitle = rm.summary,
                    content = rm.bodyMarkdown,
                    rewardCoins = rm.rewardCoins.toDouble().coerceAtLeast(1.0),
                    coverUrl = rm.coverUrl,
                    questions = rm.questions.map { q ->
                        QuizQuestion(q.question, q.options, q.correctIndex)
                    }
                )
            }
        } else {
            defaultModules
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
            if (selectedModuleIndex != null) {
                CircleIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back to modules",
                    onClick = { selectedModuleIndex = null },
                    containerColor = BrandWhite,
                    iconTint = BrandCarbon,
                    borderColor = if (palette.isDark) null else BorderLight
                )
            } else {
                StatusPill(
                    text = "${completedModules.count { it.value }}/${modules.size} completed",
                    backgroundColor = if (palette.isDark) SurfaceDarkAlt else BrandCarbon,
                    textColor = BrandLime,
                    leadingIcon = Icons.Rounded.MenuBook
                )
            }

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

        if (!learnEnabled) {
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
                    Text("Academy temporarily paused", color = palette.textPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("New lessons are being uploaded — check back shortly.", color = palette.textSecondary, fontFamily = BodyFontFamily, fontSize = 12.sp)
                }
            }
            return@Column
        }

        if (learnBanner != null && learnBanner.title.isNotBlank()) {
            val bBg = when (learnBanner.tone) {
                "lime" -> BrandLime
                "red" -> EmergencyRed
                "carbon" -> BrandCarbon
                "white" -> BrandWhite
                else -> BrandPurple
            }
            val bInk = if (learnBanner.tone == "red" || learnBanner.tone == "carbon") BrandWhite else BrandCarbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bBg)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(learnBanner.title, color = bInk, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (learnBanner.body.isNotBlank()) {
                        Text(learnBanner.body, color = bInk.copy(alpha = 0.8f), fontFamily = BodyFontFamily, fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        AnimatedContent(
            targetState = selectedModuleIndex,
            transitionSpec = {
                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 24 }) togetherWith
                    fadeOut(tween(150))
            },
            label = "LearnView"
        ) { modIndex ->
            if (modIndex == null) {
                Column {
                    EditorialHeadline(
                        mainText = "Level up your",
                        accentItalic = "credit",
                        mainColor = palette.textPrimary,
                        accentColor = palette.purpleTextOnSurface,
                        fontSize = 36.sp,
                        lineHeight = 38.sp
                    )

                    if (learnBanner != null && learnBanner.title.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val bannerBg = when (learnBanner.tone) {
                            "lime" -> BrandLime
                            "red" -> EmergencyRed
                            "carbon" -> BrandCarbon
                            "white" -> BrandWhite
                            else -> BrandPurple
                        }
                        val bannerInk = if (learnBanner.tone == "red" || learnBanner.tone == "carbon") BrandWhite else BrandCarbon
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(bannerBg)
                                .clickable(enabled = learnBanner.ctaLink.isNotBlank()) {
                                    val link = learnBanner.ctaLink.trim()
                                    if (link.startsWith("https://")) {
                                        com.example.creditbuddy.security.SecurityManager.openSafeHttpsUrl(context, link)
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Text(
                                text = learnBanner.title,
                                color = bannerInk,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            if (learnBanner.body.isNotBlank()) {
                                Text(
                                    text = learnBanner.body,
                                    color = bannerInk.copy(alpha = 0.8f),
                                    fontFamily = BodyFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Acid Lime Streak Card + Purple Sticker Tag
                    StaggeredEntrance(index = 0) {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(BrandLime)
                                    .padding(horizontal = 22.dp, vertical = 22.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(BrandCarbon),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = BrandLime,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "DAILY LEARNING STREAK",
                                        color = BrandCarbon.copy(alpha = 0.72f),
                                        fontFamily = BodyFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.7.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$streakDays days strong",
                                        color = BrandCarbon,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 26.sp,
                                        letterSpacing = (-0.7).sp
                                    )
                                }
                            }

                            StickerTag(
                                text = "+5 COINS / QUIZ",
                                backgroundColor = BrandPurple,
                                textColor = BrandCarbon,
                                rotation = -5f,
                                fontSize = 9.sp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-14).dp, y = (-10).dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Academy modules",
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    modules.forEachIndexed { index, module ->
                        val isCompleted = completedModules[index] == true
                        val badgeCol = badgeColors[index % badgeColors.size]
                        StaggeredEntrance(index = index + 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .pressScale { selectedModuleIndex = index }
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                                    .border(
                                        width = 1.dp,
                                        color = if (isCompleted) BrandLime else palette.border,
                                        shape = RoundedCornerShape(24.dp)
                                    )
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (module.coverUrl.startsWith("https://")) {
                                    coil.compose.AsyncImage(
                                        model = module.coverUrl.trim(),
                                        contentDescription = module.title,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isCompleted) BrandLime else badgeCol)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(if (isCompleted) BrandLime else badgeCol),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Rounded.Check else Icons.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = BrandCarbon,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = module.title,
                                        color = palette.textPrimary,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = module.subtitle,
                                        color = palette.textSecondary,
                                        fontFamily = BodyFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(
                                    text = if (isCompleted) "Done" else "+${module.rewardCoins.toInt()}",
                                    backgroundColor = if (isCompleted) BrandLime else (if (palette.isDark) SurfaceDarkAlt else CanvasLight),
                                    textColor = if (isCompleted) BrandCarbon else palette.textPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                val module = modules[modIndex]
                var currentQuestionIdx by remember(modIndex) { mutableIntStateOf(0) }
                var selectedAnswer by remember(modIndex, currentQuestionIdx) { mutableStateOf<Int?>(null) }
                val question = module.questions[currentQuestionIdx]

                Column {
                    Text(
                        text = module.title,
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.7).sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Reading summary card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(BrandPurple)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = module.content,
                            color = BrandCarbon,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Step pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(module.questions.size) { stepIdx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            stepIdx < currentQuestionIdx -> BrandLime
                                            stepIdx == currentQuestionIdx -> BrandPurple
                                            else -> if (palette.isDark) SurfaceDarkAlt else BorderLight
                                        }
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Question ${currentQuestionIdx + 1} of ${module.questions.size}",
                        color = palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = question.questionText,
                        color = palette.textPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 25.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    question.options.forEachIndexed { optIdx, optionText ->
                        val isOptionSelected = selectedAnswer == optIdx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .pressScale { selectedAnswer = optIdx }
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    when {
                                        isOptionSelected -> BrandLime
                                        palette.isDark -> SurfaceDark
                                        else -> BrandWhite
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isOptionSelected) BrandCarbon else palette.border,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isOptionSelected) BrandCarbon
                                        else (if (palette.isDark) SurfaceDarkAlt else CanvasLight)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ('A' + optIdx).toString(),
                                    color = if (isOptionSelected) BrandLime else palette.textPrimary,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = optionText,
                                color = if (isOptionSelected) BrandCarbon else palette.textPrimary,
                                fontFamily = BodyFontFamily,
                                fontWeight = if (isOptionSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .pressScale(enabled = selectedAnswer != null) {
                                if (currentQuestionIdx < module.questions.size - 1) {
                                    currentQuestionIdx++
                                    selectedAnswer = null
                                } else {
                                    completedModules[modIndex] = true
                                    onQuizCompleted(module.rewardCoins)
                                    selectedModuleIndex = null
                                }
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selectedAnswer != null) BrandLime
                                else (if (palette.isDark) SurfaceDarkAlt else BorderLight)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (currentQuestionIdx == module.questions.size - 1) "Complete quiz (+${module.rewardCoins.toInt()} coins)" else "Next question",
                            color = if (selectedAnswer != null) BrandCarbon else palette.textSecondary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

private data class LearnModule(
    val title: String,
    val subtitle: String,
    val content: String,
    val questions: List<QuizQuestion>,
    val rewardCoins: Double = 5.0,
    val coverUrl: String = ""
)

private data class QuizQuestion(
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int
)
