package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.measure.OpeningPoints
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.measure.Vec3
import io.github.jacobpeterson.trimlab.measure.WallPoints
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.SystemBack
import io.github.jacobpeterson.trimlab.ui.TrimLabApp
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class MeasureFlowTest : ComposeUiTest() {
    private val back = SystemBack()
    private val facing = Vec3(0.0, 0.0, 1.0)
    private val points =
        WallPoints(
            left = Vec3(-1.8, 1.0, -2.0),
            right = Vec3(1.8, 1.0, -2.0),
            floor = Vec3(0.0, 0.0, -2.0),
            ceiling = Vec3(0.0, 2.44, -2.0),
            wallNormal = facing,
        )

    @Test
    fun aScannedWallIsConfirmedAndUsed() =
        runComposeUiTest {
            val viewModel = show(ScanResult.Measured(points))

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()
            onNodeWithTag(MEASURED_WIDTH).assert(hasText("11' 9 3/4\""))
            onNodeWithText("Use").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Wall(Length.inches(141, 3, 4), Length.inches(96, 1, 16)), viewModel.state.value.design.wall)
            onNodeWithContentDescription("More").assertExists()
        }

    @Test
    fun aScannedDoorEndsUpOnTheWall() =
        runComposeUiTest {
            val corners =
                listOf(
                    Vec3(-0.9, 2.03, -2.0),
                    Vec3(0.0, 2.03, -2.0),
                    Vec3(0.0, 0.02, -2.0),
                    Vec3(-0.9, 0.0, -2.0),
                )
            val viewModel = show(ScanResult.Measured(points.copy(openings = listOf(OpeningPoints(corners)))))

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()
            onNodeWithText("Use").performScrollTo().performClick()
            waitForIdle()

            val door =
                viewModel.state.value.design.openings
                    .single()
            assertEquals(Opening(door.id, OpeningKind.DOOR, Length.inches(35), Length.inches(35)), door)
        }

    @Test
    fun backFromTheConfirmScreenGoesToTheWallSizeUnchanged() =
        runComposeUiTest {
            val viewModel = show(ScanResult.Measured(points))

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()
            runOnIdle { back.press() }
            waitForIdle()

            onNodeWithTag(WIDTH_FIELD).assertExists()
            assertEquals(SampleDesigns.chairRailWall.wall, viewModel.state.value.design.wall)
        }

    @Test
    fun aFailedScanIsExplainedOnTheWallSizeScreen() =
        runComposeUiTest {
            val viewModel = show(ScanResult.Failed(ScanFailure.CAMERA_DENIED))

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithTag(SCAN_PROBLEM).assert(hasText(ScanFailure.CAMERA_DENIED.displayName))
            assertEquals(SampleDesigns.chairRailWall.wall, viewModel.state.value.design.wall)
        }

    @Test
    fun aCameraBlockedForGoodLinksToSettings() =
        runComposeUiTest {
            var opened = 0
            show(ScanResult.Failed(ScanFailure.CAMERA_BLOCKED), openSettings = { opened++ })

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithTag(SCAN_PROBLEM).assert(hasText(ScanFailure.CAMERA_BLOCKED.displayName))
            onNodeWithText("Open settings").performScrollTo().performClick()
            assertEquals(1, opened)
        }

    @Test
    fun aCameraRefusedOnceHasNoSettingsLink() =
        runComposeUiTest {
            show(ScanResult.Failed(ScanFailure.CAMERA_DENIED), openSettings = {})

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithText("Open settings").assertDoesNotExist()
        }

    @Test
    fun aPlaneThatIsNotAWallIsAFailedScan() =
        runComposeUiTest {
            show(ScanResult.Measured(points.copy(wallNormal = Vec3.Up)))

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithTag(SCAN_PROBLEM).assert(hasText(ScanFailure.NO_WALL.displayName))
        }

    @Test
    fun cancellingTheScanGoesBackToTheWallSize() =
        runComposeUiTest {
            show(ScanResult.Cancelled)

            openWallSize()
            onNodeWithText("Measure with the camera").performScrollTo().performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithTag(WIDTH_FIELD).assertExists()
            onNodeWithTag(SCAN_PROBLEM).assertDoesNotExist()
        }

    @Test
    fun theTopBarScansAndCancellingComesBackToTheDesign() =
        runComposeUiTest {
            show(ScanResult.Cancelled)

            onNodeWithContentDescription(MEASURE_WITH_CAMERA).performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithContentDescription("More").assertExists()
        }

    @Test
    fun aFailedScanFromTheDesignIsStillExplained() =
        runComposeUiTest {
            show(ScanResult.Failed(ScanFailure.CAMERA_DENIED))

            onNodeWithContentDescription(MEASURE_WITH_CAMERA).performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()

            onNodeWithTag(SCAN_PROBLEM).assert(hasText(ScanFailure.CAMERA_DENIED.displayName))
        }

    @Test
    fun aBlankWallOffersToMeasureTheRealOne() =
        runComposeUiTest {
            val viewModel = show(ScanResult.Measured(points), design = SampleDesigns.emptyWall)

            onNodeWithText(MEASURE_WITH_CAMERA).performClick()
            onNodeWithText(FINISH).performClick()
            waitForIdle()
            onNodeWithText("Use").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Wall(Length.inches(141, 3, 4), Length.inches(96, 1, 16)), viewModel.state.value.design.wall)
        }

    @Test
    fun withoutArThereIsNoMeasureButton() =
        runComposeUiTest {
            show(ScanResult.Cancelled, ArSupport.UNSUPPORTED, design = SampleDesigns.emptyWall)

            onNodeWithContentDescription(MEASURE_WITH_CAMERA).assertDoesNotExist()
            onNodeWithText(MEASURE_WITH_CAMERA).assertDoesNotExist()
            openWallSize()

            onNodeWithText("Measure with the camera").assertDoesNotExist()
        }

    private fun Ui.show(
        result: ScanResult,
        support: ArSupport = ArSupport.SUPPORTED,
        openSettings: (() -> Unit)? = null,
        design: WallDesign = SampleDesigns.chairRailWall,
    ): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        val scanning =
            ArScanning(support, openSettings) { onResult, _ ->
                Button(onClick = { onResult(result) }) { Text(FINISH) }
            }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            back.Provide { TrimLabApp(state, viewModel::onAction, InMemoryHints(Hint.DRAG), scanning = scanning) }
        }
        waitForIdle()
        return viewModel
    }

    private fun Ui.openWallSize() {
        onNodeWithContentDescription("More").performClick()
        onNodeWithText("Wall size").performClick()
        waitForIdle()
    }

    private companion object {
        const val FINISH = "Finish scan"
    }
}
