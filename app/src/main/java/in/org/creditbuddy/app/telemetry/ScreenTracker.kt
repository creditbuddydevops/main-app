package `in`.org.creditbuddy.app.telemetry

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.navigation.NavController

/** Auto screen tracking for classic Activity-based apps. */
object ScreenTracker : Application.ActivityLifecycleCallbacks {
    override fun onActivityResumed(activity: Activity) {
        if (Telemetry.autoActivityScreens) Telemetry.screen(activity.javaClass.simpleName)
    }
    override fun onActivityCreated(a: Activity, b: Bundle?) {}
    override fun onActivityStarted(a: Activity) {}
    override fun onActivityPaused(a: Activity) {}
    override fun onActivityStopped(a: Activity) {}
    override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {}
}

/**
 * Jetpack Compose Navigation: call once, right after you create the NavController.
 *   val nav = rememberNavController()
 *   TrackScreens(nav)
 */
@Composable
fun TrackScreens(navController: NavController) {
    DisposableEffect(navController) {
        Telemetry.autoActivityScreens = false   // route names replace "MainActivity"
        val listener = NavController.OnDestinationChangedListener { _, dest, _ ->
            Telemetry.screen(dest.route ?: dest.label?.toString() ?: "unknown")
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
}
