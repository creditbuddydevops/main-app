package `in`.org.creditbuddy.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.org.creditbuddy.app.theme.*
import `in`.org.creditbuddy.app.ui.components.LaunchPopupDialog
import `in`.org.creditbuddy.app.ui.components.SmoothDecelEasing
import `in`.org.creditbuddy.app.ui.components.ToastHost
import `in`.org.creditbuddy.app.ui.components.UserDetailsFormSheet
import `in`.org.creditbuddy.app.ui.screens.*
import `in`.org.creditbuddy.app.viewmodel.CreditbuddyViewModel
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sin

sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val inactiveIcon: ImageVector = icon,
    val accentColor: Color = BrandLime
) {
    object Home : Screen("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home, BrandLime)
    object Borrow : Screen("borrow", "Borrow", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, BrandPurple)
    object Earn : Screen("earn", "Earn", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, BrandLime)
    object Learn : Screen("learn", "Learn", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, BrandPurple)
    object Transactions : Screen("transactions", "Activity", Icons.Rounded.History, Icons.Outlined.History, BrandLime)
    object Profile : Screen("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person, BrandWhite)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigation(
    viewModel: CreditbuddyViewModel = viewModel(),
    isAppLocked: Boolean = false,
    onRequestUnlock: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onScreenPrivacyChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isAuthedState by viewModel.isAuthenticated.collectAsState()
    var localAuthOverride by remember { mutableStateOf(false) }
    val isReviewerSession by viewModel.isReviewerAccount.collectAsState()
    val isAuthenticated = isAuthedState || localAuthOverride || isReviewerSession || `in`.org.creditbuddy.app.data.AuthManager.getCurrentUser() != null

    var showDetailsFormSheet by remember { mutableStateOf(false) }
    var showTransactionsOverlay by remember { mutableStateOf(false) }
    var borrowInitialProduct by remember { mutableStateOf("") }
    var borrowRequestId by remember { mutableIntStateOf(0) }

    var activeRepayLoanId by remember { mutableStateOf<String?>(null) }
    var activeRepayIsExtend by remember { mutableStateOf(false) }

    val user by viewModel.userState.collectAsState()
    val hasLoadedCloudProfile by viewModel.hasLoadedCloudProfile.collectAsState()
    val authVersion by viewModel.authVersion.collectAsState()
    val currentUid by viewModel.currentUserId.collectAsState()
    val fbUser = remember(currentUid, authVersion) {
        `in`.org.creditbuddy.app.data.AuthManager.getCurrentUser()
    }
    val authPhone = remember(fbUser, authVersion) {
        `in`.org.creditbuddy.app.data.AuthManager.getLinkedPhone(fbUser)
    }
    val authEmail = remember(fbUser, authVersion) {
        `in`.org.creditbuddy.app.data.AuthManager.getLinkedEmail(fbUser)
    }
    val isGoogleLinked = remember(fbUser, authVersion) {
        `in`.org.creditbuddy.app.data.AuthManager.hasGoogleProvider(fbUser)
    }
    val loans by viewModel.loansState.collectAsState()
    val transactions by viewModel.transactionsState.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val remoteAppConfig by viewModel.remoteAppConfig.collectAsState()
    val activeFestival by viewModel.activeFestival.collectAsState()
    val remoteBanners by viewModel.remoteBanners.collectAsState()
    val remoteAds by viewModel.remoteAds.collectAsState()
    val remoteLearnModules by viewModel.remoteLearnModules.collectAsState()
    val remoteEarnConfig by viewModel.remoteEarnConfig.collectAsState()
    val remoteBorrowConfig by viewModel.remoteBorrowConfig.collectAsState()
    val remoteUserAdminState by viewModel.remoteUserAdminState.collectAsState()
    val userComplaints by viewModel.userComplaints.collectAsState()
    val hasJoinedWaitlistRemote by viewModel.hasJoinedWaitlist.collectAsState()
    val hasJoinedWaitlist = hasJoinedWaitlistRemote || viewModel.isWaitlistJoinedLocally(user.id)
    var dismissedPopupIds by remember { mutableStateOf(setOf<String>()) }
    var dismissedBannerIds by remember { mutableStateOf(setOf<String>()) }
    val appPrefs = remember(context) {
        context.getSharedPreferences("creditbuddy_prefs", android.content.Context.MODE_PRIVATE)
    }
    val todayKey = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }
    val appVersionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }

    fun matchesVersion(b: `in`.org.creditbuddy.app.data.RemoteBanner): Boolean {
        val tv = b.targetVersion.trim()
        return tv.isBlank() || tv == appVersionName
    }

    fun isPopupEligible(b: `in`.org.creditbuddy.app.data.RemoteBanner): Boolean {
        if (!b.isPopup() || !matchesVersion(b) || b.id in dismissedPopupIds) return false
        return when (b.popupFrequency.lowercase()) {
            "every_open" -> true
            "once_ever" -> !appPrefs.getBoolean("popup_seen_ever_${b.id}", false)
            else -> appPrefs.getString("popup_seen_day_${b.id}", null) != todayKey
        }
    }

    fun markPopupDismissed(b: `in`.org.creditbuddy.app.data.RemoteBanner) {
        dismissedPopupIds = dismissedPopupIds + b.id
        when (b.popupFrequency.lowercase()) {
            "once_ever" -> appPrefs.edit().putBoolean("popup_seen_ever_${b.id}", true).apply()
            "once_per_day" -> appPrefs.edit().putString("popup_seen_day_${b.id}", todayKey).apply()
            else -> { /* every_open: memory-only per launch session */ }
        }
    }

    val homeBanner = remember(remoteBanners, dismissedBannerIds, appVersionName) {
        remoteBanners.firstOrNull { !it.isPopup() && it.placement == "home_top" && matchesVersion(it) && it.id !in dismissedBannerIds }
    }
    val borrowBanner = remember(remoteBanners, dismissedBannerIds, appVersionName) {
        remoteBanners.firstOrNull { !it.isPopup() && it.placement == "borrow_top" && matchesVersion(it) && it.id !in dismissedBannerIds }
    }
    val earnBanner = remember(remoteBanners, dismissedBannerIds, appVersionName) {
        remoteBanners.firstOrNull { !it.isPopup() && it.placement == "earn_top" && matchesVersion(it) && it.id !in dismissedBannerIds }
    }
    val learnBanner = remember(remoteBanners, dismissedBannerIds, appVersionName) {
        remoteBanners.firstOrNull { !it.isPopup() && it.placement == "learn_top" && matchesVersion(it) && it.id !in dismissedBannerIds }
    }
    val profileBanner = remember(remoteBanners, dismissedBannerIds, appVersionName) {
        remoteBanners.firstOrNull { !it.isPopup() && it.placement == "profile_top" && matchesVersion(it) && it.id !in dismissedBannerIds }
    }
    val launchPopup = remember(remoteBanners, dismissedPopupIds, appVersionName) {
        remoteBanners.firstOrNull { isPopupEligible(it) }
    }

    val formattedTime = viewModel.getFormattedSimulatedDate()
    val hasActiveLoan = remember(loans) { loans.any { it.status == "active" } }

    val navItems = remember {
        listOf(
            Screen.Home,
            Screen.Borrow,
            Screen.Earn,
            Screen.Learn,
            Screen.Profile
        )
    }

    // Keeps all 5 tabs warm in memory for instant 120fps swipes, preserved scroll & zero flicker
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { navItems.size })

    val navigateToTab: (Int) -> Unit = remember(pagerState, scope) {
        { pageIdx ->
            showTransactionsOverlay = false
            scope.launch {
                val target = pageIdx.coerceIn(0, navItems.lastIndex)
                val distance = (target - pagerState.currentPage).absoluteValue
                if (distance <= 1) {
                    pagerState.animateScrollToPage(
                        page = target,
                        animationSpec = tween(durationMillis = 320, easing = SmoothDecelEasing)
                    )
                } else {
                    pagerState.animateScrollToPage(
                        page = target,
                        animationSpec = tween(durationMillis = 380, easing = SmoothDecelEasing)
                    )
                }
            }
        }
    }

    val handleRemoteAction: (String) -> Unit = remember(navigateToTab, context) {
        { rawTarget ->
            val target = rawTarget.trim()
            when (target.lowercase()) {
                "home" -> navigateToTab(0)
                "borrow" -> navigateToTab(1)
                "earn" -> navigateToTab(2)
                "learn" -> navigateToTab(3)
                "profile" -> navigateToTab(4)
                else -> {
                    if (target.startsWith("https://")) {
                        `in`.org.creditbuddy.app.security.SecurityManager.openSafeHttpsUrl(context, target)
                    }
                }
            }
        }
    }

    val activeRoute = if (showTransactionsOverlay) {
        Screen.Transactions.route
    } else {
        navItems[pagerState.currentPage].route
    }

    CreditbuddyTheme(darkTheme = isDarkTheme) {
        val palette = LocalAppPalette.current
        val isDarkSystemChrome = !isAuthenticated || isDarkTheme || showTransactionsOverlay
        val view = androidx.compose.ui.platform.LocalView.current
        if (!view.isInEditMode) {
            LaunchedEffect(isDarkSystemChrome) {
                val window = (view.context as android.app.Activity).window
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkSystemChrome
                controller.isAppearanceLightNavigationBars = !isDarkSystemChrome
            }
        }

        LaunchedEffect(isAuthenticated, activeRoute) {
            if (!isAuthenticated) {
                `in`.org.creditbuddy.app.telemetry.Telemetry.screen("login")
            } else {
                `in`.org.creditbuddy.app.telemetry.Telemetry.screen(activeRoute)
            }
        }

        if (!isAuthenticated) {
            SplashFlowScreen(
                onAuthSuccess = {
                    localAuthOverride = true
                },
                onGoogleSignIn = { idToken ->
                    viewModel.handleGoogleSignIn(idToken) { success ->
                        if (success) {
                            `in`.org.creditbuddy.app.telemetry.Telemetry.track(
                                "signup_completed",
                                mapOf("method" to "google")
                            )
                            localAuthOverride = true
                        } else {
                            `in`.org.creditbuddy.app.telemetry.Telemetry.error(
                                "AUTH",
                                "Google sign-in failed"
                            )
                        }
                    }
                },
                onPhoneAuthSuccess = { phone, isReviewer ->
                    viewModel.handlePhoneAuthSuccess(phone, isReviewer) {
                        if (!isReviewer) {
                            `in`.org.creditbuddy.app.telemetry.Telemetry.track(
                                "phone_verified",
                                mapOf("phone_bound" to true)
                            )
                        }
                        localAuthOverride = true
                    }
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
            ) {
                // 1. Synchronized swipeable 5-tab pager (all pages kept alive, GPU parallax depth!)
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 4,
                    userScrollEnabled = !showTransactionsOverlay,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .absoluteValue
                        .coerceIn(0f, 1f)
                    val bottomPadding = 100.dp

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Subtle fluid depth & alpha while swiping between tabs (GPU render thread only)
                                val scale = 1f - (pageOffset * 0.035f)
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - (pageOffset * 0.28f)
                                transformOrigin = TransformOrigin.Center
                            }
                    ) {
                        when (page) {
                            0 -> HomeScreen(
                                user = user,
                                loans = loans,
                                formattedTime = formattedTime,
                                transactions = transactions,
                                isDarkTheme = isDarkTheme,
                                bottomNavPadding = bottomPadding,
                                remoteAppConfig = remoteAppConfig,
                                remoteBorrowConfig = remoteBorrowConfig,
                                activeFestival = activeFestival,
                                homeBanner = homeBanner,
                                remoteAds = if (remoteAppConfig.enableAds) remoteAds else emptyList(),
                                onDismissBanner = { id -> dismissedBannerIds = dismissedBannerIds + id },
                                onRemoteAction = handleRemoteAction,
                                onToggleTheme = { viewModel.toggleTheme() },
                                onNavigateToActivity = { showTransactionsOverlay = true },
                                onNavigateToProfile = { navigateToTab(4) },
                                onNavigateToEarn = { navigateToTab(2) },
                                onNavigateToLearn = { navigateToTab(3) },
                                onNavigateToBorrow = { prodType ->
                                    borrowInitialProduct = prodType
                                    borrowRequestId++
                                    navigateToTab(1)
                                },
                                onOpenRepaymentModal = { loanId, isExtend ->
                                    activeRepayLoanId = loanId
                                    activeRepayIsExtend = isExtend
                                },
                                onAdvanceTime = { hours, days -> viewModel.advanceTime(hours, days) },
                                onResetDb = { viewModel.resetDatabase() }
                            )

                            1 -> BorrowScreen(
                                user = user,
                                initialProductType = borrowInitialProduct,
                                launchRequestId = borrowRequestId,
                                isDarkTheme = isDarkTheme,
                                bottomNavPadding = bottomPadding,
                                borrowEnabled = remoteAppConfig.enableBorrow,
                                remoteBorrowConfig = remoteBorrowConfig,
                                borrowBanner = borrowBanner,
                                onDismissBanner = { id -> dismissedBannerIds = dismissedBannerIds + id },
                                onRemoteAction = handleRemoteAction,
                                onToggleTheme = { viewModel.toggleTheme() },
                                onNavigateToActivity = { showTransactionsOverlay = true },
                                hasJoinedWaitlist = hasJoinedWaitlist,
                                onJoinWaitlist = { prod, done -> viewModel.joinWaitlist(prod, done) },
                                onDisburseOneDay = { amount ->
                                    viewModel.applyOneDayLoan(amount)
                                    navigateToTab(0)
                                },
                                onDisbursePersonal = { amount, tenureDays, purpose, nbfc ->
                                    viewModel.applyPersonalLoan(amount, tenureDays, purpose, nbfc)
                                    navigateToTab(0)
                                },
                                onDisburseEmergency = { category, amount ->
                                    viewModel.applyEmergencyLoan(category, amount)
                                    navigateToTab(0)
                                }
                            )

                            2 -> EarnScreen(
                                user = user,
                                isDarkTheme = isDarkTheme,
                                bottomNavPadding = bottomPadding,
                                earnEnabled = remoteAppConfig.enableEarn,
                                adsEnabled = remoteAppConfig.enableAds,
                                remoteEarnConfig = remoteEarnConfig,
                                remoteAds = remoteAds,
                                earnBanner = earnBanner,
                                onDismissBanner = { id -> dismissedBannerIds = dismissedBannerIds + id },
                                onRemoteAction = handleRemoteAction,
                                onToggleTheme = { viewModel.toggleTheme() },
                                onNavigateToActivity = { showTransactionsOverlay = true },
                                onEarnCoins = { amount, reason -> viewModel.earnCoins(amount, reason) }
                            )

                            3 -> LearnScreen(
                                user = user,
                                streakDays = user.streakDays,
                                isDarkTheme = isDarkTheme,
                                bottomNavPadding = bottomPadding,
                                learnEnabled = remoteAppConfig.enableLearn,
                                remoteModules = remoteLearnModules,
                                learnBanner = learnBanner,
                                onDismissBanner = { id -> dismissedBannerIds = dismissedBannerIds + id },
                                onRemoteAction = handleRemoteAction,
                                onToggleTheme = { viewModel.toggleTheme() },
                                onNavigateToActivity = { showTransactionsOverlay = true },
                                onQuizCompleted = { coins -> viewModel.earnCoins(coins, "Academy Quiz") }
                            )

                            else -> ProfileScreen(
                                user = user,
                                authPhone = authPhone,
                                authEmail = authEmail,
                                isGoogleLinked = isGoogleLinked,
                                isDarkTheme = isDarkTheme,
                                bottomNavPadding = bottomPadding,
                                complaints = userComplaints,
                                complaintsEnabled = remoteAppConfig.enableComplaints,
                                supportEmail = remoteAppConfig.supportEmail,
                                supportPhone = remoteAppConfig.supportPhone,
                                adminNote = remoteUserAdminState.adminNote,
                                profileBanner = profileBanner,
                                onDismissBanner = { id -> dismissedBannerIds = dismissedBannerIds + id },
                                onRemoteAction = handleRemoteAction,
                                isReviewerAccount = `in`.org.creditbuddy.app.data.PlayReviewAccount.isReviewerUid(user.id),
                                onOpenBindingSheet = { showDetailsFormSheet = true },
                                onSubmitComplaint = { cat, subj, desc, done ->
                                    viewModel.submitComplaint(cat, subj, desc, done)
                                },
                                onLockNow = onLockNow,
                                onScreenPrivacyChanged = onScreenPrivacyChanged,
                                onToggleTheme = { viewModel.toggleTheme() },
                                onNavigateToActivity = { showTransactionsOverlay = true },
                                onUpdateProfile = { name, email, phone, kycJson ->
                                    viewModel.updateUserProfile(name, email, phone, kycJson)
                                },
                                onDeleteAccount = { done ->
                                    viewModel.deleteAccountAndData(context) { ok, err ->
                                        if (ok) {
                                            showDetailsFormSheet = false
                                            localAuthOverride = false
                                        }
                                        done(ok, err)
                                    }
                                },
                                onLogout = {
                                    showDetailsFormSheet = false
                                    viewModel.signOut(context)
                                    localAuthOverride = false
                                }
                            )
                        }
                    }
                }

                // 2. Activity Donut screen slides smoothly over the pager without losing tab scroll state
                AnimatedVisibility(
                    visible = showTransactionsOverlay,
                    enter = slideInVertically(tween(320, easing = SmoothDecelEasing)) { it / 6 } +
                        fadeIn(tween(240, easing = SmoothDecelEasing)),
                    exit = slideOutVertically(tween(260, easing = SmoothDecelEasing)) { it / 5 } +
                        fadeOut(tween(180))
                ) {
                    TransactionScreen(
                        user = user,
                        transactions = transactions,
                        onBack = { showTransactionsOverlay = false }
                    )
                }

                // 3. GPU-accelerated Floating Pill Bottom Bar synced pixel-for-pixel with the pager!
                AnimatedVisibility(
                    visible = !showTransactionsOverlay,
                    enter = slideInVertically(tween(280, easing = SmoothDecelEasing)) { it } +
                        fadeIn(tween(200)),
                    exit = slideOutVertically(tween(220, easing = SmoothDecelEasing)) { it } +
                        fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    FloatingPillNavBar(
                        items = navItems,
                        pagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                            .coerceIn(0f, (navItems.size - 1).toFloat()),
                        settledPage = pagerState.targetPage,
                        isDark = isDarkTheme,
                        hasActiveLoanDot = hasActiveLoan,
                        onSelectIndex = navigateToTab
                    )
                }

                // 4. Global Toast Overlay
                ToastHost(
                    eventFlow = viewModel.uiEvent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                )

                // 5. One-time Unified Account Binding Sheet (driven ONLY by live Firebase Auth + loaded cloud profile!)
                val isReviewer = `in`.org.creditbuddy.app.data.PlayReviewAccount.isReviewerUid(currentUid.ifBlank { user.id })
                val hasAuthPhone = authPhone.filter { it.isDigit() }.length == 10
                val hasAuthGoogleOrEmail = isGoogleLinked || authEmail.contains("@")
                // Latch open once triggered so verifying OTP doesn't close the sheet before user taps Save & continue
                var bindingSheetLatched by remember(currentUid) { mutableStateOf(false) }
                LaunchedEffect(currentUid, isReviewer, showDetailsFormSheet, hasLoadedCloudProfile, hasAuthPhone, hasAuthGoogleOrEmail) {
                    if (!isReviewer && currentUid.isNotBlank()) {
                        if (showDetailsFormSheet || (hasLoadedCloudProfile && (!hasAuthPhone || !hasAuthGoogleOrEmail))) {
                            bindingSheetLatched = true
                        }
                    } else {
                        bindingSheetLatched = false
                    }
                }
                val needsBinding = !isReviewer && currentUid.isNotBlank() && bindingSheetLatched
                if (needsBinding) {
                    UserDetailsFormSheet(
                        initialUser = user,
                        authPhone = authPhone,
                        authEmail = authEmail,
                        isGoogleLinked = isGoogleLinked,
                        onVerifyPhoneOtp = { phone, otp, cb ->
                            viewModel.bindPhoneToCurrentAccount(phone, otp, cb)
                        },
                        onLinkGoogleAccount = { idToken, cb ->
                            viewModel.bindGoogleEmailToCurrentAccount(idToken, cb)
                        },
                        onSaveProfile = { name, phone, email, dob ->
                            viewModel.updateUserProfile(name, email, phone, user.kycJson, dob)
                            showDetailsFormSheet = false
                            bindingSheetLatched = false
                        },
                        onDismiss = {
                            showDetailsFormSheet = false
                            bindingSheetLatched = false
                        }
                    )
                }

                // 6. Active Repayment / Extension Sheet
                activeRepayLoanId?.let { loanId ->
                    val targetLoan = loans.find { it.id == loanId }
                    if (targetLoan != null) {
                        RepaymentModalSheet(
                            loan = targetLoan,
                            user = user,
                            initialIsExtend = activeRepayIsExtend,
                            onDismiss = { activeRepayLoanId = null },
                            onRepayLoan = { id, amount -> viewModel.repayLoan(id, amount) },
                            onExtendLoan = { id, days, useCoins -> viewModel.extendLoan(id, days, useCoins) }
                        )
                    }
                }

                // 7. Remote App-Open Launch Popup Dialog
                if (launchPopup != null && !remoteAppConfig.maintenanceMode) {
                    LaunchPopupDialog(
                        popup = launchPopup,
                        onPrimaryAction = {
                            val link = launchPopup.ctaLink.trim()
                            markPopupDismissed(launchPopup)
                            when (link.lowercase()) {
                                "home" -> navigateToTab(0)
                                "borrow" -> navigateToTab(1)
                                "earn" -> navigateToTab(2)
                                "learn" -> navigateToTab(3)
                                "profile" -> navigateToTab(4)
                                else -> {
                                    if (link.startsWith("https://")) {
                                        `in`.org.creditbuddy.app.security.SecurityManager.openSafeHttpsUrl(context, link)
                                    }
                                }
                            }
                        },
                        onDismiss = {
                            markPopupDismissed(launchPopup)
                        }
                    )
                }

                // 7b. Account Frozen / Banned Admin Gate
                if (remoteUserAdminState.isFrozen || remoteUserAdminState.isBanned) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BrandCarbon)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(SurfaceDark)
                                .border(1.dp, EmergencyRed, RoundedCornerShape(28.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (remoteUserAdminState.isBanned) "Account suspended" else "Account temporarily frozen",
                                color = BrandWhite,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp
                            )
                            Text(
                                text = remoteUserAdminState.adminNote.ifBlank {
                                    "Please contact ${remoteAppConfig.supportEmail.ifBlank { "support@creditbuddy.in" }} for help."
                                },
                                color = TextMutedDark,
                                fontFamily = BodyFontFamily,
                                fontSize = 13.sp
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BrandLime)
                                    .clickable {
                                        viewModel.signOut(context)
                                        localAuthOverride = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Sign out", color = BrandCarbon, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 8. Remote Maintenance Mode / Force Update Gate
                val appVersionCode = remember(context) {
                    runCatching {
                        val pkg = context.packageManager.getPackageInfo(context.packageName, 0)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                            pkg.longVersionCode.toInt()
                        } else {
                            @Suppress("DEPRECATION")
                            pkg.versionCode
                        }
                    }.getOrDefault(1)
                }
                if (remoteAppConfig.maintenanceMode || remoteAppConfig.minAppVersionCode > appVersionCode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BrandCarbon)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(SurfaceDark)
                                .border(1.dp, if (remoteAppConfig.maintenanceMode) BrandLime else EmergencyRed, RoundedCornerShape(28.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (remoteAppConfig.maintenanceMode) remoteAppConfig.maintenanceTitle else "Update required",
                                color = BrandWhite,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp
                            )
                            Text(
                                text = if (remoteAppConfig.maintenanceMode) remoteAppConfig.maintenanceMessage else remoteAppConfig.forceUpdateMessage,
                                color = TextMutedDark,
                                fontFamily = BodyFontFamily,
                                fontSize = 14.sp
                            )
                            if (remoteAppConfig.maintenanceMode && remoteAppConfig.maintenanceEta.isNotBlank()) {
                                Text(
                                    text = remoteAppConfig.maintenanceEta,
                                    color = BrandLime,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            } else if (!remoteAppConfig.maintenanceMode && remoteAppConfig.updateUrl.startsWith("https://")) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(BrandLime)
                                        .clickable {
                                            `in`.org.creditbuddy.app.security.SecurityManager.openSafeHttpsUrl(
                                                context,
                                                remoteAppConfig.updateUrl
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Download update",
                                        color = BrandCarbon,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 9. Biometric / Device PIN App Lock Gate
                if (isAppLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BrandCarbon)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(SurfaceDark)
                                .border(1.dp, BrandLime, RoundedCornerShape(28.dp))
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Creditbuddy locked",
                                color = BrandWhite,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp
                            )
                            Text(
                                text = "Verify with fingerprint, face unlock, or your device PIN to continue.",
                                color = TextMutedDark,
                                fontFamily = BodyFontFamily,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BrandLime)
                                    .clickable { onRequestUnlock() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Unlock app",
                                    color = BrandCarbon,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 120Hz GPU-accelerated floating pill navbar whose Acid Lime capsule tracks
 * the pager position pixel-for-pixel via graphicsLayer (zero relayout per frame),
 * stretching smoothly mid-transition with crisp color interpolation and haptics.
 */
@Composable
private fun FloatingPillNavBar(
    items: List<Screen>,
    pagerPosition: Float,
    settledPage: Int,
    isDark: Boolean,
    hasActiveLoanDot: Boolean,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val barBg = if (isDark) Color(0xFF161616) else BrandWhite
    val barBorder = if (isDark) Color(0xFF2E2E2E) else Color(0xFFDFDFDA)
    // White active pill in dark theme, Carbon dark active pill in light theme
    val capsuleColor = if (isDark) BrandWhite else BrandCarbon
    val inactiveContentColor = if (isDark) Color(0xFF9E9E99) else Color(0xFF666662)
    val activeContentColor = if (isDark) BrandCarbon else BrandWhite

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(barBg)
            .border(1.dp, barBorder, RoundedCornerShape(999.dp))
            .padding(5.dp)
    ) {
        val slotWidth = maxWidth / items.size
        val slotWidthPx = with(density) { slotWidth.toPx() }

        // Mid-swipe elastic stretch peaking at fractional position 0.5 (pure GPU scaleX + translationX!)
        val fraction = (pagerPosition - pagerPosition.toInt().toFloat()).coerceIn(0f, 1f)
        val stretchFactor = 1f + (sin(fraction * Math.PI).toFloat() * 0.14f)

        Box(
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = pagerPosition * slotWidthPx
                    scaleX = stretchFactor
                    transformOrigin = TransformOrigin.Center
                }
                .clip(RoundedCornerShape(999.dp))
                .background(capsuleColor)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, screen ->
                val proximity = (1f - (pagerPosition - idx).absoluteValue).coerceIn(0f, 1f)
                val isTarget = idx == settledPage
                val itemColor = androidx.compose.ui.graphics.lerp(inactiveContentColor, activeContentColor, proximity)
                val iconScale by animateFloatAsState(
                    targetValue = 0.96f + (proximity * 0.10f),
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "NavIconScale"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isTarget) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(idx)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (proximity > 0.5f) screen.icon else screen.inactiveIcon,
                                contentDescription = screen.title,
                                tint = itemColor,
                                modifier = Modifier
                                    .size(26.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            if (screen == Screen.Home && hasActiveLoanDot && proximity < 0.5f) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .graphicsLayer {
                                            translationX = with(density) { 2.dp.toPx() }
                                            translationY = with(density) { (-1).dp.toPx() }
                                        }
                                        .clip(CircleShape)
                                        .background(EmergencyRed)
                                )
                            }
                        }
                        Text(
                            text = screen.title,
                            color = itemColor,
                            fontFamily = BodyFontFamily,
                            fontWeight = if (proximity > 0.5f) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            letterSpacing = 0.1.sp,
                            maxLines = 1,
                            style = androidx.compose.ui.text.TextStyle(
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }
            }
        }
    }
}
