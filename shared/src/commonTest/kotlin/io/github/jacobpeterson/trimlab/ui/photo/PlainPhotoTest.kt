package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.TrimLabApp
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.design.ADD_PHOTO
import io.github.jacobpeterson.trimlab.ui.design.CHANGE_PHOTO
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class PlainPhotoTest : ComposeUiTest() {
    private val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
    private val image = SamplePhoto.photo.image

    @Test
    fun aTakenPhotoIsShownWithTheWallOnItsCorners() =
        runComposeUiTest {
            show { onPhoto, _ -> PhotoPicking(take = { onPhoto(image) }, choose = {}) }

            openMenu(ADD_PHOTO)
            onNodeWithText("Take a photo").performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            assertNull(viewModel.photo.value)
            onNodeWithText("Done").performClick()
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

            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Place the wall's corners") }
        }

    @Test
    fun theCornersOfAPhotoCanBeCorrectedLater() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
            show { _, _ -> PhotoPicking(take = null, choose = {}) }
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }

            onNodeWithText(SEE_IN_ROOM).performClick()
            onNodeWithText(ADJUST).performClick()
            onNodeWithText(WALL_CORNERS).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            onNodeWithContentDescription("Top left corner").nudge("Move right")
            onNodeWithText("Done").performClick()
            waitForIdle()

            val kept = viewModel.photo.value
            assertSame(image, kept?.image)
            assertEquals(SamplePhoto.corners.moved(PhotoCorner.TOP_LEFT, 0.01, 0.0), kept?.corners)
        }

    @Test
    fun whatIsPaintedInFrontIsKeptWithThePhoto() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
            show { _, _ -> PhotoPicking(take = null, choose = {}) }
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }

            onNodeWithText(SEE_IN_ROOM).performClick()
            onNodeWithText(ADJUST).performClick()
            onNodeWithText(IN_FRONT).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            onNodeWithTag(PAINTED_PHOTO).performTouchInput { click() }
            onNodeWithText("Done").performClick()
            waitForIdle()

            onNodeWithText(SEE_IN_ROOM).assertIsSelected()
            assertNotNull(viewModel.photo.value?.foreground)
            assertSame(image, viewModel.photo.value?.image)
        }

    @Test
    fun aBlockedCameraIsExplained() =
        runComposeUiTest {
            show { _, onCameraBlocked -> PhotoPicking(take = onCameraBlocked, choose = {}) }

            openMenu(ADD_PHOTO)
            onNodeWithText("Take a photo").performClick()

            onNodeWithText("Camera access is off").assertExists()
        }

    @Test
    fun thePhotoIsSharedOnlyFromTheRoom() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
            val shared = mutableListOf<ByteArray>()
            show(onSharePhoto = { shared += it }) { _, _ -> PhotoPicking(take = null, choose = {}) }
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }
            onNodeWithContentDescription(SHARE_PHOTO).assertDoesNotExist()

            onNodeWithText(SEE_IN_ROOM).performClick()
            onNodeWithContentDescription(SHARE_PHOTO).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { shared.isNotEmpty() }

            assertEquals(1, shared.single().decodeToImageBitmap().width)
        }

    @Test
    fun aBlankWallWithAPhotoCanBeCleared() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.ClearDesign)
            viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
            show { _, _ -> PhotoPicking(take = null, choose = {}) }
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }

            openMenu("Clear design")
            onNodeWithText(SEE_IN_ROOM).assertDoesNotExist()

            onNodeWithText("Undo").performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }
        }

    @Test
    fun inTheRoomEachLayerHasASwitchAndOnlyTrimStartsOn() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.AddOpening(OpeningKind.DOOR))
            viewModel.onAction(EditorAction.Select(null))
            viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
            show { _, _ -> PhotoPicking(take = null, choose = {}) }
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(SEE_IN_ROOM) }
            onNodeWithContentDescription("Wall on the photo").assertDoesNotExist()

            onNodeWithText(SEE_IN_ROOM).performClick()

            onNodeWithContentDescription("Baseboard on the photo").assertIsOn()
            onNodeWithContentDescription("Door on the photo").assertIsOff()
            onNodeWithContentDescription(
                "Wall on the photo",
            ).performScrollTo().assertIsOff().performClick().assertIsOn()
            onNodeWithContentDescription("Baseboard on the photo").performScrollTo().performClick().assertIsOff()

            val design = viewModel.state.value.design
            assertTrue(design.wallOverPhoto)
            assertEquals(listOf(false, true), design.layers.map { it.overPhoto })
            assertNull(viewModel.state.value.selection)
        }

    private fun Ui.has(text: String) = onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun Ui.openMenu(item: String) {
        onNodeWithContentDescription("More").performClick()
        onNodeWithText(item).performClick()
        waitForIdle()
    }

    private fun Ui.show(
        onSharePhoto: ((ByteArray) -> Unit)? = null,
        picking: (onPhoto: (ByteArray) -> Unit, onCameraBlocked: () -> Unit) -> PhotoPicking,
    ) {
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val photo by viewModel.photo.collectAsStateWithLifecycle()
            TrimLabApp(
                state,
                viewModel::onAction,
                photo = photo,
                photoPicking = { onPhoto, onCameraBlocked -> picking(onPhoto, onCameraBlocked) },
                onSharePhoto = onSharePhoto,
            )
        }
        waitForIdle()
    }

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
    }
}
