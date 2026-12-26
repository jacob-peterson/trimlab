package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MasonryTextureTest : ComposeUiTest() {
    @Test
    fun drawingUsesTheLargePictureOnlyOnceItHasLoaded() =
        runComposeUiTest {
            setContent {}
            val texture = MasonryTexture("red_brick")
            texture.load(detailed = false)

            val before = texture.tileFor(LARGE)
            assertFalse(texture.isLoaded(detailed = true))

            texture.load(detailed = true)
            assertTrue(texture.tileFor(LARGE).width > before.width)
        }

    private companion object {
        const val LARGE = 5_000f
    }
}
