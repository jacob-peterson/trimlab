package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.TrimLabApp
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import kotlin.test.Test
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class SeeInRoomTest : ComposeUiTest() {
    @Test
    fun aPhotoTurnsTheDrawingIntoTheRoomAndBack() =
        runComposeUiTest {
            show(SamplePhoto.photo)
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
    fun aDesignWithoutAPhotoHasNoRoomToSee() =
        runComposeUiTest {
            show(photo = null)

            onNodeWithText(SEE_IN_ROOM).assertDoesNotExist()
        }

    private fun Ui.show(photo: WallPhoto?) {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            TrimLabApp(state, viewModel::onAction, InMemoryHints(Hint.DRAG), photo = photo)
        }
    }

    private companion object {
        const val IN_PHOTO = "Wall 12 feet wide by 8 feet tall, in your photo"
        const val LOAD_TIMEOUT = 5_000L
    }
}
