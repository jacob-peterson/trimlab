package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.TrimLabApp
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.design.ADD_PHOTO
import io.github.jacobpeterson.trimlab.ui.design.CHANGE_PHOTO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class PlainPhotoTest : ComposeUiTest() {
    private val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
    private val image = SamplePhoto.photo.image

    @Test
    fun aTakenPhotoIsShownWithTheWallInIt() =
        runComposeUiTest {
            show { onPhoto, _ -> PhotoPicking(take = { onPhoto(image) }, choose = {}) }

            openMenu(ADD_PHOTO)
            onNodeWithText("Take a photo").performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }

            onNodeWithText(SEE_IN_ROOM).assertIsSelected()
            assertContentEquals(image, viewModel.photo.value?.image)
            openMenu(CHANGE_PHOTO)
        }

    @Test
    fun withoutACameraThePhotosOpenStraightAway() =
        runComposeUiTest {
            show { onPhoto, _ -> PhotoPicking(take = null, choose = { onPhoto(image) }) }

            openMenu(ADD_PHOTO)
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }

            onNodeWithText(SEE_IN_ROOM).assertIsSelected()
        }

    @Test
    fun aBlockedCameraIsExplained() =
        runComposeUiTest {
            show { _, onCameraBlocked -> PhotoPicking(take = onCameraBlocked, choose = {}) }

            openMenu(ADD_PHOTO)
            onNodeWithText("Take a photo").performClick()

            onNodeWithText("Camera access is off").assertExists()
        }

    private fun Ui.has(text: String) = onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun Ui.openMenu(item: String) {
        onNodeWithContentDescription("More").performClick()
        onNodeWithText(item).performClick()
        waitForIdle()
    }

    private fun Ui.show(picking: (onPhoto: (ByteArray) -> Unit, onCameraBlocked: () -> Unit) -> PhotoPicking) {
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val photo by viewModel.photo.collectAsStateWithLifecycle()
            TrimLabApp(
                state,
                viewModel::onAction,
                photo = photo,
                photoPicking = { onPhoto, onCameraBlocked -> picking(onPhoto, onCameraBlocked) },
            )
        }
        waitForIdle()
    }

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
    }
}
