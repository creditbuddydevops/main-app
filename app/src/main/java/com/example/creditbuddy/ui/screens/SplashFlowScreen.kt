package com.example.creditbuddy.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import com.example.creditbuddy.data.PlayReviewAccount
import com.example.creditbuddy.data.WhatsAppOtpRepository
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.creditbuddy.theme.*
import com.example.creditbuddy.ui.components.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun SplashFlowScreen(
    onAuthSuccess: () -> Unit,
    onGoogleSignIn: (String) -> Unit = {},
    onPhoneAuthSuccess: (phone: String, isReviewer: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var otpErrorMessage by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authTab by remember { mutableStateOf("phone") } // "phone" or "google"
    var phoneInput by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var resendCountdown by remember { mutableIntStateOf(0) }

    LaunchedEffect(otpSent, resendCountdown) {
        if (otpSent && resendCountdown > 0) {
            delay(1000)
            resendCountdown--
        }
    }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                onGoogleSignIn(idToken)
            } else {
                isSigningIn = false
                otpErrorMessage = "Google Sign-In failed: No ID token returned"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            isSigningIn = false
            otpErrorMessage = "Google Sign-In error: ${e.localizedMessage}"
        }
    }

    // 0: Swipeable 3-Slide Showcase, 1: Auth & RBI Consent (no splash delay!)
    var stage by remember { mutableIntStateOf(0) }

    // Consent Checkboxes (all preserved!)
    var consentKyc by remember { mutableStateOf(true) }
    var consentBureau by remember { mutableStateOf(true) }
    var consentIncome by remember { mutableStateOf(true) }
    var consentPartner by remember { mutableStateOf(true) }
    val acceptedCount = listOf(consentKyc, consentBureau, consentIncome, consentPartner).count { it }
    val isAllConsentChecked = acceptedCount == 4

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrandCarbon)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle architectural corner registration marks (pure flat ink, zero gradients/particles)
        CornerRegistrationMarks(
            color = BrandWhite.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        )

        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                val forward = targetState > initialState
                (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                        if (forward) it / 10 else -it / 10
                    }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) {
                        if (forward) -it / 14 else it / 14
                    })
            },
            label = "OnboardingStage"
        ) { currentStage ->
            when (currentStage) {
                0 -> ShowcasePagerStage(
                    onSkip = { stage = 1 },
                    onContinueToAuth = { stage = 1 }
                )

                else -> AuthConsentStage(
                    consentKyc = consentKyc,
                    consentBureau = consentBureau,
                    consentIncome = consentIncome,
                    consentPartner = consentPartner,
                    acceptedCount = acceptedCount,
                    isAllConsentChecked = isAllConsentChecked,
                    isSigningIn = isSigningIn,
                    authTab = authTab,
                    phoneInput = phoneInput,
                    otpSent = otpSent,
                    otpInput = otpInput,
                    isSendingOtp = isSendingOtp,
                    isVerifyingOtp = isVerifyingOtp,
                    resendCountdown = resendCountdown,
                    errorMessage = otpErrorMessage,
                    onToggleKyc = { consentKyc = it },
                    onToggleBureau = { consentBureau = it },
                    onToggleIncome = { consentIncome = it },
                    onTogglePartner = { consentPartner = it },
                    onToggleAll = { checked ->
                        consentKyc = checked
                        consentBureau = checked
                        consentIncome = checked
                        consentPartner = checked
                    },
                    onSelectAuthTab = {
                        authTab = it
                        otpErrorMessage = null
                    },
                    onPhoneChange = {
                        phoneInput = it.filter { c -> c.isDigit() }.take(10)
                        otpErrorMessage = null
                    },
                    onOtpChange = {
                        otpInput = it.filter { c -> c.isDigit() }.take(6)
                        otpErrorMessage = null
                    },
                    onSendOtp = {
                        if (isAllConsentChecked && phoneInput.length == 10 && !isSendingOtp) {
                            isSendingOtp = true
                            otpErrorMessage = null
                            scope.launch {
                                val res = WhatsAppOtpRepository.sendWhatsAppOtp(phoneInput)
                                isSendingOtp = false
                                res.onSuccess {
                                    otpSent = true
                                    otpInput = ""
                                    resendCountdown = 30
                                }.onFailure { err ->
                                    otpErrorMessage = err.localizedMessage ?: "Failed to send OTP."
                                }
                            }
                        }
                    },
                    onVerifyOtp = {
                        if (otpInput.length == 6 && !isVerifyingOtp) {
                            isVerifyingOtp = true
                            val ok = WhatsAppOtpRepository.verifyOtp(phoneInput, otpInput)
                            isVerifyingOtp = false
                            if (ok) {
                                val isRev = PlayReviewAccount.isReviewerPhone(phoneInput)
                                onPhoneAuthSuccess(phoneInput, isRev)
                            } else {
                                otpErrorMessage = "Invalid or expired 6-digit OTP."
                            }
                        }
                    },
                    onResetPhone = {
                        otpSent = false
                        otpInput = ""
                        otpErrorMessage = null
                    },
                    onBack = { stage = 0 },
                    onGoogleClick = {
                        if (isAllConsentChecked && !isSigningIn) {
                            isSigningIn = true
                            otpErrorMessage = null
                            val client = com.example.creditbuddy.data.AuthManager.getGoogleSignInClient(context)
                            googleLauncher.launch(client.signInIntent)
                        }
                    }
                )
            }
        }
    }
}

/* ==================== Stage 0: Swipeable 3-Slide Editorial Showcase ==================== */

@Composable
private fun ShowcasePagerStage(
    onSkip: () -> Unit,
    onContinueToAuth: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == 2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp)
    ) {
        // Top Header: Step label + Morphing Dots + Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val isCurrent = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue = if (isCurrent) 28.dp else 7.dp,
                        animationSpec = tween(250, easing = FastOutSlowInEasing),
                        label = "PagerDotWidth"
                    )
                    val col by animateColorAsState(
                        targetValue = if (isCurrent) BrandLime else SurfaceDarkAlt,
                        animationSpec = tween(250),
                        label = "PagerDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(col)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .pressScale(onClick = onSkip)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (isLastPage) "Sign in" else "Skip",
                    color = TextMutedDark,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Swipeable Pages with Subtle Parallax Depth
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .absoluteValue
                .coerceIn(0f, 1f)
            val contentAlpha = 1f - (pageOffset * 0.45f)
            val contentScale = 1f - (pageOffset * 0.06f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = contentAlpha
                        scaleX = contentScale
                        scaleY = contentScale
                    }
            ) {
                when (page) {
                    0 -> SlideHeroCard()
                    1 -> SlideInteractiveGoals()
                    else -> SlideDonutClarity()
                }
            }
        }

        // Bottom Sticky Action Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .pressScale {
                        if (!isLastPage) {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    pagerState.currentPage + 1,
                                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                                )
                            }
                        } else {
                            onContinueToAuth()
                        }
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isLastPage) BrandLime else BrandWhite),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when (pagerState.currentPage) {
                            0 -> "Continue"
                            1 -> "See how we stay clear"
                            else -> "Start your journey"
                        },
                        color = BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = BrandCarbon,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideHeroCard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(6.dp))
            EditorialHeadline(
                mainText = "Credit that\nfits your",
                accentItalic = "life.",
                mainColor = BrandWhite,
                accentColor = BrandPurple,
                fontSize = 44.sp,
                lineHeight = 45.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Start with ₹500 at 0% APR, repay on time, and grow your credit limit to ₹10,000.",
                color = TextMutedDark,
                fontFamily = BodyFontFamily,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Centerpiece Visual Stage: Tilted Lime Credit Card + Layered White & Carbon Proof Cards
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .rotate(-3f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(BrandLime)
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CardChipGraphic(modifier = Modifier.size(width = 40.dp, height = 28.dp))
                            StatusPill(
                                text = "CIBIL 765",
                                backgroundColor = BrandCarbon,
                                textColor = BrandLime
                            )
                        }

                        Column {
                            Text(
                                text = "AVAILABLE NOW",
                                color = BrandCarbon.copy(alpha = 0.68f),
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "₹10,000",
                                color = BrandCarbon,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 44.sp,
                                letterSpacing = (-1.4).sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CREDBUD",
                                color = BrandCarbon,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                letterSpacing = (-0.4).sp
                            )
                            Text(
                                text = "YOUR CREDIT, YOUR RULES",
                                color = BrandCarbon.copy(alpha = 0.68f),
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                StickerTag(
                    text = "0% ONE DAY\nCASH",
                    backgroundColor = BrandPurple,
                    textColor = BrandCarbon,
                    rotation = -10f,
                    fontSize = 10.sp,
                    horizontalPadding = 12.dp,
                    verticalPadding = 7.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 0.dp, y = (-16).dp)
                )

                SmileyStickerGraphic(
                    bgColor = BrandWhite,
                    strokeColor = BrandCarbon,
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = 12.dp)
                        .rotate(9f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Three crisp flat metric chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OnboardingStatChip("₹500", "Starter line", BrandWhite, BrandCarbon, Modifier.weight(1f))
                OnboardingStatChip("0%", "One-day APR", SurfaceDark, BrandWhite, Modifier.weight(1f))
                OnboardingStatChip("3 days", "Cooling off", BrandPurple, BrandCarbon, Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SlideInteractiveGoals() {
    var selectedGoal by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(6.dp))
            EditorialHeadline(
                mainText = "What do you\nwant to do",
                accentItalic = "today?",
                mainColor = BrandWhite,
                accentColor = BrandPurple,
                fontSize = 42.sp,
                lineHeight = 43.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap any card to preview what you can do inside Creditbuddy.",
                color = TextMutedDark,
                fontFamily = BodyFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            SelectableGoalCard(
                title = "One Day Cash",
                subtitle = "0% APR micro-credit due at midnight",
                icon = Icons.Rounded.Add,
                bgColor = BrandLime,
                selected = selectedGoal == 0,
                onClick = { selectedGoal = 0 },
                trailingGraphic = {
                    Box(contentAlignment = Alignment.Center) {
                        CoinStackGraphic(BrandCarbon, BrandCarbon, Modifier.size(50.dp))
                        StickerTag(
                            text = "0% fee",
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

            Spacer(modifier = Modifier.height(12.dp))

            SelectableGoalCard(
                title = "Personal Credit",
                subtitle = "Flexible limits up to ₹10,000",
                icon = Icons.Rounded.AccountBalanceWallet,
                bgColor = BrandWhite,
                selected = selectedGoal == 1,
                onClick = { selectedGoal = 1 },
                trailingGraphic = {
                    CardFanGraphic(modifier = Modifier.size(width = 64.dp, height = 48.dp))
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SelectableGoalCard(
                title = "Earn Buddy Coins",
                subtitle = "Spin, flip & quiz to waive fees",
                icon = Icons.Rounded.AutoAwesome,
                bgColor = BrandPurple,
                selected = selectedGoal == 2,
                onClick = { selectedGoal = 2 },
                trailingGraphic = {
                    CrownBadgeGraphic(BrandLime, BrandCarbon, Modifier.size(50.dp))
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SelectableGoalCard(
                title = "Emergency Line",
                subtitle = "Hospital & college bills covered",
                icon = Icons.Rounded.MedicalServices,
                bgColor = BrandWhite,
                selected = selectedGoal == 3,
                onClick = { selectedGoal = 3 },
                trailingGraphic = {
                    StickerTag(
                        text = "UP TO\n₹10,000\nFAST",
                        backgroundColor = BrandPurple,
                        textColor = BrandCarbon,
                        rotation = -7f,
                        fontSize = 8.sp,
                        horizontalPadding = 8.dp,
                        verticalPadding = 5.dp
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Signature bottom arrow cue
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SWIPE FOR\nMORE",
                color = TextMutedDark,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 12.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            CurvedArrowGraphic(
                color = BrandLime,
                modifier = Modifier.size(width = 68.dp, height = 22.dp)
            )
        }
    }
}

@Composable
private fun SlideDonutClarity() {
    val sampleSegments = remember {
        listOf(
            DonutSegment("Available", 50.0, ChartLime),
            DonutSegment("One Day", 18.0, ChartPurple),
            DonutSegment("Emergency", 16.0, ChartOrange),
            DonutSegment("Rewards", 16.0, ChartPink)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(6.dp))
            EditorialHeadline(
                mainText = "Every rupee,\nright in",
                accentItalic = "sight.",
                mainColor = BrandWhite,
                accentColor = BrandPurple,
                fontSize = 42.sp,
                lineHeight = 43.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Key Fact Statements before you sign, zero hidden charges, and instant CSV exports.",
                color = TextMutedDark,
                fontFamily = BodyFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live animated donut preview (clearly marked as example)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SurfaceDark)
                .border(1.dp, BorderDark, RoundedCornerShape(28.dp))
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StatusPill(
                text = "Example breakdown",
                backgroundColor = SurfaceDarkAlt,
                textColor = TextMutedDark
            )
            Spacer(modifier = Modifier.height(14.dp))
            SegmentedDonutChart(
                segments = sampleSegments,
                centerLabel = "Your Mix",
                centerValue = "100%",
                pillText = "Zero hidden fee",
                pillBg = BrandLime,
                pillTextColor = BrandCarbon,
                trackColor = SurfaceDarkAlt,
                textPrimary = BrandWhite,
                textMuted = TextMutedDark,
                size = 204.dp,
                strokeWidth = 30.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MiniLegend("Limit", ChartLime)
                MiniLegend("One Day", ChartPurple)
                MiniLegend("Safety", ChartOrange)
                MiniLegend("Coins", ChartPink)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Trust strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrustPill("RBI KFS", Icons.Rounded.Description, Modifier.weight(1f))
            TrustPill("3-day exit", Icons.Rounded.VerifiedUser, Modifier.weight(1f))
            TrustPill("CSV export", Icons.Rounded.Download, Modifier.weight(1f))
        }
    }
}

/* ==================== Stage 2: Google Auth & RBI Consent Gate ==================== */

@Composable
private fun AuthConsentStage(
    consentKyc: Boolean,
    consentBureau: Boolean,
    consentIncome: Boolean,
    consentPartner: Boolean,
    acceptedCount: Int,
    isAllConsentChecked: Boolean,
    isSigningIn: Boolean,
    authTab: String,
    phoneInput: String,
    otpSent: Boolean,
    otpInput: String,
    isSendingOtp: Boolean,
    isVerifyingOtp: Boolean,
    resendCountdown: Int,
    errorMessage: String?,
    onToggleKyc: (Boolean) -> Unit,
    onToggleBureau: (Boolean) -> Unit,
    onToggleIncome: (Boolean) -> Unit,
    onTogglePartner: (Boolean) -> Unit,
    onToggleAll: (Boolean) -> Unit,
    onSelectAuthTab: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onResetPhone: () -> Unit,
    onBack: () -> Unit,
    onGoogleClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    containerColor = BrandWhite,
                    iconTint = BrandCarbon
                )
                StickerTag(
                    text = "RBI COMPLIANT",
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon,
                    rotation = 5f,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            EditorialHeadline(
                mainText = "Ready to get",
                accentItalic = "started?",
                mainColor = BrandWhite,
                accentColor = BrandPurple,
                fontSize = 42.sp,
                lineHeight = 44.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Sign in with Google to activate your account, track your CIBIL profile, and claim starter Buddy Coins.",
                color = TextMutedDark,
                fontFamily = BodyFontFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Starter bonus highlight strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrandPurple)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BrandCarbon),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BrandLime,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "600 starter Buddy Coins",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Ready as soon as you sign in",
                            color = BrandCarbon.copy(alpha = 0.78f),
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Regulatory consent",
                    color = BrandWhite,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                StatusPill(
                    text = if (isAllConsentChecked) "4/4 ready" else "$acceptedCount/4 • Accept all",
                    backgroundColor = if (isAllConsentChecked) BrandLime else SurfaceDarkAlt,
                    textColor = if (isAllConsentChecked) BrandCarbon else TextMutedDark,
                    modifier = Modifier.pressScale { onToggleAll(!isAllConsentChecked) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ConsentCardRow(consentKyc, onToggleKyc, "Digital KYC verification")
                ConsentCardRow(consentBureau, onToggleBureau, "CIBIL / credit bureau report check")
                ConsentCardRow(consentIncome, onToggleIncome, "Credit assessment & transaction scoring")
                ConsentCardRow(consentPartner, onTogglePartner, "Sharing details with RBI-registered NBFCs")
            }
        }

        Column(modifier = Modifier.padding(top = 24.dp)) {
            // Method Switcher: Phone OTP vs Google Account
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(999.dp))
                    .padding(4.dp)
            ) {
                listOf("phone" to "Phone OTP", "google" to "Google account").forEach { (id, label) ->
                    val active = authTab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) BrandWhite else Color.Transparent)
                            .clickable { onSelectAuthTab(id) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) BrandCarbon else TextMutedDark,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (authTab == "phone") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!otpSent) {
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = onPhoneChange,
                            placeholder = { Text("10-digit mobile number", color = TextMutedDark) },
                            prefix = {
                                Text("+91 ", color = BrandLime, fontWeight = FontWeight.Bold)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandLime,
                                unfocusedBorderColor = BorderDark,
                                focusedTextColor = BrandWhite,
                                unfocusedTextColor = BrandWhite
                            )
                        )
                        Text(
                            text = "You will be asked to bind your email / Google account inside the app.",
                            color = TextMutedDark,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .pressScale(enabled = isAllConsentChecked && phoneInput.length == 10 && !isSendingOtp, onClick = onSendOtp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isAllConsentChecked && phoneInput.length == 10) BrandLime else SurfaceDarkAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSendingOtp) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BrandCarbon, strokeWidth = 2.5.dp)
                            } else {
                                Text(
                                    text = "Send 6-digit OTP",
                                    color = if (isAllConsentChecked && phoneInput.length == 10) BrandCarbon else TextMutedDark,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Code sent to +91 $phoneInput",
                                color = BrandWhite,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Change",
                                color = BrandPurple,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { onResetPhone() }
                            )
                        }

                        BasicTextField(
                            value = otpInput,
                            onValueChange = onOtpChange,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(6) { idx ->
                                        val ch = otpInput.getOrNull(idx)?.toString() ?: ""
                                        val focused = otpInput.length == idx
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(BrandCarbon)
                                                .border(
                                                    width = if (focused) 2.dp else 1.dp,
                                                    color = if (focused) BrandLime else if (ch.isNotEmpty()) BrandPurple else BorderDark,
                                                    shape = RoundedCornerShape(14.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ch,
                                                color = BrandWhite,
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 20.sp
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
                                text = if (resendCountdown > 0) "Resend in ${resendCountdown}s" else "Didn't get the code?",
                                color = TextMutedDark,
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp
                            )
                            if (resendCountdown == 0) {
                                Text(
                                    text = "Resend OTP",
                                    color = BrandLime,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable { onSendOtp() }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .pressScale(enabled = otpInput.length == 6 && !isVerifyingOtp, onClick = onVerifyOtp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (otpInput.length == 6) BrandLime else SurfaceDarkAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isVerifyingOtp) "Verifying..." else "Verify & sign in",
                                color = if (otpInput.length == 6) BrandCarbon else TextMutedDark,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .pressScale(enabled = isAllConsentChecked && !isSigningIn, onClick = onGoogleClick)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isAllConsentChecked) BrandLime else SurfaceDarkAlt),
                contentAlignment = Alignment.Center
            ) {
                if (isSigningIn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = BrandCarbon,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = "Signing in...",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (isAllConsentChecked) BrandCarbon else SurfaceDark),
                            contentAlignment = Alignment.Center
                        ) {
                            GoogleMarkGraphic(
                                modifier = Modifier.size(16.dp),
                                tintFallback = if (isAllConsentChecked) BrandWhite else TextMutedDark
                            )
                        }
                        Text(
                            text = "Continue with Google",
                            color = if (isAllConsentChecked) BrandCarbon else TextMutedDark,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "After Google sign-in, you will verify & bind your mobile number via OTP.",
                color = TextMutedDark,
                fontFamily = BodyFontFamily,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            }

            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = err,
                    color = SemanticDangerSoft,
                    fontFamily = BodyFontFamily,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = TextMutedDark,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Encrypted storage • Device bound • Zero spam",
                    color = TextMutedDark,
                    fontFamily = BodyFontFamily,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/* ==================== Helper Components & Flat Vector Marks ==================== */

@Composable
private fun SelectableGoalCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    trailingGraphic: @Composable BoxScope.() -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 1f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "GoalCardScale"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        ActionPillCard(
            title = title,
            subtitle = subtitle,
            icon = if (selected) Icons.Rounded.Check else icon,
            backgroundColor = bgColor,
            onClick = onClick,
            borderColor = if (selected) BrandWhite else null,
            trailingGraphic = trailingGraphic
        )
    }
}

@Composable
private fun OnboardingStatChip(
    value: String,
    label: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(
                width = if (bgColor == SurfaceDark) 1.dp else 0.dp,
                color = if (bgColor == SurfaceDark) BorderDark else Color.Transparent,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(
            text = value,
            color = textColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            letterSpacing = (-0.4).sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = textColor.copy(alpha = 0.72f),
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = TextMutedDark,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun TrustPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BrandLime,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = BrandWhite,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ConsentCardRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale { onCheckedChange(!checked) }
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceDark)
            .border(
                width = 1.dp,
                color = if (checked) BrandLime.copy(alpha = 0.6f) else BorderDark,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = checked,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f, animationSpec = tween(150))) togetherWith
                    (fadeOut(tween(100)) + scaleOut(targetScale = 0.7f, animationSpec = tween(100)))
            },
            label = "ConsentCheck"
        ) { isChecked ->
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isChecked) BrandLime else SurfaceDarkAlt)
                    .border(
                        width = if (isChecked) 0.dp else 1.dp,
                        color = TextMutedDark,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isChecked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = BrandCarbon,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (checked) BrandWhite else TextMutedDark,
            fontFamily = BodyFontFamily,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun CornerRegistrationMarks(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val len = 14.dp.toPx()
        val sw = 1.5.dp.toPx()
        val w = size.width
        val h = size.height
        // Top-left
        drawLine(color, Offset(0f, 0f), Offset(len, 0f), sw, StrokeCap.Round)
        drawLine(color, Offset(0f, 0f), Offset(0f, len), sw, StrokeCap.Round)
        // Top-right
        drawLine(color, Offset(w, 0f), Offset(w - len, 0f), sw, StrokeCap.Round)
        drawLine(color, Offset(w, 0f), Offset(w, len), sw, StrokeCap.Round)
        // Bottom-left
        drawLine(color, Offset(0f, h), Offset(len, h), sw, StrokeCap.Round)
        drawLine(color, Offset(0f, h), Offset(0f, h - len), sw, StrokeCap.Round)
        // Bottom-right
        drawLine(color, Offset(w, h), Offset(w - len, h), sw, StrokeCap.Round)
        drawLine(color, Offset(w, h), Offset(w, h - len), sw, StrokeCap.Round)
    }
}

@Composable
private fun GoogleMarkGraphic(
    tintFallback: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sw = size.width * 0.22f
        val inset = sw / 2f
        val arcSize = Size(size.width - sw, size.height - sw)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = tintFallback,
            startAngle = -35f,
            sweepAngle = -285f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = sw, cap = StrokeCap.Butt)
        )
        drawLine(
            color = tintFallback,
            start = Offset(size.width * 0.5f, size.height * 0.5f),
            end = Offset(size.width - inset * 0.4f, size.height * 0.5f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
    }
}
