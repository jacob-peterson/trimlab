package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class AppTest : ComposeUiTest() {
    private var backFellThrough = false
    private val dispatcher = NavigationEventDispatcher { backFellThrough = true }
    private val systemBack = DirectNavigationEventInput().also(dispatcher::addInput)

    @Test
    fun theWallKeepsItsSizeWhenTheKeypadOpens() = runComposeUiTest {
        showApp()
        val before = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot

        onNodeWithText("Baseboard").performClick()
        onNodeWithText("Custom").performClick()
        onNodeWithText("Done").assertExists()

        assertEquals(before.size, onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot.size)
    }

    @Test
    fun customOpensItsOwnScreenInPlaceOfTheLayers() = runComposeUiTest {
        showApp()
        onNodeWithText("Baseboard").performClick()

        onNodeWithText("Custom").performClick()

        onNodeWithText("Baseboard height").assertExists()
        onNodeWithText("Done").assertExists()
        onNodeWithText("Chair rail").assertDoesNotExist()
        onNodeWithText("Wall size").assertDoesNotExist()

        onNodeWithText("Back to design").performClick()

        onNodeWithText("Baseboard").assertIsSelected()
        onNodeWithText("Done").assertDoesNotExist()
    }

    @Test
    fun backLeavesTheCustomSizeScreenThenClearsTheSelection() = runComposeUiTest {
        showApp()
        onNodeWithText("Baseboard").performClick()
        onNodeWithText("Custom").performClick()

        pressBack()

        onNodeWithText("Done").assertDoesNotExist()
        onNodeWithText("Baseboard").assertIsSelected()

        pressBack()

        onNodeWithText("Custom").assertDoesNotExist()
        onNodeWithText("Baseboard").assertIsNotSelected()
        assertFalse(backFellThrough)
    }

    @Test
    fun backLeavesTheWallSizeScreen() = runComposeUiTest {
        showApp()
        openMenu("Wall size")
        onNodeWithText("Back to design").assertExists()

        pressBack()

        onNodeWithText("Back to design").assertDoesNotExist()
        assertFalse(backFellThrough)
    }

    @Test
    fun theCutListOpensFromTheDesignAndBackClosesIt() = runComposeUiTest {
        showApp()
        openMenu("Cut list")
        onNodeWithText("Buy").assertExists()

        pressBack()

        onNodeWithText("Buy").assertDoesNotExist()
        assertFalse(backFellThrough)
    }

    @Test
    fun tappingTheRailsDimensionSelectsItAndOpensItsHeight() = runComposeUiTest {
        showApp()

        editDimension("Edit chair rail height")

        onNodeWithText("Chair rail height").assertExists()
        onNodeWithTag(MEASUREMENT_FIELD).assert(hasText("2' 8\""))

        onNodeWithText("Back to design").performClick()
        onNodeWithText("Chair rail").assertIsSelected()
    }

    @Test
    fun tappingTheWallHeightOpensWallSizeOnTheHeightField() = runComposeUiTest {
        showApp()

        editDimension("Edit wall height")

        onNodeWithText("Wall size").assertExists()
        onNodeWithTag(HEIGHT_FIELD).assertIsFocused()
    }

    @Test
    fun aCrownAddedFromThePickerTakesItsSizeFromItsSelector() = runComposeUiTest {
        showApp()

        onNodeWithContentDescription("Add crown").performScrollTo().performClick()
        waitForIdle()

        onNodeWithText("Crown").assertIsSelected()
        onNodeWithContentDescription("Add crown").assertIsNotEnabled()
        onNodeWithText("3 5/8\"").assertIsSelected()

        onNodeWithText("5 1/4\"").performScrollTo().performClick()
        waitForIdle()

        onNodeWithText("5 1/4\"").assertIsSelected()
        onNode(hasContentDescription("Crown drop 5 and 1 quarter inches", substring = true)).assertExists()
    }

    @Test
    fun backWithNothingToCloseLeavesTheApp() = runComposeUiTest {
        showApp()

        pressBack()

        assertTrue(backFellThrough)
    }

    private fun Ui.showApp() {
        val owner = object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = dispatcher
        }
        setContent {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) { App() }
        }
        waitForIdle()
        expandLayers()
    }

    private fun Ui.expandLayers() {
        val expand = SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)
        if (onAllNodes(expand).fetchSemanticsNodes().isNotEmpty()) onNode(expand).performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
    }

    private fun Ui.openMenu(item: String) {
        onNodeWithContentDescription("More").performClick()
        onNodeWithText(item).performClick()
        waitForIdle()
    }

    private fun Ui.editDimension(label: String) {
        val actions = onNodeWithTag(WALL).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        runOnIdle { actions.single { it.label == label }.action() }
        waitForIdle()
    }

    private fun Ui.pressBack() {
        runOnIdle { systemBack.backCompleted() }
        waitForIdle()
    }
}
