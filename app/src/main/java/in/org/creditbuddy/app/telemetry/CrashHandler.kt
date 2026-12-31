package `in`.org.creditbuddy.app.telemetry

import android.app.Application
import android.content.Context
import com.google.firebase.Timestamp
import org.json.JSONObject
import java.util.Date

/**
 * A crash kills the process, so we can't upload from inside the handler.
 * Instead: save the crash to SharedPreferences synchronously (commit),
 * then upload it on the next app launch.
 * Install AFTER Firebase/Crashlytics init so we chain to Crashlytics' handler.
 */
object CrashHandler {
    private const val PREFS = "telemetry_prefs"
    private const val KEY = "pending_crash"

    fun install(app: Application) {
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            if (Telemetry.enabled) {
                try {
                    // H-09 fix: scrub PII/tokens before persisting crash payload to SharedPreferences
                    val json = JSONObject().apply {
                        put("message", Scrubber.scrub(e.message ?: e.javaClass.simpleName).take(1500))
                        put("exception", e.javaClass.name)
                        put("stackTrace", Scrubber.scrub(e.stackTraceToString()).take(4000))
                        put("fingerprint", Fingerprint.of(e))
                        put("thread", thread.name)
                        put("sessionId", Telemetry.sessionId)
                        put("screen", Telemetry.currentScreenName() ?: "")
                        put("occurredAt", System.currentTimeMillis())
                    }
                    prefs.edit().putString(KEY, json.toString()).commit()   // commit = synchronous
                } catch (_: Throwable) {
                }
            }
            previous?.uncaughtException(thread, e)   // let Crashlytics + system finish the job
        }
    }

    fun uploadPending(app: Application) {
        if (!Telemetry.enabled) return
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null) ?: return
        try {
            val j = JSONObject(raw)
            val at = Timestamp(Date(j.optLong("occurredAt", System.currentTimeMillis())))
            val sid = j.optString("sessionId")

            val data = HashMap<String, Any?>(Telemetry.baseFields())
            data["level"] = "FATAL"
            data["tag"] = "CRASH"
            data["message"] = Scrubber.scrub(j.optString("message")).take(1500)
            data["exception"] = j.optString("exception")
            data["stackTrace"] = Scrubber.scrub(j.optString("stackTrace"))
            data["fingerprint"] = j.optString("fingerprint")
            data["thread"] = j.optString("thread")
            data["sessionId"] = sid
            data["screen"] = j.optString("screen").ifEmpty { null }
            data["recovered"] = true
            data["timestamp"] = at
            Telemetry.enqueueRaw("app_logs", data)

            if (sid.isNotEmpty()) {
                Telemetry.enqueueRaw(
                    "sessions",
                    mapOf("crashed" to true, "endedAt" to at),
                    docId = sid,
                    merge = true
                )
            }
        } catch (e: Exception) {
            android.util.Log.w("Telemetry", "bad pending crash: ${e.message}")
        } finally {
            prefs.edit().remove(KEY).apply()
        }
        Telemetry.flush()
    }
}
