package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.color.SavedColorStore
import io.github.jacobpeterson.trimlab.ui.color.SavedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class TrimPickerTest : ComposeUiTest() {
    @Test
    fun addingAChairRailPutsItAtAThirdOfTheWallAndSelectsIt() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.emptyWall)

            onNodeWithContentDescription("Add chair rail").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            assertEquals(LayerId("chair-rail"), state.selection)
            assertEquals(
                Length.feetAndInches(2, 8),
                (
                    state.design.layers
                        .single()
                        .spec as ChairRail
                ).centerHeight,
            )
            assertTrue(state.canUndo)
        }

    @Test
    fun addingPictureFramesPutsBoxesBelowTheChairRail() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.chairRailWall)

            onNodeWithContentDescription("Add picture frames").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            val rail =
                state.scene.pieces
                    .single { it.layer == SampleDesigns.chairRail }
                    .rect
            val boxes = state.scene.pieces.filter { it.layer == LayerId("picture-frame") }
            assertEquals(LayerId("picture-frame"), state.selection)
            assertEquals(4, boxes.size)
            assertTrue(boxes.all { it.rect.top < rail.bottom })
        }

    @Test
    fun addingBoardAndBattenPutsBattensAtBothEndsBelowTheChairRail() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.chairRailWall)

            onNodeWithContentDescription("Add board and batten").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            val rail =
                state.scene.pieces
                    .single { it.layer == SampleDesigns.chairRail }
                    .rect
            val pieces = state.scene.pieces.filter { it.layer == LayerId("board-and-batten") }
            assertEquals(LayerId("board-and-batten"), state.selection)
            assertEquals(Length.Zero, pieces.minOf { it.rect.left })
            assertEquals(state.design.wall.width, pieces.maxOf { it.rect.right })
            assertEquals(rail.bottom, pieces.maxOf { it.rect.top })
        }

    @Test
    fun addingShiplapRunsBoardsFromTheBaseboardToTheCeiling() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.chairRailWall)

            onNodeWithContentDescription("Add shiplap").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            val baseboard =
                state.scene.pieces
                    .single { it.layer == SampleDesigns.baseboard }
                    .rect
            val boards = state.scene.pieces.filter { it.layer == LayerId("shiplap") }
            assertEquals(LayerId("shiplap"), state.selection)
            assertEquals(baseboard.top, boards.minOf { it.rect.bottom })
            assertEquals(state.design.wall.height, boards.maxOf { it.rect.top })
            assertEquals(
                state.scene.pieces
                    .last()
                    .layer,
                SampleDesigns.chairRail,
            )
        }

    @Test
    fun addingBeadBoardPutsBoardsUnderACapBelowTheChairRail() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.chairRailWall)

            onNodeWithContentDescription("Add bead board").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            val rail =
                state.scene.pieces
                    .single { it.layer == SampleDesigns.chairRail }
                    .rect
            val baseboard =
                state.scene.pieces
                    .single { it.layer == SampleDesigns.baseboard }
                    .rect
            val pieces = state.scene.pieces.filter { it.layer == LayerId("bead-board") }
            assertEquals(LayerId("bead-board"), state.selection)
            assertEquals(baseboard.top, pieces.minOf { it.rect.bottom })
            assertEquals(rail.bottom, pieces.maxOf { it.rect.top })
            assertEquals(state.design.wall.width, pieces.maxOf { it.rect.right })
            assertTrue(state.cutList.cuts.any { it.material.layer == LayerId("bead-board") })
        }

    @Test
    fun aKindAlreadyOnTheWallCannotBeAddedAgain() =
        runComposeUiTest {
            showPicker(
                SampleDesigns.chairRailWall.copy(
                    layers =
                        SampleDesigns.chairRailWall.layers.filter {
                            it.spec.kind ==
                                TrimKind.BASEBOARD
                        },
                ),
            )

            onNodeWithContentDescription("Add baseboard").assertIsNotEnabled()
            onNodeWithContentDescription("Add chair rail").assertIsEnabled()
        }

    @Test
    fun addingADoorPutsItOnTheFloorInTheMiddleAndCasingGoesAroundIt() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.chairRailWall)

            onNodeWithContentDescription("Add door").performScrollTo().performClick()
            waitForIdle()
            onNodeWithContentDescription("Add casing").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            assertEquals(
                listOf(Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(54))),
                state.design.openings,
            )
            assertEquals(3, state.scene.pieces.count { it.layer == LayerId("casing") })
            assertTrue(state.scene.handles.any { it.id == HandleId.OpeningPosition(OpeningId("door")) })
        }

    @Test
    fun aSecondWindowGoesWhereItMissesTheFirst() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.emptyWall)

            repeat(2) {
                onNodeWithContentDescription("Add window").performScrollTo().performClick()
                waitForIdle()
            }

            assertEquals(
                listOf(Length.inches(54) to "window", Length.inches(12) to "window-2"),
                viewModel.state.value.design.openings
                    .map { it.left to it.id.value },
            )
        }

    @Test
    fun newTrimDoorsAndWindowsStartInTheMostRecentColorButOutletsDoNot() =
        runComposeUiTest {
            val navy = Rgb(0x2C3A4F)
            val colors = SavedColors(initialRecent = listOf(navy, Rgb(0xB7C4A8)))
            val viewModel = showPicker(SampleDesigns.emptyWall, colors)

            for (name in listOf("chair rail", "door", "window", "outlet")) {
                onNodeWithContentDescription("Add $name").performScrollTo().performClick()
                waitForIdle()
            }

            val design = viewModel.state.value.design
            assertEquals(listOf(navy), design.layers.map { it.color })
            assertEquals(
                mapOf(
                    OpeningKind.DOOR to navy,
                    OpeningKind.WINDOW to navy,
                    OpeningKind.OUTLET to OpeningKind.OUTLET.defaultColor,
                ),
                design.openings.associate { it.kind to it.color },
            )
        }

    @Test
    fun newSlatsStartInOakWhateverColorWasUsedLast() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.emptyWall, SavedColors(initialRecent = listOf(Rgb(0x2C3A4F))))

            onNodeWithContentDescription("Add vertical slats").performScrollTo().performClick()
            waitForIdle()

            assertEquals(
                Wood.NATURAL_OAK,
                viewModel.state.value.design.layers
                    .single()
                    .finish,
            )
        }

    @Test
    fun beforeAnyColorIsPickedNewThingsStartInTheirOwnDefaults() =
        runComposeUiTest {
            val viewModel = showPicker(SampleDesigns.emptyWall)

            for (name in listOf("chair rail", "door")) {
                onNodeWithContentDescription("Add $name").performScrollTo().performClick()
                waitForIdle()
            }

            val design = viewModel.state.value.design
            assertEquals(TrimLayer.DefaultColor, design.layers.single().color)
            assertEquals(OpeningKind.DOOR.defaultColor, design.openings.single().color)
        }

    private fun Ui.showPicker(
        design: WallDesign,
        colors: SavedColorStore = SavedColors(),
    ): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalSavedColors provides colors) {
                TrimPicker(state, viewModel::onAction, Modifier.verticalScroll(rememberScrollState()))
            }
        }
        waitForIdle()
        return viewModel
    }
}
