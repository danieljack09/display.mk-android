package mk.display.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/*
 * Almost all white, with the site's indigo used sparingly: for the active
 * filter, the price, the primary button and the selected tab. Nothing else is
 * coloured, so a wall of TV photographs stays the loudest thing on screen.
 *
 * There is no dark theme. The site has none, and a catalogue of product shots
 * on white looks wrong inverted, so the status bar is forced to dark icons on a
 * light background whatever the system setting is.
 */

val Indigo = Color(0xFF242582)
val IndigoPressed = Color(0xFF1B1C63)
val IndigoSurface = Color(0xFFF2F2FA)

val Ink = Color(0xFF2A2A3C)
val InkMuted = Color(0xFF5A5A6C)
val Hairline = Color(0xFFE4E4EE)
val Canvas = Color(0xFFFFFFFF)
val CanvasDim = Color(0xFFF4F4F8)

val Discount = Color(0xFFC62828)
val DiscountSurface = Color(0xFFFDECEC)
val InStock = Color(0xFF2E7D32)

private val DisplayMkColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = IndigoSurface,
    onPrimaryContainer = Indigo,
    secondary = Indigo,
    onSecondary = Color.White,
    secondaryContainer = IndigoSurface,
    onSecondaryContainer = Indigo,
    background = Canvas,
    onBackground = Ink,
    surface = Canvas,
    onSurface = Ink,
    surfaceVariant = CanvasDim,
    onSurfaceVariant = InkMuted,
    outline = Hairline,
    outlineVariant = Hairline,
    error = Discount,
    onError = Color.White,
)

private val DisplayMkTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        // Brand and model sit above every card; small, wide and loud.
        labelLarge = TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        ),
    )
}

@Composable
fun DisplayMkTheme(content: @Composable () -> Unit) {
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = DisplayMkColors,
        typography = DisplayMkTypography,
        shapes = DisplayMkShapes,
        content = content,
    )
}
