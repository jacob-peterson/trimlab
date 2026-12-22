package io.github.jacobpeterson.trimlab.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

class ThemeContrastTest {
    @Test
    fun textIsReadableOnEverySurfaceItSitsOn() {
        for (colors in listOf(LightColors, DarkColors)) {
            for ((pair, contrast) in colors.textPairs()) {
                assertTrue(contrast >= READABLE_TEXT, "$pair is $contrast to 1")
            }
        }
    }

    @Test
    fun outlinesAndGripsStandOut() {
        for (colors in listOf(LightColors, DarkColors)) {
            for (behind in listOf(colors.surface, colors.surfaceContainer)) {
                assertTrue(contrast(colors.outline, behind) >= VISIBLE_SHAPE)
            }
        }
        assertTrue(contrast(OnWallColors.accent, OnWallColors.surface) >= READABLE_TEXT)
        assertTrue(contrast(OnWallColors.warning, OnWallColors.surface) >= READABLE_TEXT)
        assertTrue(contrast(OnWallColors.onSurface, OnWallColors.surface) >= READABLE_TEXT)
    }

    private fun ColorScheme.textPairs(): Map<String, Float> {
        val surfaces = listOf(surface, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest)
        val onSurfaces =
            surfaces.flatMapIndexed { i, behind ->
                listOf(
                    "onSurface on surface $i" to contrast(onSurface, behind),
                    "onSurfaceVariant on surface $i" to contrast(onSurfaceVariant, behind),
                    "primary on surface $i" to contrast(primary, behind),
                    "error on surface $i" to contrast(error, behind),
                )
            }
        return onSurfaces.toMap() +
            mapOf(
                "onPrimary" to contrast(onPrimary, primary),
                "onPrimaryContainer" to contrast(onPrimaryContainer, primaryContainer),
                "onSecondary" to contrast(onSecondary, secondary),
                "onSecondaryContainer" to contrast(onSecondaryContainer, secondaryContainer),
                "onSecondaryContainer on the sheet" to contrast(onSecondaryContainer, surfaceContainer),
                "onTertiary" to contrast(onTertiary, tertiary),
                "onTertiaryContainer" to contrast(onTertiaryContainer, tertiaryContainer),
                "onError" to contrast(onError, error),
                "onErrorContainer" to contrast(onErrorContainer, errorContainer),
                "inverseOnSurface" to contrast(inverseOnSurface, inverseSurface),
                "inversePrimary" to contrast(inversePrimary, inverseSurface),
            )
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        const val READABLE_TEXT = 4.5f
        const val VISIBLE_SHAPE = 3f
    }
}
