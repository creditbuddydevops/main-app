package `in`.org.creditbuddy.app.telemetry

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/**
 * One object that feeds the dashboard:
 *  app_logs  <- errors, warnings, API failures, crashes
 *  events    <- screen views + custom events
 *  sessions  <- one doc per session (start, end, duration, crashed)
 *  presence  <- heartbeat doc per user ("active now")
 *
 * Writes are buffered and sent in Firestore batches. Firestore's own offline
 * cache queues them if the phone has no internet, so no extra Room DB needed.
 */
object Telemetry {
    private const val PREFS = "telemetry_prefs"
    private const val KEY_CONSENT = "telemetry_consent_enabled"
    private const val FLUSH_INTERVAL_MS = 30_000L
    private const val FLUSH_SIZE = 20
    private const val MAX_BUFFER = 300
    private const val SESSION_TIMEOUT_MS = 30 * 60_000L
    private const val HEARTBEAT_MS = 60_000L

    // ---- config (change anytime, e.g. from Remote Config) ----
    // H-11 DPDP fix: default false until explicit user opt-in inside Profile -> Security & privacy
    @Volatile var enabled = false
    @Volatile var infoSampleRate = 0.1          // INFO/DEBUG logs: send 10%
    @Volatile var apiSuccessSampleRate = 0.1    // successful API calls: send 10%
    @Volatile var autoActivityScreens = true    // set false if you use Compose Navigation

    private lateinit var app: Application
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val buffer = ArrayList<Item>()
    private var flushJob: Job? = null
    private var heartbeatJob: Job? = null
    private var initialized = false

    private class Item(
        val collection: String,
        val data: Map<String, Any?>,
        val docId: String? = null,
        val merge: Boolean = false
    )

    @Volatile
    var sessionId: String = UUID.randomUUID().toString()
        private set
    private var sessionStart = 0L
    private var lastBackgroundAt = 0L
    private val screenCount = AtomicInteger(0)
    private val eventCount = AtomicInteger(0)
    @Volatile private var currentScreen: String? = null

    private val installId: String by lazy {
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.getString("install_id", null)
            ?: UUID.randomUUID().toString().also { p.edit().putString("install_id", it).apply() }
    }
    private val appVersion: String by lazy {
        runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }
            .getOrNull() ?: "unknown"
    }

    fun isConsentEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_CONSENT, false)

    fun setConsentEnabled(context: Context, granted: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONSENT, granted)
            .apply()
        enabled = granted
        runCatching { FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(granted) }
        if (!granted) {
            flushJob?.cancel()
            heartbeatJob?.cancel()
            synchronized(lock) { buffer.clear() }
            if (initialized) {
                runCatching { db.collection("presence").document(presenceId()).delete() }
            }
        } else if (initialized) {
            onForeground()
            scope.launch { CrashHandler.uploadPending(app) }
        }
    }

    fun clearLocalData(context: Context) {
        flushJob?.cancel()
        heartbeatJob?.cancel()
        synchronized(lock) { buffer.clear() }
        enabled = false
        runCatching { FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(false) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    // =====================================================================
    // Setup — call once from Application.onCreate()
    // =====================================================================
    fun init(application: Application) {
        if (initialized) return
        initialized = true
        app = application
        enabled = isConsentEnabled(application)
        runCatching { FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(enabled) }

        CrashHandler.install(application)
        application.registerActivityLifecycleCallbacks(ScreenTracker)

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = onForeground()
            override fun onStop(owner: LifecycleOwner) = onBackground()
        })

        // Upload pending crash only if user explicitly consented to diagnostics
        if (enabled) {
            scope.launch { CrashHandler.uploadPending(application) }
        }
    }

    // =====================================================================
    // Public API
    // =====================================================================
    fun debug(tag: String, msg: String, extra: Map<String, Any?> = emptyMap()) = log("DEBUG", tag, msg, extra)
    fun info(tag: String, msg: String, extra: Map<String, Any?> = emptyMap()) = log("INFO", tag, msg, extra)
    fun warn(tag: String, msg: String, extra: Map<String, Any?> = emptyMap()) = log("WARN", tag, msg, extra)
    fun error(tag: String, msg: String, t: Throwable? = null, extra: Map<String, Any?> = emptyMap()) =
        log("ERROR", tag, msg, extra, t)

    fun log(
        level: String,
        tag: String,
        message: String,
        extra: Map<String, Any?> = emptyMap(),
        throwable: Throwable? = null
    ) {
        if ((level == "INFO" || level == "DEBUG") && Math.random() > infoSampleRate) return
        emitLog(level, tag, message, extra, throwable)
    }

    fun track(name: String, params: Map<String, Any?> = emptyMap()) {
        if (!enabled || !initialized) return
        eventCount.incrementAndGet()
        val clean = params.mapValues { (_, v) -> if (v is String) Scrubber.scrub(v).take(300) else v }
        enqueue(
            Item(
                "events",
                baseFields() + mapOf(
                    "name" to name,
                    "params" to clean,
                    "timestamp" to FieldValue.serverTimestamp()
                )
            )
        )
    }

    fun screen(name: String) {
        if (!enabled || !initialized || name == currentScreen) return
        currentScreen = name
        screenCount.incrementAndGet()
        enqueue(
            Item(
                "events",
                baseFields() + mapOf(
                    "name" to "screen_view",
                    "screenName" to name,
                    "timestamp" to FieldValue.serverTimestamp()
                )
            )
        )
    }

    private fun isDebuggable(): Boolean {
        if (!initialized) return false
        return (app.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    // =====================================================================
    // Diagnostic / Test Triggers (debug builds only — no-op in release)
    // =====================================================================
    fun triggerTestApiError(endpoint: String = "api.creditbuddy.in/loans/{id}/disburse", statusCode: Int = 500) {
        if (!isDebuggable()) return
        apiCall(
            method = "POST",
            url = endpoint,
            status = statusCode,
            durationMs = (180..650).random().toLong(),
            error = java.io.IOException("HTTP $statusCode Simulated Server Fault"),
            bytes = 0L
        )
        flush()
    }

    fun triggerTestHandledError(tag: String = "PAYMENT", message: String = "Simulated checkout failure: Gateway timeout") {
        if (!isDebuggable()) return
        val testEx = java.util.concurrent.TimeoutException("UPI Gateway connection timed out after 15000ms")
        error(
            tag = tag,
            msg = message,
            t = testEx,
            extra = mapOf(
                "orderId" to "TEST-ORD-${(1000..9999).random()}",
                "amount" to (499..4999).random(),
                "gateway" to "Razorpay",
                "testMode" to true
            )
        )
        flush()
    }

    fun triggerTestWarning(tag: String = "CACHE", message: String = "Stale session cache served to client") {
        if (!isDebuggable()) return
        warn(
            tag = tag,
            msg = message,
            extra = mapOf(
                "cacheAgeMs" to 124000L,
                "strategy" to "stale-while-revalidate"
            )
        )
        flush()
    }

    fun triggerTestCustomEvent(eventName: String = "test_button_clicked") {
        if (!isDebuggable()) return
        track(
            eventName,
            mapOf(
                "trigger" to "diagnostic_panel",
                "testId" to (1000..9999).random(),
                "timestamp" to System.currentTimeMillis()
            )
        )
        flush()
    }

    fun triggerFatalCrash() {
        if (!isDebuggable()) return
        throw RuntimeException("Fatal Crash Test: Verifying CrashHandler recovery on next launch")
    }

    fun flush() {
        val items = synchronized(lock) {
            if (buffer.isEmpty()) return
            ArrayList(buffer).also { buffer.clear() }
        }
        items.chunked(450).forEach { chunk ->           // Firestore batch limit = 500
            val batch = db.batch()
            chunk.forEach { i ->
                val col = db.collection(i.collection)
                val ref = if (i.docId != null) col.document(i.docId) else col.document()
                if (i.merge) batch.set(ref, i.data, SetOptions.merge()) else batch.set(ref, i.data)
            }
            batch.commit().addOnFailureListener {
                // never call Telemetry.log() here, it would loop
                android.util.Log.w("Telemetry", "flush failed: ${it.message}")
            }
        }
    }

    // =====================================================================
    // Internal
    // =====================================================================
    internal fun currentScreenName(): String? = currentScreen

    internal fun baseFields(): Map<String, Any?> = mapOf(
        "userId" to (FirebaseAuth.getInstance().currentUser?.uid ?: installId),
        "installId" to installId,
        "sessionId" to sessionId,
        "appVersion" to appVersion,
        "device" to "${Build.MANUFACTURER} ${Build.MODEL}",
        "androidVersion" to Build.VERSION.SDK_INT,
        "country" to Locale.getDefault().country,
        "screen" to currentScreen
    )

    internal fun enqueueRaw(
        collection: String,
        data: Map<String, Any?>,
        docId: String? = null,
        merge: Boolean = false
    ) = enqueue(Item(collection, data, docId, merge))

    internal fun emitLog(
        level: String,
        tag: String,
        message: String,
        extra: Map<String, Any?>,
        throwable: Throwable?
    ) {
        if (!enabled || !initialized) return
        val data = HashMap<String, Any?>(baseFields())
        extra.forEach { (k, v) -> data[k] = if (v is String) Scrubber.scrub(v).take(500) else v }
        data["level"] = level
        data["tag"] = tag
        data["message"] = Scrubber.scrub(message).take(1500)
        data["timestamp"] = FieldValue.serverTimestamp()
        if (throwable != null) {
            data["exception"] = throwable.javaClass.name
            data["stackTrace"] = Scrubber.scrub(throwable.stackTraceToString()).take(4000)
            data["fingerprint"] = Fingerprint.of(throwable)
            if (level == "ERROR") runCatching { FirebaseCrashlytics.getInstance().recordException(throwable) }
        }
        enqueue(Item("app_logs", data))
    }

    /** Called by ApiLogInterceptor. Failures always sent, successes sampled. */
    internal fun apiCall(
        method: String,
        url: String,
        status: Int?,
        durationMs: Long,
        error: Throwable?,
        bytes: Long?
    ) {
        val failed = error != null || (status ?: 0) >= 400
        if (!failed && Math.random() > apiSuccessSampleRate) return
        emitLog(
            level = if (failed) "ERROR" else "INFO",
            tag = "API",
            message = "$method $url -> ${status ?: error?.javaClass?.simpleName}",
            extra = mapOf(
                "url" to url,
                "method" to method,
                "statusCode" to status,
                "durationMs" to durationMs,
                "responseBytes" to bytes,
                "isFailure" to failed,
                "errorType" to error?.javaClass?.simpleName,
                // dashboard multiplies counts by 1/sampleRate to get real totals
                "sampleRate" to if (failed) 1.0 else apiSuccessSampleRate
            ),
            throwable = error
        )
    }

    private fun enqueue(item: Item) {
        var flushNow = false
        synchronized(lock) {
            if (buffer.size >= MAX_BUFFER) buffer.removeAt(0)   // drop oldest
            buffer.add(item)
            flushNow = buffer.size >= FLUSH_SIZE
        }
        if (flushNow) flush()
    }

    private fun onForeground() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (sessionStart == 0L || now - lastBackgroundAt > SESSION_TIMEOUT_MS) {
            sessionId = UUID.randomUUID().toString()
            sessionStart = now
            screenCount.set(0)
            eventCount.set(0)
            enqueue(
                Item(
                    "sessions",
                    baseFields() + mapOf("startedAt" to FieldValue.serverTimestamp(), "crashed" to false),
                    docId = sessionId,
                    merge = true
                )
            )
            flush()
        }
        startLoops()
    }

    private fun onBackground() {
        if (!enabled) return
        lastBackgroundAt = System.currentTimeMillis()
        flushJob?.cancel()
        heartbeatJob?.cancel()
        runCatching { db.collection("presence").document(presenceId()).delete() }
        enqueue(
            Item(
                "sessions",
                mapOf(
                    "endedAt" to FieldValue.serverTimestamp(),
                    "durationMs" to (lastBackgroundAt - sessionStart),
                    "screenCount" to screenCount.get(),
                    "eventCount" to eventCount.get()
                ),
                docId = sessionId,
                merge = true
            )
        )
        flush()
    }

    private fun presenceId() = FirebaseAuth.getInstance().currentUser?.uid ?: installId

    private fun startLoops() {
        flushJob?.cancel()
        heartbeatJob?.cancel()
        flushJob = scope.launch {
            while (isActive) { delay(FLUSH_INTERVAL_MS); flush() }
        }
        heartbeatJob = scope.launch {
            while (isActive) {
                runCatching {
                    db.collection("presence").document(presenceId()).set(
                        mapOf(
                            "lastSeen" to FieldValue.serverTimestamp(),
                            "sessionId" to sessionId,
                            "screen" to currentScreen,
                            "appVersion" to appVersion,
                            "country" to Locale.getDefault().country
                        )
                    )
                }
                delay(HEARTBEAT_MS)
            }
        }
    }
}
