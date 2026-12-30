package com.yourapp

import android.app.Application
import com.yourapp.telemetry.ApiLogInterceptor
import com.yourapp.telemetry.Telemetry
import kotlinx.coroutines.CoroutineExceptionHandler
import okhttp3.OkHttpClient

// AndroidManifest.xml:  <application android:name=".MyApp" ...>
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()          // Firebase auto-inits before this line
        Telemetry.init(this)
    }
}

// ---------- Retrofit / OkHttp ----------
val okHttp = OkHttpClient.Builder()
    .addInterceptor(ApiLogInterceptor())
    .build()

// ---------- Examples: use anywhere ----------
fun examples() {
    // custom events (shows up in Analytics / Funnels)
    Telemetry.track("signup_completed", mapOf("method" to "google"))
    Telemetry.track("purchase", mapOf("amount" to 499, "plan" to "pro"))

    // caught exceptions
    try {
        riskyThing()
    } catch (e: Exception) {
        Telemetry.error("PAYMENT", "Checkout failed", e, mapOf("orderId" to "A123"))
    }

    // Firestore failures
    // db.collection("x").get().addOnFailureListener { Telemetry.error("FIRESTORE", it.message ?: "", it) }

    Telemetry.warn("CACHE", "Stale cache served")
}

// ---------- Coroutines: catch everything that escapes ----------
val coroutineHandler = CoroutineExceptionHandler { _, e ->
    Telemetry.error("COROUTINE", e.message ?: "Unhandled coroutine error", e)
}
// viewModelScope.launch(coroutineHandler) { ... }

private fun riskyThing() {}
