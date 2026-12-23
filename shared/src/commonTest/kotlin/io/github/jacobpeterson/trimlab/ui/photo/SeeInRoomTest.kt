package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.measure.Vec3
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import io.github.jacobpeterson.trimlab.measure.WallPoints
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.TrimLabApp
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.wallsize.ArScanning
import io.github.jacobpeterson.trimlab.ui.wallsize.ArSupport
import io.github.jacobpeterson.trimlab.ui.wallsize.MEASURE_WITH_CAMERA
import kotlin.test.Test
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class SeeInRoomTest : ComposeUiTest() {
    private val points =
        WallPoints(
            left = Vec3(-1.8288, 1.0, -2.0),
            right = Vec3(1.8288, 1.0, -2.0),
            floor = Vec3(0.0, 0.0, -2.0),
            ceiling = Vec3(0.0, 2.4384, -2.0),
            wallNormal = Vec3(0.0, 0.0, 1.0),
        )

    @Test
    fun aScansPhotoTurnsTheDrawingIntoTheRoomAndBack() =
        runComposeUiTest {
            scan(SamplePhoto.photo)
            waitUntil(
                timeoutMillis = LOAD_TIMEOUT,
            ) { onAllNodes(hasText(SEE_IN_ROOM)).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText(SEE_IN_ROOM).assertIsNotSelected()
            onNodeWithContentDescription(IN_PHOTO).assertDoesNotExist()

            onNodeWithText(SEE_IN_ROOM).performClick()

            onNodeWithText(SEE_IN_ROOM).assertIsSelected()
            onNodeWithContentDescription(IN_PHOTO).assertExists()

            onNodeWithText(SEE_IN_ROOM).performClick()

            onNodeWithContentDescription(IN_PHOTO).assertDoesNotExist()
        }

    @Test
    fun aScanWithoutAPhotoHasNoRoomToSee() =
        runComposeUiTest {
            scan(photo = null)

            onNodeWithText(SEE_IN_ROOM).assertDoesNotExist()
        }

    private fun Ui.scan(photo: WallPhoto?) {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        val scanning =
            ArScanning(ArSupport.SUPPORTED) { onResult, _ ->
                Button(onClick = { onResult(ScanResult.Measured(points, photo)) }) { Text(FINISH) }
            }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val kept by viewModel.photo.collectAsStateWithLifecycle()
            TrimLabApp(
                state,
                viewModel::onAction,
                InMemoryHints(Hint.DRAG),
                scanning = scanning,
                photo = kept,
            )
        }
        onNodeWithContentDescription(MEASURE_WITH_CAMERA).performClick()
        onNodeWithText(FINISH).performClick()
        waitForIdle()
        onNodeWithText("Use").performScrollTo().performClick()
        waitForIdle()
    }

    private companion object {
        const val FINISH = "Finish scan"
        const val IN_PHOTO = "Wall 12 feet wide by 8 feet tall, in your photo"
        const val LOAD_TIMEOUT = 5_000L
    }
}
