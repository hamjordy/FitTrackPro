package nl.fittrackpro.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FitColorScheme = darkColorScheme(
    primary = FitLime,
    onPrimary = FitBackground,
    secondary = FitCyan,
    background = FitBackground,
    onBackground = FitText,
    surface = FitSurface,
    onSurface = FitText,
    surfaceVariant = FitSurfaceAlt,
    onSurfaceVariant = FitMuted,
    outline = FitBorder
)

@Composable
fun FitTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FitColorScheme, content = content)
}
