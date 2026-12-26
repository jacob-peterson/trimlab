package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.ScreenOfSize
import io.github.jacobpeterson.trimlab.ui.SystemBack
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.components.PlatformModalStyle
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.layers.ADD_BUTTON
import io.github.jacobpeterson.trimlab.ui.layers.ADD_TRIM_SHEET
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class DesignScreenTest : ComposeUiTest() {
    private val back = SystemBack()

    @Test
    fun theLayersSitBelowTheWallAndScrollInPlace() =
        runComposeUiTest {
            showDesign(SampleDesigns.pictureFrameWall)
            val wall = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot
            val sheet = onNodeWithTag(LAYER_SHEET).fetchSemanticsNode().boundsInRoot
            assertTrue(sheet.top >= wall.bottom)

            onNodeWithTag(LAYER_SHEET).performTouchInput { swipeUp() }
            waitForIdle()

            assertEquals(sheet, onNodeWithTag(LAYER_SHEET).fetchSemanticsNode().boundsInRoot)
            assertEquals(wall, onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot)
            onNodeWithTag(ADD_BUTTON).assertIsDisplayed()
            onNodeWithContentDescription("More").assertIsDisplayed()
        }

    @Test
    fun anOpeningOnABareWallTakesTheInviteAway() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.emptyWall)

            viewModel.onAction(EditorAction.AddOpening(OpeningKind.DOOR))
            waitForIdle()

            onNodeWithText("A blank wall").assertDoesNotExist()
        }

    @Test
    fun anEmptyWallInvitesTheFirstTrimAndGoesAwayOnceThereIsSome() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.emptyWall)

            onNodeWithText("A blank wall").assertIsDisplayed()
            onNode(hasText("Add trim or an opening") and !hasTestTag(ADD_BUTTON)).performClick()
            waitForIdle()
            onNodeWithContentDescription("Add baseboard").assertIsDisplayed().performClick()
            waitForIdle()

            assertEquals(1, viewModel.state.value.design.layers.size)
            onNodeWithText("A blank wall").assertDoesNotExist()
            onNodeWithTag(ADD_TRIM_SHEET).assertDoesNotExist()
        }

    @Test
    fun pickingAStyleDressesTheWallAndTheSnackbarTakesItBack() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.chairRailWall)

            onNodeWithTag(ADD_BUTTON).performClick()
            waitForIdle()
            onNodeWithContentDescription("Use Color drenched").assertIsDisplayed().performClick()
            waitForIdle()

            assertEquals(WallStyle.COLOR_DRENCHED.on(SampleDesigns.chairRailWall), viewModel.state.value.design)
            onNodeWithTag(ADD_TRIM_SHEET).assertDoesNotExist()
            onNodeWithText("Color drenched applied").assertIsDisplayed()

            onNodeWithText("Undo").performClick()
            waitForIdle()

            assertEquals(SampleDesigns.chairRailWall, viewModel.state.value.design)
        }

    @Test
    fun swipingALayerAwayDeletesItAndTheSnackbarBringsItBack() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.chairRailWall)

            onNodeWithText("Baseboard").performTouchInput { swipeLeft() }
            waitForIdle()

            assertEquals(
                listOf(SampleDesigns.chairRail),
                viewModel.state.value.design.layers
                    .map { it.id },
            )
            onNodeWithText("Baseboard deleted").assertIsDisplayed()

            onNodeWithText("Undo").performClick()
            waitForIdle()

            assertEquals(SampleDesigns.chairRailWall, viewModel.state.value.design)
            onNodeWithText("Baseboard").assertIsDisplayed()
        }

    @Test
    fun aLayerCanBeDeletedWithoutSwiping() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.chairRailWall)

            val delete =
                onNode(
                    hasDeleteAction("Delete chair rail"),
                ).fetchSemanticsNode().config[SemanticsActions.CustomActions]
            runOnIdle { delete.single { it.label == "Delete chair rail" }.action() }
            waitForIdle()

            assertEquals(
                listOf(SampleDesigns.baseboard),
                viewModel.state.value.design.layers
                    .map { it.id },
            )
            onNodeWithText("Chair rail deleted").assertIsDisplayed()
        }

    @Test
    fun theWallSectionShowsTheWallsGripsAndColorsWhileOpen() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.chairRailWall)
            onNodeWithText("Wall above rail").assertDoesNotExist()
            assertEquals(0, onAllNodesWithContentDescription("Wall width").fetchSemanticsNodes().size)

            scrollClearOfTheControls(onNodeWithText("Wall")).performClick()
            waitForIdle()

            onNodeWithText("Wall above rail").assertExists()
            onNodeWithContentDescription("Wall width").assertExists()

            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail)) }
            waitForIdle()

            onNodeWithText("Wall above rail").assertDoesNotExist()
            assertEquals(0, onAllNodesWithContentDescription("Wall width").fetchSemanticsNodes().size)
        }

    @Test
    fun openingTheWallSectionLetsGoOfTheSelectedLayer() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.chairRailWall)
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail)) }
            waitForIdle()

            scrollClearOfTheControls(onNodeWithText("Wall")).performClick()
            waitForIdle()

            assertEquals(null, viewModel.state.value.selection)
            onNodeWithContentDescription("Wall height").assertExists()
        }

    private fun hasDeleteAction(label: String) =
        SemanticsMatcher("has $label") { node ->
            node.config
                .getOrElseNullable(SemanticsActions.CustomActions) { null }
                .orEmpty()
                .any { it.label == label }
        }

    @Test
    fun landscapePutsThePanelBesideTheWall() =
        runComposeUiTest {
            var keypad by mutableStateOf<Measurement?>(null)
            val viewModel = showDesign(SampleDesigns.chairRailWall, screen = DpSize(860.dp, 400.dp)) { keypad }
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail)) }
            waitForIdle()

            fun assertBeside(tag: String) {
                val wall = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot
                val panel = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertTrue(panel.left >= wall.right, "$tag starts right of the wall: $panel, $wall")
                assertTrue(
                    panel.top <= wall.bottom && panel.bottom >= wall.top,
                    "$tag sits alongside the wall: $panel, $wall",
                )
                assertTrue(wall.width > panel.width, "the wall keeps most of the width: $panel, $wall")
            }

            assertBeside(LAYER_SHEET)

            keypad = Measurement.RAIL_CENTER_HEIGHT
            waitForIdle()
            assertBeside(KEYPAD_SHEET)

            keypad = null
            waitForIdle()
            onNodeWithTag(ADD_BUTTON).performClick()
            waitForIdle()
            onNodeWithTag(WALL).assertDoesNotExist()
            val menu = onNodeWithTag(ADD_TRIM_SHEET).fetchSemanticsNode().boundsInRoot
            val screen = onRoot().fetchSemanticsNode().boundsInRoot
            assertEquals(screen.width, menu.width)
            assertEquals(screen.bottom, menu.bottom)
            assertTrue(menu.top < screen.height / 10)
        }

    @Test
    fun portraitKeepsThePanelUnderTheWall() =
        runComposeUiTest {
            showDesign(SampleDesigns.chairRailWall, screen = DpSize(400.dp, 640.dp))

            val wall = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot
            val sheet = onNodeWithTag(LAYER_SHEET).fetchSemanticsNode().boundsInRoot
            assertTrue(sheet.top >= wall.bottom)
            assertEquals(wall.width, sheet.width)
        }

    private fun Ui.showDesign(
        design: WallDesign,
        screen: DpSize? = null,
        keypad: () -> Measurement? = { null },
    ): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        if (design.layer(SampleDesigns.pictureFrames) !=
            null
        ) {
            viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
        }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            back.Provide {
                val screenContent = @Composable { size: Modifier ->
                    DesignScreen(
                        state = state,
                        onAction = viewModel::onAction,
                        onWallSize = {},
                        onCutList = {},
                        onDimension = {},
                        onCustom = { _, _ -> },
                        modifier = size,
                        keypad = keypad(),
                    )
                }
                if (screen == null) {
                    screenContent(Modifier.size(400.dp, 640.dp))
                } else {
                    ScreenOfSize(screen) { screenContent(Modifier.fillMaxSize()) }
                }
            }
        }
        waitForIdle()
        return viewModel
    }

    @Test
    fun oneButtonOpensTheTrimCardsAndBackClosesThem() =
        runComposeUiTest {
            val viewModel = showDesign(SampleDesigns.chairRailWall)

            onNodeWithTag(ADD_BUTTON).performClick()
            waitForIdle()

            onNodeWithTag(LAYER_SHEET).assertDoesNotExist()
            onNodeWithText("Runs").assertExists()
            onNodeWithText("Panels").assertExists()
            onNodeWithContentDescription("Add chair rail").assertIsNotEnabled()
            scrollClearOfTheControls(onNodeWithContentDescription("Add shiplap")).performClick()
            waitForIdle()

            assertEquals(LayerId("shiplap"), viewModel.state.value.selection)
            onNodeWithTag(ADD_TRIM_SHEET).assertDoesNotExist()
            onNodeWithTag(LAYER_SHEET).assertExists()

            onNodeWithTag(ADD_BUTTON).performClick()
            onNodeWithContentDescription(PlatformModalStyle.closeLabel).performClick()
            waitForIdle()
            onNodeWithTag(ADD_TRIM_SHEET).assertDoesNotExist()

            onNodeWithTag(ADD_BUTTON).performClick()
            waitForIdle()
            runOnIdle { back.press() }
            waitForIdle()
            onNodeWithTag(ADD_TRIM_SHEET).assertDoesNotExist()
            onNodeWithTag(LAYER_SHEET).assertExists()
        }

    @Test
    fun theAddMenuSlidesUpFromTheBottomAndBackDown() =
        runComposeUiTest {
            showDesign(SampleDesigns.chairRailWall)
            mainClock.autoAdvance = false

            fun menuTop() = onNodeWithTag(ADD_TRIM_SHEET).fetchSemanticsNode().positionInRoot.y

            onNodeWithTag(ADD_BUTTON).performClick()
            mainClock.advanceTimeBy(SLIDING)
            val rising = menuTop()
            mainClock.advanceTimeBy(SETTLED)
            val settled = menuTop()
            assertTrue(rising > settled)

            onNodeWithContentDescription(PlatformModalStyle.closeLabel).performClick()
            mainClock.advanceTimeBy(SLIDING)
            assertTrue(menuTop() > settled)
            mainClock.advanceTimeBy(SETTLED)
            onNodeWithTag(ADD_TRIM_SHEET).assertDoesNotExist()
        }

    @Test
    fun touchingASettingHighlightsItsGripUntilTheFingerLifts() =
        runComposeUiTest {
            showDesign(SampleDesigns.pictureFrameWall)
            val gap = onNode(hasTestTag(GRIP) and hasContentDescription("Gap between boxes"))
            gap.assertIsNotSelected()

            val row = onNodeWithText("Gap between boxes").performScrollTo()
            row.performTouchInput { down(centerLeft) }
            waitForIdle()

            gap.assertIsSelected()
            onNode(hasTestTag(GRIP) and hasContentDescription("Side margin")).assertIsNotSelected()

            row.performTouchInput { up() }
            waitForIdle()

            gap.assertIsNotSelected()
        }

    private companion object {
        const val SLIDING = 100L
        const val SETTLED = 2_000L
    }
}
