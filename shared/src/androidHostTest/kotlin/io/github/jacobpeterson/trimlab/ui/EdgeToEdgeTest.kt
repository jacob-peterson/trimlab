package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import io.github.jacobpeterson.trimlab.measure.WallGeometry
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.ui.layers.AddTrimSheet
import io.github.jacobpeterson.trimlab.ui.wallsize.MeasuredWallScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EdgeToEdgeTest : ComposeUiTest() {
    private val sheet = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    private val homeBar =
        WindowInsetsCompat
            .Builder()
            .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 0, 0, HOME_BAR))
            .build()

    @Test
    fun theAddSheetScrollsUnderTheHomeBarAndEndsAboveIt() =
        assertEdgeToEdge(last = "Outlet") {
            AddTrimSheet(SampleDesigns.state(), onAction = {}, onClose = {}, Modifier.fillMaxSize())
        }

    @Test
    fun theMeasuredWallScrollsUnderTheHomeBarAndEndsAboveIt() =
        assertEdgeToEdge(last = "0") {
            MeasuredWallScreen(
                WallMeasurement(WallGeometry.metres(3.6), WallGeometry.metres(2.44)),
                SampleDesigns.state(),
                onUse = {},
                onScanAgain = {},
                onClose = {},
                wallHeight = 160.dp,
                modifier = Modifier.fillMaxSize(),
            )
        }

    private fun assertEdgeToEdge(
        last: String,
        content: @Composable () -> Unit,
    ) = runComposeUiTest {
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(homeBar), content)
        }
        val bottom = onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot().bottom

        assertEquals(bottom, onNode(sheet).getUnclippedBoundsInRoot().bottom)
        onNode(sheet).performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> assertTrue(scroll(0f, FAR_DOWN)) }
        waitForIdle()
        val end = with(density) { bottom - HOME_BAR.toDp() }
        assertTrue(onNodeWithText(last).getUnclippedBoundsInRoot().bottom <= end)
    }

    private companion object {
        const val HOME_BAR = 100
        const val FAR_DOWN = 10_000f
    }
}
