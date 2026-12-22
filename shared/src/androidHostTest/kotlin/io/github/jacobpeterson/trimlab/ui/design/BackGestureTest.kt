package io.github.jacobpeterson.trimlab.ui.design

import android.view.View
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class BackGestureTest : ComposeUiTest() {
    @Test
    fun aDragFromTheWallsSideGripIsNotTakenAsTheBackGesture() =
        runComposeUiTest {
            lateinit var view: View
            setContent {
                view = LocalView.current
                EditableWall(
                    SampleDesigns.state(),
                    onAction = {},
                    modifier = Modifier.size(300.dp, 240.dp),
                    wallHandles = true,
                )
            }
            waitForIdle()

            val grip = onNode(hasTestTag(GRIP) and hasContentDescription("Wall width")).fetchSemanticsNode()
            val centre = grip.boundsInRoot.center
            val wallEnd = with(density) { 300.dp.toPx() }.toInt()

            val reserved = view.systemGestureExclusionRects
            assertTrue(reserved.any { it.contains(centre.x.toInt(), centre.y.toInt()) && it.right >= wallEnd })
        }
}
