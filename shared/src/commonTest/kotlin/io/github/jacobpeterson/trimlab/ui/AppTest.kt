package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.ui.components.PlatformModalStyle
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.MEASUREMENT_FIELD
import io.github.jacobpeterson.trimlab.ui.design.START
import io.github.jacobpeterson.trimlab.ui.design.VALUE_PILL
import io.github.jacobpeterson.trimlab.ui.design.scrollClearOfTheControls
import io.github.jacobpeterson.trimlab.ui.designs.DESIGN_NAME_FIELD
import io.github.jacobpeterson.trimlab.ui.layers.ADD_BUTTON
import io.github.jacobpeterson.trimlab.ui.layers.stockSizesTag
import io.github.jacobpeterson.trimlab.ui.licences.LICENCES
import io.github.jacobpeterson.trimlab.ui.licences.licences
import io.github.jacobpeterson.trimlab.ui.photo.Room
import io.github.jacobpeterson.trimlab.ui.wallsize.HEIGHT_FIELD
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class AppTest : ComposeUiTest() {
    private val hallway = SavedDesign(1, "Hallway", SampleDesigns.chairRailWall)
    private val dining = SavedDesign(2, "Dining room", SampleDesigns.casingWall)
    private var designs = InMemoryDesigns(hallway)
    private var backFellThrough = false
    private val dispatcher = NavigationEventDispatcher { backFellThrough = true }
    private val systemBack = DirectNavigationEventInput().also(dispatcher::addInput)

    private fun Ui.scrollToSizes(sizes: Measurement) {
        onNodeWithText("Delete").performScrollTo()
        onNodeWithTag(stockSizesTag(sizes)).performScrollTo()
    }

    @Test
    fun theWallKeepsItsWidthWhenTheKeypadOpens() =
        runComposeUiTest {
            showApp()
            waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(WALL).fetchSemanticsNodes().isNotEmpty() }
            val before = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot

            scrollClearOfTheControls(onNodeWithText("Baseboard")).performClick()
            scrollToSizes(Measurement.BASEBOARD_HEIGHT)
            scrollClearOfTheControls(onNodeWithText("Custom")).performClick()
            onNodeWithText("Done").assertExists()

            assertEquals(before.width, onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot.width)
        }

    @Test
    fun customOpensItsOwnScreenInPlaceOfTheLayers() =
        runComposeUiTest {
            showApp()
            scrollClearOfTheControls(onNodeWithText("Baseboard")).performClick()

            scrollToSizes(Measurement.BASEBOARD_HEIGHT)
            scrollClearOfTheControls(onNodeWithText("Custom")).performClick()

            onNodeWithText("Baseboard height").assertExists()
            onNodeWithText("Done").assertExists()
            onNodeWithText("Chair rail").assertDoesNotExist()
            onNodeWithText("Wall size").assertDoesNotExist()

            onNodeWithText("Cancel").performClick()

            onNodeWithText("Baseboard").assertIsSelected()
            onNodeWithText("Done").assertDoesNotExist()
        }

    @Test
    fun backLeavesTheCustomSizeScreenThenClearsTheSelection() =
        runComposeUiTest {
            showApp()
            scrollClearOfTheControls(onNodeWithText("Baseboard")).performClick()
            scrollToSizes(Measurement.BASEBOARD_HEIGHT)
            scrollClearOfTheControls(onNodeWithText("Custom")).performClick()

            pressBack()

            onNodeWithText("Done").assertDoesNotExist()
            onNodeWithText("Baseboard").assertIsSelected()

            pressBack()

            onNodeWithText("Custom").assertDoesNotExist()
            onNodeWithText("Baseboard").assertIsNotSelected()
            assertFalse(backFellThrough)
        }

    @Test
    fun backLeavesTheWallSizeScreen() =
        runComposeUiTest {
            showApp()
            openMenu("Wall size")
            onNodeWithContentDescription(PlatformModalStyle.closeLabel).assertExists()

            pressBack()

            onNodeWithContentDescription(PlatformModalStyle.closeLabel).assertDoesNotExist()
            assertFalse(backFellThrough)
        }

    @Test
    fun theBackButtonLeavesTheWallSizeScreen() =
        runComposeUiTest {
            showApp()
            openMenu("Wall size")

            onNodeWithContentDescription(PlatformModalStyle.closeLabel).performClick()

            onNodeWithContentDescription(PlatformModalStyle.closeLabel).assertDoesNotExist()
        }

    @Test
    fun theCutListSlidesUpFromTheBottomAndBackDown() =
        runComposeUiTest {
            showApp()
            val close = onNodeWithContentDescription(PlatformModalStyle.closeLabel)

            fun top() = close.fetchSemanticsNode().positionInRoot.y

            onNodeWithContentDescription("More").performClick()
            waitForIdle()
            mainClock.autoAdvance = false
            onNodeWithText("Cut list").performClick()
            mainClock.advanceTimeBy(100)
            val rising = top()
            mainClock.advanceTimeBy(2_000)
            val settled = top()
            assertTrue(rising > settled)

            close.performClick()
            mainClock.advanceTimeBy(100)
            assertTrue(top() > settled)
            mainClock.advanceTimeBy(2_000)
            close.assertDoesNotExist()
            onNodeWithTag(WALL).assertExists()
        }

    @Test
    fun theCutListOpensFromTheDesignAndBackClosesIt() =
        runComposeUiTest {
            showApp()
            openMenu("Cut list")
            onNodeWithText("Buy").assertExists()

            pressBack()

            onNodeWithText("Buy").assertDoesNotExist()
            assertFalse(backFellThrough)
        }

    @Test
    fun theLicencesOpenFromTheDesignListTapelineAndBackClosesThem() =
        runComposeUiTest {
            showApp()
            openMenu("Open-source licences")
            waitUntil(timeoutMillis = LOAD_TIMEOUT) {
                runCatching { onNodeWithTag(LICENCES).performScrollToNode(hasText("Tapeline core")) }.isSuccess
            }
            onNodeWithText("Tapeline core").assertExists()

            pressBack()

            onNodeWithText("Tapeline core").assertDoesNotExist()
            assertFalse(backFellThrough)
        }

    @Test
    fun tappingTheRailsPillOpensItsHeight() =
        runComposeUiTest {
            showApp()
            scrollClearOfTheControls(onNodeWithText("Chair rail")).performClick()

            tapPill("Chair rail height")

            onNodeWithText("Chair rail height").assertExists()
            onNodeWithTag(MEASUREMENT_FIELD).assert(hasText("2' 8\""))

            onNodeWithText("Cancel").performClick()
            onNodeWithText("Chair rail").assertIsSelected()
        }

    @Test
    fun tappingTheWallHeightPillOpensWallSizeOnTheHeightField() =
        runComposeUiTest {
            setContent { TrimLabApp(SampleDesigns.state(), onAction = {}, hints = InMemoryHints(Hint.DRAG)) }
            scrollClearOfTheControls(onNodeWithText("Wall")).performClick()

            tapPill("Wall height")

            onNodeWithText("Wall size").assertExists()
            onNodeWithTag(HEIGHT_FIELD).assertIsFocused()
        }

    @Test
    fun aCrownAddedFromThePickerTakesItsSizeFromItsSelector() =
        runComposeUiTest {
            showApp()

            onNodeWithTag(ADD_BUTTON).performClick()
            scrollClearOfTheControls(onNodeWithContentDescription("Add crown")).performClick()
            waitForIdle()

            onNodeWithText("Crown").assertIsSelected()
            chip("3 5/8\"").assertIsSelected()

            scrollToSizes(Measurement.CROWN_DROP)
            chip("5 1/4\"").performScrollTo().performClick()
            waitForIdle()

            chip("5 1/4\"").assertIsSelected()
            onNodeWithText("5 1/4\" drop").assertExists()

            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithContentDescription("Add crown").assertIsNotEnabled()
        }

    @Test
    fun backWithNothingToCloseLeavesTheApp() =
        runComposeUiTest {
            showApp()

            pressBack()

            assertTrue(backFellThrough)
        }

    @Test
    fun theFirstStartAsksForAPhotoOrADrawnWall() =
        runComposeUiTest {
            designs = InMemoryDesigns()

            showApp()

            onNodeWithText(START).assertExists()
            onNodeWithTag(ADD_BUTTON).assertDoesNotExist()

            onNodeWithText(Room.ARMCHAIR.label).performScrollTo().performClick()
            waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(START).fetchSemanticsNodes().isEmpty() }

            assertEquals(
                Room.ARMCHAIR.wall,
                designs.saved
                    .single()
                    .design.wall,
            )
            assertEquals(1, designs.photos.size)
            onNodeWithTag(ADD_BUTTON).assertExists()
        }

    @Test
    fun aSavedDesignOpensInPlaceOfTheBlankWall() =
        runComposeUiTest {
            designs = InMemoryDesigns(SavedDesign(1, "Hallway", SampleDesigns.casingWall))

            showApp()

            onNodeWithText("Window").assertExists()
        }

    @Test
    fun anEditIsSavedForNextTime() =
        runComposeUiTest {
            showApp()

            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithContentDescription("Add door").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(
                listOf(OpeningKind.DOOR),
                designs.saved
                    .single()
                    .design.openings
                    .map { it.kind },
            )
        }

    @Test
    fun tappingTheNameRenamesTheDesignAndABlankNameIsNotAccepted() =
        runComposeUiTest {
            showApp()

            onNodeWithText("Hallway").performClick()
            onNodeWithTag(DESIGN_NAME_FIELD).performTextReplacement("   ")
            onNodeWithText("Save").assertIsNotEnabled()
            onNodeWithTag(DESIGN_NAME_FIELD).performTextReplacement(" Dining room ")
            onNodeWithText("Save").performClick()
            waitForIdle()

            onNodeWithText("Dining room").assertExists()
            onNodeWithTag(DESIGN_NAME_FIELD).assertDoesNotExist()
            assertEquals("Dining room", designs.saved.single().name)
        }

    @Test
    fun cancellingTheNameKeepsTheOldOne() =
        runComposeUiTest {
            showApp()

            onNodeWithText("Hallway").performClick()
            onNodeWithTag(DESIGN_NAME_FIELD).performTextReplacement("Dining room")
            onNodeWithText("Cancel").performClick()
            waitForIdle()

            onNodeWithText("Hallway").assertExists()
            assertEquals("Hallway", designs.saved.single().name)
        }

    @Test
    fun theListShowsEverySavedDesignAndMarksTheOpenOne() =
        runComposeUiTest {
            designs = InMemoryDesigns(dining, hallway)
            showApp()

            openMenu("Designs")

            onNodeWithText("Dining room").assertIsNotSelected().assert(hasText("12' × 8'"))
            onNodeWithText("Hallway").assertIsSelected().assert(hasText("Open now"))

            pressBack()

            onNodeWithText("Dining room").assertDoesNotExist()
            assertFalse(backFellThrough)
        }

    @Test
    fun switchingKeepsBothDesignsEdits() =
        runComposeUiTest {
            designs = InMemoryDesigns(dining, hallway)
            showApp()
            addDoor()

            openMenu("Designs")
            onNodeWithText("Dining room").performClick()
            waitForIdle()

            onNodeWithText("Window").assertExists()
            onNodeWithText("Hallway").assertDoesNotExist()
            onNodeWithContentDescription("Undo").assertIsNotEnabled()
            addDoor()

            openMenu("Designs")
            onNodeWithText("Hallway").performClick()
            waitForIdle()

            onNodeWithText("Door").assertExists()
            onNodeWithText("Window").assertDoesNotExist()
            assertEquals(
                mapOf(
                    "Hallway" to listOf(OpeningKind.DOOR),
                    "Dining room" to listOf(OpeningKind.DOOR, OpeningKind.WINDOW, OpeningKind.DOOR),
                ),
                designs.saved.associate { saved -> saved.name to saved.design.openings.map { it.kind } },
            )
        }

    @Test
    fun aNewDesignLeavesTheOldOneInTheList() =
        runComposeUiTest {
            showApp()
            addDoor()

            openMenu("Designs")
            onNodeWithText("New design").performClick()
            nameNewDesign("Bedroom")

            onNodeWithText("Bedroom").assertExists()
            onNodeWithText(START).assertExists()
            onNodeWithContentDescription("Undo").assertDoesNotExist()

            openMenu("Designs")
            onNodeWithText("Bedroom").assertIsSelected()
            onNodeWithText("Hallway").assertIsNotSelected()
            assertEquals(
                listOf(OpeningKind.DOOR),
                designs.saved
                    .first()
                    .design.openings
                    .map { it.kind },
            )
        }

    @Test
    fun theMenuStartsANewDesignInTheSameUnits() =
        runComposeUiTest {
            showApp()
            openMenu("Millimetres")

            openMenu("New design")
            onNodeWithText("Create").assertIsNotEnabled()
            nameNewDesign("Bedroom")

            onNodeWithText(START).assertExists()
            assertEquals(listOf("Hallway", "Bedroom"), designs.saved.map { it.name })
            assertEquals(
                UnitSystem.METRIC,
                designs.saved
                    .last()
                    .design.units,
            )
        }

    @Test
    fun undoBringsAClearedDesignBack() =
        runComposeUiTest {
            showApp()

            openMenu("Clear design")
            onNodeWithText(START).assertExists()
            onNodeWithText("Hallway").assertExists()
            assertEquals(SampleDesigns.emptyWall, designs.saved.single().design)
            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Clear design").assertIsNotEnabled()
            onNodeWithText("Cut list").performClick()
            pressBack()

            onNodeWithContentDescription("Undo").performClick()
            waitForIdle()

            onNodeWithText("Baseboard").assertExists()
            assertEquals(hallway, designs.saved.single())
        }

    @Test
    fun theSnackbarUndoesAClear() =
        runComposeUiTest {
            showApp()

            openMenu("Clear design")
            onNodeWithText("Design cleared").assertExists()
            onNodeWithText("Undo").performClick()
            waitForIdle()

            assertEquals(hallway, designs.saved.single())
        }

    @Test
    fun deletingAnotherDesignAsksFirstAndKeepsTheOpenOne() =
        runComposeUiTest {
            designs = InMemoryDesigns(dining, hallway)
            showApp()
            openMenu("Designs")

            onNodeWithContentDescription("Delete Dining room").performClick()
            onNodeWithText("Cancel").performClick()
            waitForIdle()
            assertEquals(listOf(dining, hallway), designs.saved)

            deleteDesign("Dining room")

            onNodeWithText("Dining room").assertDoesNotExist()
            onNodeWithText("Hallway").assertIsSelected()
            assertEquals(listOf(hallway), designs.saved)
        }

    @Test
    fun deletingTheOpenDesignOpensAnother() =
        runComposeUiTest {
            designs = InMemoryDesigns(dining, hallway)
            showApp()
            openMenu("Designs")

            deleteDesign("Hallway")

            onNodeWithText("Dining room").assertIsSelected()
            pressBack()
            onNodeWithText("Window").assertExists()
            assertEquals(listOf(dining), designs.saved)
        }

    @Test
    fun deletingTheOnlyDesignStartsABlankWall() =
        runComposeUiTest {
            showApp()
            openMenu("Designs")

            deleteDesign("Hallway")
            pressBack()

            onNodeWithText(START).assertExists()
            assertEquals(listOf(SampleDesigns.emptyWall), designs.saved.map { it.design })
        }

    private fun Ui.deleteDesign(name: String) {
        onNodeWithContentDescription("Delete $name").performScrollTo().performClick()
        onNodeWithText("Delete").performClick()
        waitForIdle()
    }

    private fun Ui.nameNewDesign(name: String) {
        onNodeWithTag(DESIGN_NAME_FIELD).performTextReplacement(name)
        onNodeWithText("Create").performClick()
        waitForIdle()
    }

    private fun Ui.addDoor() {
        onNodeWithTag(ADD_BUTTON).performClick()
        onNodeWithContentDescription("Add door").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    private fun Ui.showApp() {
        val owner =
            object : NavigationEventDispatcherOwner {
                override val navigationEventDispatcher = dispatcher
            }
        setContent {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides owner,
            ) { App(InMemoryHints(Hint.DRAG), designs = designs) }
        }
        waitForIdle()
    }

    private fun Ui.openMenu(item: String) {
        onNodeWithContentDescription("More").performClick()
        onNodeWithText(item).performClick()
        waitForIdle()
    }

    private fun Ui.tapPill(name: String) {
        onNode(
            hasTestTag(VALUE_PILL) and hasContentDescription(name, substring = true),
        ).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    private fun Ui.pressBack() {
        runOnIdle { systemBack.backCompleted() }
        waitForIdle()
    }

    private fun Ui.chip(size: String) = onNode(hasText(size) and !hasTestTag(VALUE_PILL))

    private companion object {
        const val LOAD_TIMEOUT = 5_000L
    }
}
