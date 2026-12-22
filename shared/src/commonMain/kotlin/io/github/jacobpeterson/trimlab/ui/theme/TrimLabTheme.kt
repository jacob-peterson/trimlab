package io.github.jacobpeterson.trimlab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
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

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF1F56C4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDEE8FC),
        onPrimaryContainer = Color(0xFF12336F),
        inversePrimary = Color(0xFFA9C4FF),
        secondary = Color(0xFF4A5568),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE2EBFD),
        onSecondaryContainer = Color(0xFF173F94),
        tertiary = Color(0xFF1F56C4),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDEE8FC),
        onTertiaryContainer = Color(0xFF12336F),
        background = Color(0xFFF1F3F6),
        onBackground = Color(0xFF161B24),
        surface = Color(0xFFF1F3F6),
        onSurface = Color(0xFF161B24),
        surfaceVariant = Color(0xFFE4E8EE),
        onSurfaceVariant = Color(0xFF566072),
        surfaceTint = Color(0xFF1F56C4),
        inverseSurface = Color(0xFF1E2530),
        inverseOnSurface = Color(0xFFF1F3F6),
        error = Color(0xFFBF2B2B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFCE4E2),
        onErrorContainer = Color(0xFF6B1414),
        outline = Color(0xFF7B8596),
        outlineVariant = Color(0xFFCFD6E0),
        scrim = Color(0xFF0B0F16),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFDCE0E7),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFBFC),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFFFFFFF),
        surfaceContainerHighest = Color(0xFFE3E8EF),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF9DBBFF),
        onPrimary = Color(0xFF0A2459),
        primaryContainer = Color(0xFF24427F),
        onPrimaryContainer = Color(0xFFDEE8FC),
        inversePrimary = Color(0xFF1F56C4),
        secondary = Color(0xFFB7C0CF),
        onSecondary = Color(0xFF222936),
        secondaryContainer = Color(0xFF26396A),
        onSecondaryContainer = Color(0xFFD3E0FF),
        tertiary = Color(0xFF9DBBFF),
        onTertiary = Color(0xFF0A2459),
        tertiaryContainer = Color(0xFF24427F),
        onTertiaryContainer = Color(0xFFDEE8FC),
        background = Color(0xFF0E1116),
        onBackground = Color(0xFFE9ECF1),
        surface = Color(0xFF0E1116),
        onSurface = Color(0xFFE9ECF1),
        surfaceVariant = Color(0xFF2A313C),
        onSurfaceVariant = Color(0xFFA7B0BF),
        surfaceTint = Color(0xFF9DBBFF),
        inverseSurface = Color(0xFFE9ECF1),
        inverseOnSurface = Color(0xFF1A1F28),
        error = Color(0xFFFFB1AA),
        onError = Color(0xFF5E1111),
        errorContainer = Color(0xFF5A1D1C),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF7F8A9B),
        outlineVariant = Color(0xFF434D5C),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF363E4A),
        surfaceDim = Color(0xFF0E1116),
        surfaceContainerLowest = Color(0xFF0A0D11),
        surfaceContainerLow = Color(0xFF14181E),
        surfaceContainer = Color(0xFF191E26),
        surfaceContainerHigh = Color(0xFF202630),
        surfaceContainerHighest = Color(0xFF2A313C),
    )

internal object OnWallColors {
    val accent = Color(0xFF1F5FE0)
    val onAccent = Color(0xFFFFFFFF)
    val surface = Color(0xFFFFFFFF)
    val onSurface = Color(0xFF161B24)
    val edge = Color(0xFFC3CAD5)
    val warning = Color(0xFFBF2B2B)
}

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
internal fun NeutralKeys(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme =
            colors.copy(
                secondaryContainer = colors.surfaceContainerHighest,
                onSecondaryContainer = colors.onSurface,
            ),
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
                    Text("Tertiary", color = MaterialTheme.colorScheme.tertiary)
                    Text("Outline", color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Preview
@Composable
private fun NeutralKeysPreview() =
    TrimLabPreview {
        NeutralKeys { FilledTonalButton(onClick = {}, Modifier.padding(16.dp)) { Text("7") } }
    }
