package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.scene.view.WallHole
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.TrimLabApp
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.design.GRIP
import io.github.jacobpeterson.trimlab.ui.design.NO_OPENINGS
import io.github.jacobpeterson.trimlab.ui.design.SHARE
import io.github.jacobpeterson.trimlab.ui.design.START
import io.github.jacobpeterson.trimlab.ui.design.scrollClearOfTheControls
import io.github.jacobpeterson.trimlab.ui.layers.ADD_BUTTON
import io.github.jacobpeterson.trimlab.ui.layers.ADD_PHOTO
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun aNewDesignStartsWithAPhotoOfTheWall() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.ClearDesign)
            show { onPhoto, _ -> PhotoPicking(take = { onPhoto(image) }, choose = {}) }
            onNodeWithText(START).assertExists()

            onNodeWithText("Take a photo").performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            assertNull(viewModel.photo.value)
            onNodeWithText("Done").performClick()
            waitForPhoto()

            onNodeWithText(START).assertDoesNotExist()
            onNodeWithContentDescription(IN_PHOTO).assertExists()
            assertContentEquals(image, viewModel.photo.value?.image)
        }

    @Test
    fun theAddButtonPutsAPhotoBehindADrawnWall() =
        runComposeUiTest {
            show { onPhoto, _ -> PhotoPicking(take = { onPhoto(image) }, choose = {}) }
            onNodeWithText(START).assertDoesNotExist()

            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithText(ADD_PHOTO).performClick()
            onNodeWithText("Take a photo").performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            onNodeWithText("Done").performClick()
            waitForPhoto()

            onNodeWithContentDescription(IN_PHOTO).assertExists()
            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithText(ADD_PHOTO).assertDoesNotExist()
        }

    @Test
    fun findOpeningsMarksTheRoomsBeyondTheWall() =
        runComposeUiTest {
            var holes = emptyList<WallHole>()
            show(finder = { FoundInPhoto(byteArrayOf(), holes) }) { onPhoto, _ ->
                PhotoPicking(take = null, choose = { onPhoto(image) })
            }
            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithText(ADD_PHOTO).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            onNodeWithText("Done").performClick()
            waitForPhoto()

            scrollClearOfTheControls(onNodeWithText(FIND_OPENINGS)).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(NO_OPENINGS) }
            mainClock.advanceTimeBy(MESSAGE_GONE)
            onNodeWithText(NO_OPENINGS).assertDoesNotExist()

            holes = listOf(WallHole(0.25, 0.0, 0.5, 0.75))
            scrollClearOfTheControls(onNodeWithText(FIND_OPENINGS)).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Doorway") }

            assertEquals(
                OpeningKind.DOORWAY,
                viewModel.state.value.design.openings
                    .single()
                    .kind,
            )
        }

    @Test
    fun withoutACameraThePhotosOpenStraightAway() =
        runComposeUiTest {
            show { onPhoto, _ -> PhotoPicking(take = null, choose = { onPhoto(image) }) }

            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithText(ADD_PHOTO).performClick()

            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Place the wall's corners") }
        }

    @Test
    fun theLightCanBeSetByHand() =
        runComposeUiTest {
            showWithPhoto()
            if (!has("Light comes from")) scrollClearOfTheControls(onNodeWithText(PHOTO_LAYER)).performClick()
            waitForIdle()

            scrollClearOfTheControls(onNodeWithText("Right")).performClick()

            assertEquals(PhotoLight.RIGHT, viewModel.state.value.design.photoLight)
            onNodeWithText("Right").assertIsSelected()
            viewModel.onAction(EditorAction.Undo)
            assertEquals(PhotoLight.AUTO, viewModel.state.value.design.photoLight)
        }

    @Test
    fun deletingThePhotoGoesBackToADrawnWallAndUndoBringsItBack() =
        runComposeUiTest {
            showWithPhoto()

            scrollClearOfTheControls(onNodeWithText(PHOTO_LAYER)).performTouchInput { swipeLeft() }
            waitForIdle()

            assertNull(viewModel.photo.value)
            onNodeWithContentDescription(IN_PHOTO).assertDoesNotExist()
            onNodeWithText("Baseboard").assertExists()
            onNodeWithText("Photo deleted").assertExists()

            onNodeWithText("Undo").performClick()
            waitForPhoto()
            onNodeWithContentDescription(IN_PHOTO).assertExists()
        }

    @Test
    fun aBlankWallWhosePhotoIsDeletedStaysDrawn() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.ClearDesign)
            showWithPhoto()

            openPhotoLayer()
            scrollClearOfTheControls(onNodeWithText("Delete")).performClick()
            waitForIdle()

            onNodeWithText(START).assertDoesNotExist()
            onNodeWithText("A blank wall").assertExists()
        }

    @Test
    fun thePhotoCanBeHiddenForTheDrawingWithoutLosingIt() =
        runComposeUiTest {
            showWithPhoto()

            onNodeWithContentDescription(SHOW_PHOTO)
                .performScrollTo()
                .assertIsOn()
                .performClick()
                .assertIsOff()

            onNodeWithContentDescription(IN_PHOTO).assertDoesNotExist()
            assertNotNull(viewModel.photo.value)
        }

    @Test
    fun trimIsSelectedOnThePhotoAndItsSettingsOpen() =
        runComposeUiTest {
            showWithPhoto()
            openPhotoLayer()

            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            waitForIdle()

            onNode(hasTestTag(GRIP)).assertExists()
            onNodeWithText(WALL_CORNERS).assertDoesNotExist()
        }

    @Test
    fun theCornersOfAPhotoCanBeCorrectedLater() =
        runComposeUiTest {
            showWithPhoto()

            openPhotoLayer()
            scrollClearOfTheControls(onNodeWithText(WALL_CORNERS)).performClick()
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
            showWithPhoto()

            openPhotoLayer()
            scrollClearOfTheControls(onNodeWithText(IN_FRONT)).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { has("Done") }
            onNodeWithTag(PAINTED_PHOTO).performTouchInput { click() }
            onNodeWithText("Done").performClick()
            waitForPhoto()

            onNodeWithContentDescription(IN_PHOTO).assertExists()
            assertNotNull(viewModel.photo.value?.foreground)
            assertSame(image, viewModel.photo.value?.image)
        }

    @Test
    fun aBlockedCameraIsExplained() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.ClearDesign)
            show { _, onCameraBlocked -> PhotoPicking(take = onCameraBlocked, choose = {}) }

            onNodeWithText("Take a photo").performClick()

            onNodeWithText("Camera access is off").assertExists()
        }

    @Test
    fun sharingSendsThePhotoOrTheDrawnWallWhicheverIsShown() =
        runComposeUiTest {
            val shared = mutableListOf<ByteArray>()
            showWithPhoto { shared += it }

            onNodeWithContentDescription(SHARE).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { shared.isNotEmpty() }

            assertEquals(1, shared.single().decodeToImageBitmap().width)

            scrollClearOfTheControls(onNodeWithContentDescription(SHOW_PHOTO)).performClick()
            onNodeWithContentDescription(SHARE).performClick()
            waitUntil(timeoutMillis = LOAD_TIMEOUT) { shared.size == 2 }

            assertTrue(shared.last().decodeToImageBitmap().width > 1000)
        }

    @Test
    fun clearingABlankWallWithAPhotoStartsOverAndCanBeUndone() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.ClearDesign)
            showWithPhoto()

            openMenu("Clear design")
            onNodeWithText(START).assertExists()

            onNodeWithText("Undo").performClick()
            waitForPhoto()
        }

    @Test
    fun onThePhotoEachLayerHasASwitchThatStartsOn() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.AddOpening(OpeningKind.DOOR))
            viewModel.onAction(EditorAction.Select(null))
            showWithPhoto()

            onNodeWithContentDescription("Baseboard on the photo").assertIsOn()
            onNodeWithContentDescription("Door on the photo").assertIsOn()
            onNodeWithContentDescription(
                "Wall on the photo",
            ).performScrollTo().assertIsOn().performClick().assertIsOff()
            scrollClearOfTheControls(
                onNodeWithContentDescription("Baseboard on the photo"),
            ).performClick().assertIsOff()

            val design = viewModel.state.value.design
            assertFalse(design.wallOverPhoto)
            assertEquals(listOf(false, true), design.layers.map { it.overPhoto })
            assertNull(viewModel.state.value.selection)
        }

    private fun Ui.showWithPhoto(onSharePhoto: ((ByteArray) -> Unit)? = null) {
        viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
        show(onSharePhoto) { _, _ -> PhotoPicking(take = null, choose = {}) }
        waitForPhoto()
    }

    private fun Ui.waitForPhoto() {
        waitUntil(timeoutMillis = LOAD_TIMEOUT) { has(PHOTO_LAYER) }
        waitForIdle()
    }

    private fun Ui.openPhotoLayer() {
        scrollClearOfTheControls(onNodeWithText(PHOTO_LAYER)).performClick()
        waitForIdle()
    }

    private fun Ui.has(text: String) = onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun Ui.openMenu(item: String) {
        onNodeWithContentDescription("More").performClick()
        onNodeWithText(item).performClick()
        waitForIdle()
    }

    private fun Ui.show(
        onSharePhoto: ((ByteArray) -> Unit)? = null,
        finder: PhotoFinder? = null,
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
                finder = finder,
            )
        }
        waitForIdle()
    }

    private companion object {
        const val IN_PHOTO = "Wall 12 feet wide by 8 feet tall, in your photo"
        const val LOAD_TIMEOUT = 5_000L
        const val MESSAGE_GONE = 6_000L
    }
}
