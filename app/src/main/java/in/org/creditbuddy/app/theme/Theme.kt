package `in`.org.creditbuddy.app.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = staticCompositionLocalOf { true }

data class AppPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val circleButtonBg: Color,
    val circleButtonIcon: Color,
    val navBarBg: Color,
    val limeTextOnSurface: Color,
    val purpleTextOnSurface: Color
)

// Pre-allocated singletons: zero per-frame allocations & instant atomic theme swap
private val DarkAppPalette = AppPalette(
    isDark = true,
    background = BrandCarbon,
    surface = SurfaceDark,
    surfaceAlt = SurfaceDarkAlt,
    border = BorderDark,
    textPrimary = BrandWhite,
    textSecondary = TextMutedDark,
    circleButtonBg = BrandWhite,
    circleButtonIcon = BrandCarbon,
    navBarBg = Color(0xFF1F1F1F),
    limeTextOnSurface = BrandLime,
    purpleTextOnSurface = BrandPurple
)

private val LightAppPalette = AppPalette(
    isDark = false,
    background = CanvasLight,
    surface = BrandWhite,
    surfaceAlt = Color(0xFFEDEDEA),
    border = BorderLight,
    textPrimary = BrandCarbon,
    textSecondary = TextMutedLight,
    circleButtonBg = BrandWhite,
    circleButtonIcon = BrandCarbon,
    navBarBg = BrandCarbon,
    limeTextOnSurface = BrandLimeDark,
    purpleTextOnSurface = BrandPurpleDeep
)

fun paletteFor(isDark: Boolean): AppPalette = if (isDark) DarkAppPalette else LightAppPalette

val LocalAppPalette = staticCompositionLocalOf { DarkAppPalette }

private val DarkColorScheme = darkColorScheme(
    primary = BrandLime,
    onPrimary = BrandCarbon,
    primaryContainer = SurfaceDark,
    onPrimaryContainer = BrandLime,
    secondary = BrandPurple,
    onSecondary = BrandCarbon,
    secondaryContainer = SurfaceDarkAlt,
    onSecondaryContainer = BrandWhite,
    tertiary = ChartOrange,
    onTertiary = BrandCarbon,
    background = BrandCarbon,
    onBackground = BrandWhite,
    surface = SurfaceDark,
    onSurface = BrandWhite,
    surfaceVariant = SurfaceDarkAlt,
    onSurfaceVariant = TextMutedDark,
    outline = BorderDark,
    error = SemanticDangerSoft,
    onError = BrandCarbon
)

private val LightColorScheme = lightColorScheme(
    primary = BrandCarbon,
    onPrimary = BrandWhite,
    primaryContainer = BrandLime,
    onPrimaryContainer = BrandCarbon,
    secondary = BrandPurple,
    onSecondary = BrandCarbon,
    secondaryContainer = BrandWhite,
    onSecondaryContainer = BrandCarbon,
    tertiary = ChartOrange,
    onTertiary = BrandCarbon,
    background = CanvasLight,
    onBackground = BrandCarbon,
    surface = BrandWhite,
    onSurface = BrandCarbon,
    surfaceVariant = Color(0xFFEDEDEA),
    onSurfaceVariant = TextMutedLight,
    outline = BorderLight,
    error = SemanticDanger,
    onError = BrandWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CreditbuddyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val appPalette = if (darkTheme) DarkAppPalette else LightAppPalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(darkTheme) {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalAppPalette provides appPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
