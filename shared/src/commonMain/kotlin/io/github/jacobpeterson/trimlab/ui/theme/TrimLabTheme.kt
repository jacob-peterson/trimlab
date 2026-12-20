package io.github.jacobpeterson.trimlab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF7A5230),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDCC2),
        onPrimaryContainer = Color(0xFF2D1600),
        secondary = Color(0xFF5E6B5A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE1ECDB),
        onSecondaryContainer = Color(0xFF1B2419),
        background = Color(0xFFFBF8F3),
        onBackground = Color(0xFF1F1B16),
        surface = Color(0xFFFBF8F3),
        onSurface = Color(0xFF1F1B16),
        surfaceVariant = Color(0xFFEFE7DD),
        onSurfaceVariant = Color(0xFF4D463D),
        outline = Color(0xFF7F766C),
    )

private val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFF0B98C),
        onPrimary = Color(0xFF482A0C),
        primaryContainer = Color(0xFF603F1F),
        onPrimaryContainer = Color(0xFFFFDCC2),
        secondary = Color(0xFFC5D0BF),
        onSecondary = Color(0xFF2F3A2D),
        secondaryContainer = Color(0xFF465242),
        onSecondaryContainer = Color(0xFFE1ECDB),
        background = Color(0xFF171310),
        onBackground = Color(0xFFECE0D6),
        surface = Color(0xFF171310),
        onSurface = Color(0xFFECE0D6),
        surfaceVariant = Color(0xFF4D463D),
        onSurfaceVariant = Color(0xFFD1C5B8),
        outline = Color(0xFF9A8F84),
    )

@Composable
fun TrimLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}

@Composable
internal fun TrimLabPreview(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    TrimLabTheme(darkTheme) { Surface(content = content) }
}

@Preview
@Composable
private fun TrimLabThemePreview() {
    Row {
        for (dark in listOf(false, true)) {
            TrimLabPreview(darkTheme = dark) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Primary", color = MaterialTheme.colorScheme.primary)
                    Text("Secondary", color = MaterialTheme.colorScheme.secondary)
                    Text("Outline", color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
