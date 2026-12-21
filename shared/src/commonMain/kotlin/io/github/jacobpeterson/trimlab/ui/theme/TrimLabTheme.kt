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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF54504A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE4DED4),
        onPrimaryContainer = Color(0xFF2A2723),
        inversePrimary = Color(0xFFD3CBBE),
        secondary = Color(0xFF5E6455),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD3D9C8),
        onSecondaryContainer = Color(0xFF262A21),
        tertiary = Color(0xFF9E553A),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF4DDD2),
        onTertiaryContainer = Color(0xFF3B1709),
        background = Color(0xFFFBFAF7),
        onBackground = Color(0xFF2E2C29),
        surface = Color(0xFFFBFAF7),
        onSurface = Color(0xFF2E2C29),
        surfaceVariant = Color(0xFFE6E0D5),
        onSurfaceVariant = Color(0xFF57524B),
        surfaceTint = Color(0xFF54504A),
        inverseSurface = Color(0xFF33312D),
        inverseOnSurface = Color(0xFFF2EFE8),
        error = Color(0xFFAE3A2C),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF8DCD5),
        onErrorContainer = Color(0xFF410B04),
        outline = Color(0xFF878175),
        outlineVariant = Color(0xFFD3CDC2),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFFFBFAF6),
        surfaceDim = Color(0xFFDDD8CE),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF2EFE8),
        surfaceContainer = Color(0xFFEDEAE0),
        surfaceContainerHigh = Color(0xFFE7E3D9),
        surfaceContainerHighest = Color(0xFFE0DBD0),
    )

private val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFD3CBBE),
        onPrimary = Color(0xFF33302B),
        primaryContainer = Color(0xFF54504A),
        onPrimaryContainer = Color(0xFFEDEAE0),
        inversePrimary = Color(0xFF54504A),
        secondary = Color(0xFFBBBFAF),
        onSecondary = Color(0xFF2A2E25),
        secondaryContainer = Color(0xFF454B3E),
        onSecondaryContainer = Color(0xFFDDE0D3),
        tertiary = Color(0xFFE6A589),
        onTertiary = Color(0xFF4E2213),
        tertiaryContainer = Color(0xFF743F2B),
        onTertiaryContainer = Color(0xFFF4DDD2),
        background = Color(0xFF1C1B19),
        onBackground = Color(0xFFE9E5DC),
        surface = Color(0xFF1C1B19),
        onSurface = Color(0xFFE9E5DC),
        surfaceVariant = Color(0xFF494640),
        onSurfaceVariant = Color(0xFFCBC5BA),
        surfaceTint = Color(0xFFD3CBBE),
        inverseSurface = Color(0xFFE9E5DC),
        inverseOnSurface = Color(0xFF33312D),
        error = Color(0xFFF0B4A8),
        onError = Color(0xFF5E1509),
        errorContainer = Color(0xFF8A2A1D),
        onErrorContainer = Color(0xFFF8DCD5),
        outline = Color(0xFF959086),
        outlineVariant = Color(0xFF494640),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF42403C),
        surfaceDim = Color(0xFF1C1B19),
        surfaceContainerLowest = Color(0xFF161513),
        surfaceContainerLow = Color(0xFF22211E),
        surfaceContainer = Color(0xFF272623),
        surfaceContainerHigh = Color(0xFF31302C),
        surfaceContainerHighest = Color(0xFF3C3A36),
    )

@Composable
fun TrimLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSheetColor provides if (darkTheme) DarkSheet else LightSheet) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content,
        )
    }
}

internal val sheetColor: Color
    @Composable get() = LocalSheetColor.current

private val LightSheet = Color(0xFFEAE6DC)
private val DarkSheet = Color(0xFF2A2926)
private val LocalSheetColor = staticCompositionLocalOf { LightSheet }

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
