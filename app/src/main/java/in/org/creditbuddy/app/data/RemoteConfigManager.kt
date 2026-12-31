package `in`.org.creditbuddy.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RemoteAppConfig(
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Scheduled Maintenance",
    val maintenanceMessage: String = "We are upgrading Creditbuddy systems. Please check back shortly.",
    val maintenanceEta: String = "",
    val minAppVersionCode: Int = 1,
    val latestAppVersionName: String = "1.6",
    val forceUpdateMessage: String = "A newer version of Creditbuddy is required to continue.",
    val updateUrl: String = "",
    val activeFestivalId: String = "",
    val walletMotto: String = "YOUR CREDIT. YOUR RULES.",
    val walletValidThru: String = "12/29",
    val homeTickerText: String = "",
    val homeSponsorTitle: String = "",
    val homeSponsorSubtitle: String = "",
    val homeSponsorCta: String = "View offer",
    val homeSponsorUrl: String = "",
    val homeSponsorImageUrl: String = "",
    val homeSponsorEnabled: Boolean = false,
    val supportEmail: String = "support@creditbuddy.in",
    val supportPhone: String = "",
    val enableComplaints: Boolean = true,
    val enableAds: Boolean = true,
    val enableLearn: Boolean = true,
    val enableEarn: Boolean = true,
    val enableBorrow: Boolean = true
)

data class RemoteFestival(
    val id: String = "",
    val name: String = "",
    val enabled: Boolean = false,
    val priority: Int = 0,
    val startAt: String = "",
    val endAt: String = "",
    val accentHex: String = "#D8FF54",
    val secondaryHex: String = "#C575F8",
    val bannerBgHex: String = "#181818",
    val bannerTextHex: String = "#FFFFFF",
    val greetingTitle: String = "",
    val greetingSubtitle: String = "",
    val badgeLabel: String = "EVENT",
    val ctaText: String = "",
    val ctaRoute: String = "",
    val walletTag: String = "",
    val heroImageUrl: String = "",
    val walletArtUrl: String = ""
)

data class RemoteBanner(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val displayType: String = "banner",
    val placement: String = "home_top",
    val popupFrequency: String = "once_per_day",
    val tone: String = "lavender",
    val badgeText: String = "",
    val imageUrl: String = "",
    val ctaText: String = "",
    val secondaryCtaText: String = "Close",
    val ctaLink: String = "",
    val targetVersion: String = "",
    val dismissible: Boolean = true,
    val enabled: Boolean = true,
    val priority: Int = 0,
    val startAt: String = "",
    val endAt: String = ""
) {
    fun isPopup(): Boolean = displayType.equals("popup", ignoreCase = true) || placement == "popup_launch"
}

data class RemoteAdSlot(
    val id: String = "",
    val title: String = "",
    val sponsor: String = "",
    val description: String = "",
    val placement: String = "watch_earn",
    val ctaText: String = "Watch & earn",
    val targetUrl: String = "",
    val mediaUrl: String = "",
    val rewardCoins: Int = 10,
    val durationSec: Int = 15,
    val dailyCapPerUser: Int = 5,
    val priority: Int = 0,
    val enabled: Boolean = true
)

data class RemoteQuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = ""
)

data class RemoteLearnModule(
    val id: String = "",
    val title: String = "",
    val category: String = "Credit",
    val summary: String = "",
    val bodyMarkdown: String = "",
    val durationMin: Int = 3,
    val rewardCoins: Int = 25,
    val difficulty: String = "Beginner",
    val coverUrl: String = "",
    val order: Int = 1,
    val published: Boolean = true,
    val questions: List<RemoteQuizQuestion> = emptyList()
)

data class RemoteWheelSlice(
    val label: String = "",
    val coins: Int = 0,
    val weight: Int = 10,
    val colorHex: String = "#D8FF54"
)

data class RemoteReferralTier(
    val label: String = "",
    val minReferrals: Int = 1,
    val bonusCoins: Int = 100,
    val perk: String = ""
)

data class RemoteEarnConfig(
    val coinFlipEnabled: Boolean = true,
    val coinFlipRewardWin: Int = 20,
    val coinFlipRewardLose: Int = 5,
    val coinFlipDailyCap: Int = 3,
    val spinWheelEnabled: Boolean = true,
    val spinWheelDailyCap: Int = 1,
    val spinSlices: List<RemoteWheelSlice> = emptyList(),
    val watchAdsEnabled: Boolean = true,
    val watchAdsDailyCap: Int = 5,
    val watchAdsDefaultCoins: Int = 10,
    val campusAmbassadorEnabled: Boolean = true,
    val campusAmbassadorTitle: String = "Campus Ambassador",
    val campusAmbassadorPrompt: String = "Share Creditbuddy with classmates to earn bonus coins.",
    val campusAmbassadorRewardCoins: Int = 50,
    val referralCodePrefix: String = "CB",
    val referralRewardInviter: Int = 100,
    val referralRewardInvitee: Int = 50,
    val referralTiers: List<RemoteReferralTier> = emptyList(),
    val dailyStreakBonusCoins: Int = 15
)

data class RemoteLoanProduct(
    val enabled: Boolean = true,
    val comingSoon: Boolean = true,
    val comingSoonTitle: String = "",
    val comingSoonNote: String = "",
    val displayName: String = "",
    val tagline: String = "",
    val minAmount: Int = 500,
    val maxAmount: Int = 5000,
    val aprPercent: Double = 24.0,
    val processingFeePercent: Double = 2.0,
    val tenuresDays: List<Int> = listOf(1, 7, 15),
    val nbfcPartner: String = "Partner NBFC (RBI-registered)",
    val coolingOffDays: Int = 3,
    val kfsTerms: String = ""
)

data class RemoteBorrowConfig(
    val globalWaitlistEnabled: Boolean = true,
    val disbursalNotice: String = "We are onboarding RBI-regulated NBFC partners for instant, zero-collateral credit straight to your bank.",
    val oneDay: RemoteLoanProduct = RemoteLoanProduct(displayName = "One Day Cash"),
    val personal: RemoteLoanProduct = RemoteLoanProduct(displayName = "Personal Cash Loan"),
    val emergency: RemoteLoanProduct = RemoteLoanProduct(displayName = "Emergency Line")
)

data class RemoteUserAdminState(
    val isFrozen: Boolean = false,
    val isBanned: Boolean = false,
    val adminNote: String = ""
)

data class UserComplaint(
    val id: String = "",
    val userId: String = "",
    val category: String = "General",
    val subject: String = "",
    val description: String = "",
    val status: String = "open",
    val adminReply: String = "",
    val createdAt: String = ""
)

class RemoteConfigManager(context: android.content.Context? = null) {
    private val db: FirebaseFirestore? = try {
        FirebaseFirestore.getInstance()
    } catch (_: Exception) {
        null
    }
    private val cachePrefs = context?.applicationContext?.getSharedPreferences("remote_config_cache", android.content.Context.MODE_PRIVATE)
    private val cacheTtlMs = 15L * 60L * 1000L // 15-min TTL saves server reads on repeated app opens

    private val registrations = mutableListOf<ListenerRegistration>()
    private var complaintsReg: ListenerRegistration? = null
    private var userAdminReg: ListenerRegistration? = null
    private var waitlistReg: ListenerRegistration? = null
    private var started = false
    private var cachedFestivals: List<RemoteFestival> = emptyList()

    private val _appConfig = MutableStateFlow(RemoteAppConfig())
    val appConfig: StateFlow<RemoteAppConfig> = _appConfig.asStateFlow()

    private val _activeFestival = MutableStateFlow<RemoteFestival?>(null)
    val activeFestival: StateFlow<RemoteFestival?> = _activeFestival.asStateFlow()

    private val _banners = MutableStateFlow<List<RemoteBanner>>(emptyList())
    val banners: StateFlow<List<RemoteBanner>> = _banners.asStateFlow()

    private val _ads = MutableStateFlow<List<RemoteAdSlot>>(emptyList())
    val ads: StateFlow<List<RemoteAdSlot>> = _ads.asStateFlow()

    private val _learnModules = MutableStateFlow<List<RemoteLearnModule>>(emptyList())
    val learnModules: StateFlow<List<RemoteLearnModule>> = _learnModules.asStateFlow()

    private val _earnConfig = MutableStateFlow(RemoteEarnConfig())
    val earnConfig: StateFlow<RemoteEarnConfig> = _earnConfig.asStateFlow()

    private val _borrowConfig = MutableStateFlow(RemoteBorrowConfig())
    val borrowConfig: StateFlow<RemoteBorrowConfig> = _borrowConfig.asStateFlow()

    private val _featureFlags = MutableStateFlow<Map<String, Any?>>(emptyMap())
    val featureFlags: StateFlow<Map<String, Any?>> = _featureFlags.asStateFlow()

    private val _userAdminState = MutableStateFlow(RemoteUserAdminState())
    val userAdminState: StateFlow<RemoteUserAdminState> = _userAdminState.asStateFlow()

    private val _complaints = MutableStateFlow<List<UserComplaint>>(emptyList())
    val complaints: StateFlow<List<UserComplaint>> = _complaints.asStateFlow()

    private val _hasJoinedWaitlist = MutableStateFlow(false)
    val hasJoinedWaitlist: StateFlow<Boolean> = _hasJoinedWaitlist.asStateFlow()

    private fun resolveActiveFestival(list: List<RemoteFestival>, preferredId: String) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val eligible = list.filter { f ->
            f.enabled &&
                (f.startAt.isBlank() || today >= f.startAt) &&
                (f.endAt.isBlank() || today <= f.endAt)
        }
        _activeFestival.value = if (preferredId.isNotBlank()) {
            eligible.firstOrNull { it.id == preferredId } ?: eligible.maxByOrNull { it.priority }
        } else {
            eligible.maxByOrNull { it.priority }
        }
    }

    private fun isCacheFresh(): Boolean {
        val last = cachePrefs?.getLong("catalog_fetched_at", 0L) ?: 0L
        return last > 0L && (System.currentTimeMillis() - last) < cacheTtlMs
    }

    private fun markCacheFresh() {
        cachePrefs?.edit()?.putLong("catalog_fetched_at", System.currentTimeMillis())?.apply()
    }

    private fun fetchCatalogCollections(firestore: FirebaseFirestore, forceServer: Boolean = false) {
        val preferredSource = if (!forceServer && isCacheFresh()) {
            com.google.firebase.firestore.Source.CACHE
        } else {
            com.google.firebase.firestore.Source.DEFAULT
        }
        val shouldStampServer = preferredSource != com.google.firebase.firestore.Source.CACHE

        fun applyFestivals(snap: com.google.firebase.firestore.QuerySnapshot) {
            cachedFestivals = snap.documents.map { d ->
                RemoteFestival(
                    id = d.id,
                    name = d.getString("name") ?: "",
                    enabled = d.getBoolean("enabled") ?: false,
                    priority = (d.getLong("priority") ?: 0L).toInt(),
                    startAt = (d.getString("startAt") ?: "").take(10),
                    endAt = (d.getString("endAt") ?: "").take(10),
                    accentHex = d.getString("accentHex") ?: "#D8FF54",
                    secondaryHex = d.getString("secondaryHex") ?: "#C575F8",
                    bannerBgHex = d.getString("bannerBgHex") ?: "#181818",
                    bannerTextHex = d.getString("bannerTextHex") ?: "#FFFFFF",
                    greetingTitle = d.getString("greetingTitle") ?: "",
                    greetingSubtitle = d.getString("greetingSubtitle") ?: "",
                    badgeLabel = d.getString("badgeLabel") ?: "EVENT",
                    ctaText = d.getString("ctaText") ?: "",
                    ctaRoute = d.getString("ctaRoute") ?: "",
                    walletTag = d.getString("walletTag") ?: "",
                    heroImageUrl = d.getString("heroImageUrl") ?: "",
                    walletArtUrl = d.getString("walletArtUrl") ?: ""
                )
            }
            resolveActiveFestival(cachedFestivals, _appConfig.value.activeFestivalId)
        }

        fun applyBanners(snap: com.google.firebase.firestore.QuerySnapshot) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            _banners.value = snap.documents.mapNotNull { d ->
                if (d.getBoolean("enabled") != true) return@mapNotNull null
                val startAt = (d.getString("startAt") ?: "").take(10)
                val endAt = (d.getString("endAt") ?: "").take(10)
                if (startAt.isNotBlank() && today < startAt) return@mapNotNull null
                if (endAt.isNotBlank() && today > endAt) return@mapNotNull null
                val rawPlacement = d.getString("placement") ?: "home_top"
                val rawType = d.getString("displayType")
                    ?: if (rawPlacement == "popup_launch") "popup" else "banner"
                RemoteBanner(
                    id = d.id,
                    title = d.getString("title") ?: "",
                    body = d.getString("body") ?: "",
                    displayType = rawType,
                    placement = rawPlacement,
                    popupFrequency = d.getString("popupFrequency") ?: "once_per_day",
                    tone = d.getString("tone") ?: "lavender",
                    badgeText = d.getString("badgeText") ?: "",
                    imageUrl = d.getString("imageUrl") ?: "",
                    ctaText = d.getString("ctaText") ?: "",
                    secondaryCtaText = d.getString("secondaryCtaText") ?: "Close",
                    ctaLink = d.getString("ctaLink") ?: "",
                    targetVersion = d.getString("targetVersion") ?: "",
                    dismissible = d.getBoolean("dismissible") ?: true,
                    enabled = true,
                    priority = (d.getLong("priority") ?: 0L).toInt(),
                    startAt = startAt,
                    endAt = endAt
                )
            }.sortedByDescending { it.priority }
        }

        fun applyAds(snap: com.google.firebase.firestore.QuerySnapshot) {
            _ads.value = snap.documents.mapNotNull { d ->
                if (d.getBoolean("enabled") != true) return@mapNotNull null
                RemoteAdSlot(
                    id = d.id,
                    title = d.getString("title") ?: "",
                    sponsor = d.getString("sponsor") ?: "",
                    description = d.getString("description") ?: "",
                    placement = d.getString("placement") ?: "watch_earn",
                    ctaText = d.getString("ctaText") ?: "Watch & earn",
                    targetUrl = d.getString("targetUrl") ?: "",
                    mediaUrl = d.getString("mediaUrl") ?: "",
                    rewardCoins = (d.getLong("rewardCoins") ?: 10L).toInt(),
                    durationSec = (d.getLong("durationSec") ?: 15L).toInt(),
                    dailyCapPerUser = (d.getLong("dailyCapPerUser") ?: 5L).toInt(),
                    priority = (d.getLong("priority") ?: 0L).toInt(),
                    enabled = true
                )
            }.sortedByDescending { it.priority }
        }

        fun applyLearn(snap: com.google.firebase.firestore.QuerySnapshot) {
            _learnModules.value = snap.documents.mapNotNull { d ->
                if (d.getBoolean("published") != true) return@mapNotNull null
                val rawQs = d.get("questions") as? List<*> ?: emptyList<Any>()
                val questions = rawQs.mapNotNull { qAny ->
                    val qMap = qAny as? Map<*, *> ?: return@mapNotNull null
                    val opts = (qMap["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                    if (opts.size < 2) return@mapNotNull null
                    RemoteQuizQuestion(
                        question = qMap["question"]?.toString() ?: "",
                        options = opts,
                        correctIndex = ((qMap["correctIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, opts.lastIndex),
                        explanation = qMap["explanation"]?.toString() ?: ""
                    )
                }
                RemoteLearnModule(
                    id = d.id,
                    title = d.getString("title") ?: "",
                    category = d.getString("category") ?: "Credit",
                    summary = d.getString("summary") ?: "",
                    bodyMarkdown = d.getString("bodyMarkdown") ?: "",
                    durationMin = (d.getLong("durationMin") ?: 3L).toInt(),
                    rewardCoins = (d.getLong("rewardCoins") ?: 25L).toInt(),
                    difficulty = d.getString("difficulty") ?: "Beginner",
                    coverUrl = d.getString("coverUrl") ?: "",
                    order = (d.getLong("order") ?: 1L).toInt(),
                    published = true,
                    questions = questions
                )
            }.sortedBy { it.order }
        }

        fun applyEarn(snap: com.google.firebase.firestore.DocumentSnapshot) {
            if (!snap.exists()) return
            val rawSlices = snap.get("spinSlices") as? List<*> ?: emptyList<Any>()
            val slices = rawSlices.mapNotNull { sAny ->
                val m = sAny as? Map<*, *> ?: return@mapNotNull null
                RemoteWheelSlice(
                    label = m["label"]?.toString() ?: "",
                    coins = (m["coins"] as? Number)?.toInt() ?: 0,
                    weight = (m["weight"] as? Number)?.toInt() ?: 10,
                    colorHex = m["colorHex"]?.toString() ?: "#D8FF54"
                )
            }
            val rawTiers = snap.get("referralTiers") as? List<*> ?: emptyList<Any>()
            val tiers = rawTiers.mapNotNull { tAny ->
                val m = tAny as? Map<*, *> ?: return@mapNotNull null
                RemoteReferralTier(
                    label = m["label"]?.toString() ?: "",
                    minReferrals = (m["minReferrals"] as? Number)?.toInt() ?: 1,
                    bonusCoins = (m["bonusCoins"] as? Number)?.toInt() ?: 0,
                    perk = m["perk"]?.toString() ?: ""
                )
            }
            _earnConfig.value = RemoteEarnConfig(
                coinFlipEnabled = snap.getBoolean("coinFlipEnabled") ?: true,
                coinFlipRewardWin = (snap.getLong("coinFlipRewardWin") ?: 20L).toInt(),
                coinFlipRewardLose = (snap.getLong("coinFlipRewardLose") ?: 5L).toInt(),
                coinFlipDailyCap = (snap.getLong("coinFlipDailyCap") ?: 3L).toInt(),
                spinWheelEnabled = snap.getBoolean("spinWheelEnabled") ?: true,
                spinWheelDailyCap = (snap.getLong("spinWheelDailyCap") ?: 1L).toInt(),
                spinSlices = slices,
                watchAdsEnabled = snap.getBoolean("watchAdsEnabled") ?: true,
                watchAdsDailyCap = (snap.getLong("watchAdsDailyCap") ?: 5L).toInt(),
                watchAdsDefaultCoins = (snap.getLong("watchAdsDefaultCoins") ?: 10L).toInt(),
                campusAmbassadorEnabled = snap.getBoolean("campusAmbassadorEnabled") ?: true,
                campusAmbassadorTitle = snap.getString("campusAmbassadorTitle") ?: "Campus Ambassador",
                campusAmbassadorPrompt = snap.getString("campusAmbassadorPrompt") ?: "Share Creditbuddy with classmates to earn bonus coins.",
                campusAmbassadorRewardCoins = (snap.getLong("campusAmbassadorRewardCoins") ?: 50L).toInt(),
                referralCodePrefix = snap.getString("referralCodePrefix") ?: "CB",
                referralRewardInviter = (snap.getLong("referralRewardInviter") ?: 100L).toInt(),
                referralRewardInvitee = (snap.getLong("referralRewardInvitee") ?: 50L).toInt(),
                referralTiers = tiers,
                dailyStreakBonusCoins = (snap.getLong("dailyStreakBonusCoins") ?: 15L).toInt()
            )
        }

        fun applyBorrow(snap: com.google.firebase.firestore.DocumentSnapshot) {
            if (!snap.exists()) return
            val products = snap.get("products") as? Map<*, *>
            fun parseProduct(key: String, defaultName: String): RemoteLoanProduct {
                val m = products?.get(key) as? Map<*, *> ?: return RemoteLoanProduct(displayName = defaultName)
                val tenures = (m["tenuresDays"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: listOf(30)
                return RemoteLoanProduct(
                    enabled = m["enabled"] as? Boolean ?: true,
                    comingSoon = m["comingSoon"] as? Boolean ?: true,
                    comingSoonTitle = m["comingSoonTitle"]?.toString() ?: "",
                    comingSoonNote = m["comingSoonNote"]?.toString() ?: "",
                    displayName = m["displayName"]?.toString()?.ifBlank { defaultName } ?: defaultName,
                    tagline = m["tagline"]?.toString() ?: "",
                    minAmount = (m["minAmount"] as? Number)?.toInt() ?: 500,
                    maxAmount = (m["maxAmount"] as? Number)?.toInt() ?: 5000,
                    aprPercent = (m["aprPercent"] as? Number)?.toDouble() ?: 24.0,
                    processingFeePercent = (m["processingFeePercent"] as? Number)?.toDouble() ?: 2.0,
                    tenuresDays = if (tenures.isNotEmpty()) tenures else listOf(30),
                    nbfcPartner = m["nbfcPartner"]?.toString() ?: "Partner NBFC",
                    coolingOffDays = (m["coolingOffDays"] as? Number)?.toInt() ?: 3,
                    kfsTerms = m["kfsTerms"]?.toString() ?: ""
                )
            }
            _borrowConfig.value = RemoteBorrowConfig(
                globalWaitlistEnabled = snap.getBoolean("globalWaitlistEnabled") ?: true,
                disbursalNotice = snap.getString("disbursalNotice") ?: _borrowConfig.value.disbursalNotice,
                oneDay = parseProduct("one_day", "One Day Cash"),
                personal = parseProduct("personal", "Personal Cash Loan"),
                emergency = parseProduct("emergency", "Emergency Line")
            )
        }

        fun applyFlags(snap: com.google.firebase.firestore.QuerySnapshot) {
            val map = mutableMapOf<String, Any?>()
            for (d in snap.documents) {
                map[d.id] = d.get("value")
            }
            _featureFlags.value = map
        }

        fun getColWithFallback(path: String, onSuccess: (com.google.firebase.firestore.QuerySnapshot) -> Unit) {
            firestore.collection(path).get(preferredSource)
                .addOnSuccessListener { snap ->
                    onSuccess(snap)
                    if (shouldStampServer) markCacheFresh()
                }
                .addOnFailureListener {
                    if (preferredSource == com.google.firebase.firestore.Source.CACHE) {
                        firestore.collection(path).get(com.google.firebase.firestore.Source.SERVER)
                            .addOnSuccessListener { srv ->
                                onSuccess(srv)
                                markCacheFresh()
                            }
                    }
                }
        }

        fun getDocWithFallback(col: String, doc: String, onSuccess: (com.google.firebase.firestore.DocumentSnapshot) -> Unit) {
            firestore.collection(col).document(doc).get(preferredSource)
                .addOnSuccessListener { snap ->
                    onSuccess(snap)
                    if (shouldStampServer) markCacheFresh()
                }
                .addOnFailureListener {
                    if (preferredSource == com.google.firebase.firestore.Source.CACHE) {
                        firestore.collection(col).document(doc).get(com.google.firebase.firestore.Source.SERVER)
                            .addOnSuccessListener { srv ->
                                onSuccess(srv)
                                markCacheFresh()
                            }
                    }
                }
        }

        getColWithFallback("festivals", ::applyFestivals)
        getColWithFallback("banners", ::applyBanners)
        getColWithFallback("ads", ::applyAds)
        getColWithFallback("learn_modules", ::applyLearn)
        getDocWithFallback("earn_config", "global", ::applyEarn)
        getDocWithFallback("borrow_config", "global", ::applyBorrow)
        getColWithFallback("feature_flags", ::applyFlags)
    }

    fun startListening() {
        val firestore = db ?: return
        if (started) return
        started = true

        // Keep ONLY the single app_config/global doc live so maintenance/force-update triggers instantly
        registrations += firestore.collection("app_config").document("global")
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val cfg = RemoteAppConfig(
                        maintenanceMode = snap.getBoolean("maintenanceMode") ?: false,
                        maintenanceTitle = snap.getString("maintenanceTitle") ?: "Scheduled Maintenance",
                        maintenanceMessage = snap.getString("maintenanceMessage") ?: "We are upgrading Creditbuddy systems.",
                        maintenanceEta = snap.getString("maintenanceEta") ?: "",
                        minAppVersionCode = (snap.getLong("minAppVersionCode") ?: 1L).toInt(),
                        latestAppVersionName = snap.getString("latestAppVersionName") ?: "1.6",
                        forceUpdateMessage = snap.getString("forceUpdateMessage") ?: "Please update Creditbuddy to continue.",
                        updateUrl = snap.getString("updateUrl") ?: "",
                        activeFestivalId = snap.getString("activeFestivalId") ?: "",
                        walletMotto = snap.getString("walletMotto") ?: "YOUR CREDIT. YOUR RULES.",
                        walletValidThru = snap.getString("walletValidThru") ?: "12/29",
                        homeTickerText = snap.getString("homeTickerText") ?: "",
                        homeSponsorTitle = snap.getString("homeSponsorTitle") ?: "",
                        homeSponsorSubtitle = snap.getString("homeSponsorSubtitle") ?: "",
                        homeSponsorCta = snap.getString("homeSponsorCta") ?: "View offer",
                        homeSponsorUrl = snap.getString("homeSponsorUrl") ?: "",
                        homeSponsorImageUrl = snap.getString("homeSponsorImageUrl") ?: "",
                        homeSponsorEnabled = snap.getBoolean("homeSponsorEnabled") ?: false,
                        supportEmail = snap.getString("supportEmail") ?: "support@creditbuddy.in",
                        supportPhone = snap.getString("supportPhone") ?: "",
                        enableComplaints = snap.getBoolean("enableComplaints") ?: true,
                        enableAds = snap.getBoolean("enableAds") ?: true,
                        enableLearn = snap.getBoolean("enableLearn") ?: true,
                        enableEarn = snap.getBoolean("enableEarn") ?: true,
                        enableBorrow = snap.getBoolean("enableBorrow") ?: true
                    )
                    _appConfig.value = cfg
                    resolveActiveFestival(cachedFestivals, cfg.activeFestivalId)
                }
            }

        // Load catalog collections from 15-min local disk cache (0 server reads when fresh)
        fetchCatalogCollections(firestore, forceServer = false)
    }

    fun updateUserAdminState(state: RemoteUserAdminState) {
        _userAdminState.value = state
    }

    fun clearUserAdminState() {
        userAdminReg?.remove()
        userAdminReg = null
        _userAdminState.value = RemoteUserAdminState()
    }

    fun listenToUserAdminState(userId: String) {
        userAdminReg?.remove()
        val firestore = db ?: return
        if (userId.isBlank() || PlayReviewAccount.isReviewerUid(userId)) {
            _userAdminState.value = RemoteUserAdminState()
            return
        }
        userAdminReg = firestore.collection("users").document(userId)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    _userAdminState.value = RemoteUserAdminState(
                        isFrozen = snap.getBoolean("isFrozen") ?: false,
                        isBanned = snap.getBoolean("isBanned") ?: false,
                        adminNote = snap.getString("adminNote") ?: ""
                    )
                }
            }
    }

    fun listenToUserComplaints(userId: String) {
        complaintsReg?.remove()
        val firestore = db ?: return
        if (userId.isBlank() || PlayReviewAccount.isReviewerUid(userId)) {
            _complaints.value = emptyList()
            return
        }
        complaintsReg = firestore.collection("complaints")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.map { d ->
                    UserComplaint(
                        id = d.id,
                        userId = d.getString("userId") ?: userId,
                        category = d.getString("category") ?: "General",
                        subject = d.getString("subject") ?: "",
                        description = d.getString("description") ?: "",
                        status = d.getString("status") ?: "open",
                        adminReply = d.getString("adminReply") ?: "",
                        createdAt = d.getString("createdAt") ?: ""
                    )
                }.sortedByDescending { it.createdAt }
                _complaints.value = list
            }
    }

    fun submitComplaint(
        userId: String,
        userEmail: String,
        userName: String,
        category: String,
        subject: String,
        description: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (PlayReviewAccount.isReviewerUid(userId)) {
            onResult(false, PlayReviewAccount.READ_ONLY_MESSAGE)
            return
        }
        val firestore = db ?: run {
            onResult(false, "Cloud service unavailable")
            return
        }
        if (userId.isBlank()) {
            onResult(false, "Please sign in first")
            return
        }
        val payload = hashMapOf(
            "userId" to userId,
            "userEmail" to userEmail.take(160),
            "userName" to userName.take(120),
            "category" to category.take(40),
            "subject" to subject.trim().take(120),
            "description" to description.trim().take(1500),
            "status" to "open",
            "priority" to "normal",
            "createdAt" to SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        )
        firestore.collection("complaints").add(payload)
            .addOnSuccessListener { onResult(true, "Complaint submitted. Support will reply here.") }
            .addOnFailureListener { e ->
                val isDenied = (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                    com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                val msg = if (isDenied) {
                    "Permission denied. Publish the latest firestore.rules or sign in again."
                } else {
                    "Failed to submit complaint. Please try again."
                }
                onResult(false, msg)
            }
    }

    fun listenToUserWaitlist(userId: String) {
        waitlistReg?.remove()
        val firestore = db ?: return
        if (userId.isBlank() || PlayReviewAccount.isReviewerUid(userId)) {
            _hasJoinedWaitlist.value = false
            return
        }
        waitlistReg = firestore.collection("waitlist")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, _ ->
                if (snap != null && !snap.isEmpty) {
                    _hasJoinedWaitlist.value = true
                }
            }
    }

    fun joinWaitlist(
        userId: String,
        email: String,
        phone: String,
        productType: String = "all",
        onResult: (Boolean, String) -> Unit
    ) {
        if (PlayReviewAccount.isReviewerUid(userId)) {
            onResult(false, PlayReviewAccount.READ_ONLY_MESSAGE)
            return
        }
        val firestore = db ?: run {
            onResult(false, "Cloud service unavailable")
            return
        }
        if (userId.isBlank()) {
            onResult(false, "Please sign in first")
            return
        }
        if (_hasJoinedWaitlist.value) {
            onResult(true, "You're already on the priority waitlist!")
            return
        }
        val safeProd = productType.trim().ifBlank { "all" }.take(40)
        val docId = "${userId}_${safeProd}"
        val payload = hashMapOf(
            "userId" to userId,
            "email" to email.trim().take(160),
            "phone" to phone.trim().take(20),
            "productType" to safeProd,
            "status" to "waiting",
            "createdAt" to SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        )
        firestore.collection("waitlist").document(docId).set(payload)
            .addOnSuccessListener {
                _hasJoinedWaitlist.value = true
                onResult(true, "Added to priority waitlist!")
            }
            .addOnFailureListener { e ->
                val code = (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code
                if (code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    // Verify whether this user is already on the waitlist (Firestore denies .set() overwrite as update!)
                    firestore.collection("waitlist")
                        .whereEqualTo("userId", userId)
                        .limit(1)
                        .get()
                        .addOnSuccessListener { existing ->
                            if (!existing.isEmpty) {
                                _hasJoinedWaitlist.value = true
                                onResult(true, "You're already on the priority waitlist!")
                            } else {
                                onResult(false, "Please sign out and sign in again to join the waitlist.")
                            }
                        }
                        .addOnFailureListener {
                            onResult(false, "Please sign out and sign in again to join the waitlist.")
                        }
                } else {
                    onResult(false, "Could not join waitlist. Please try again.")
                }
            }
    }

    fun clear() {
        registrations.forEach { it.remove() }
        registrations.clear()
        complaintsReg?.remove()
        complaintsReg = null
        userAdminReg?.remove()
        userAdminReg = null
        waitlistReg?.remove()
        waitlistReg = null
        started = false
    }
}

fun parseHexColor(hex: String, fallback: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color {
    return try {
        val clean = hex.trim()
        if (clean.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
            androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(clean))
        } else fallback
    } catch (_: Exception) {
        fallback
    }
}
