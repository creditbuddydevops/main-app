package `in`.org.creditbuddy.app

import android.app.Application
import `in`.org.creditbuddy.app.telemetry.ApiLogInterceptor
import `in`.org.creditbuddy.app.telemetry.Telemetry
import kotlinx.coroutines.CoroutineExceptionHandler
import okhttp3.OkHttpClient

/**
 * Main Application class for Creditbuddy.
 * Configured in AndroidManifest.xml with android:name=".MyApp"
 */
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        `in`.org.creditbuddy.app.utils.RateLimiter.init(this)
        Telemetry.init(this)
    }
}

// Global OkHttpClient instance with automatic telemetry logging
val okHttp: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .addInterceptor(ApiLogInterceptor())
        .build()
}

// Global CoroutineExceptionHandler for logging unhandled coroutine exceptions
val coroutineHandler = CoroutineExceptionHandler { _, e ->
    Telemetry.error("COROUTINE", e.message ?: "Unhandled coroutine error", e)
}
