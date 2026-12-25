package io.github.jacobpeterson.trimlab.ui.cutlist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.color.PaintColor
import io.github.jacobpeterson.trimlab.ui.color.SavedColorStore
import io.github.jacobpeterson.trimlab.ui.color.SavedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class CutListScreenTest : ComposeUiTest() {
    @Test
    fun theCutListMatchesTheDesign() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.pictureFrameWall))

            assertEquals(
                listOf("Picture frames", "Baseboard", "Chair rail", "Buy", "Paint", "Offcuts"),
                onAllNodes(isHeading()).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text },
            )
            assertEquals(
                listOf(
                    "8 × 2' 7\" | 1 1/4\" molding | 45° miters",
                    "8 × 1' 6 1/4\" | 1 1/4\" molding | 45° miters",
                    "1 × 12' | 4 1/4\" baseboard | Square",
                    "1 × 12' | 3\" chair rail | Square",
                ),
                onAllNodesWithTag(CUT).lines(),
            )
            assertEquals(
                listOf(
                    "1 × 8 ft | 1 1/4\" molding",
                    "2 × 16 ft | 1 1/4\" molding",
                    "1 × 8 ft | 4 1/4\" baseboard | 1 spare",
                    "1 × 12 ft | 4 1/4\" baseboard",
                    "1 × 8 ft | 3\" chair rail | 1 spare",
                    "1 × 12 ft | 3\" chair rail",
                ),
                onAllNodesWithTag(PURCHASE).lines(),
            )
            assertEquals(listOf("6' 5 5/8\", 5 1/4\", 1 1/8\" | 1 1/4\" molding"), onAllNodesWithTag(OFFCUT).lines())
        }

    @Test
    fun paintIsListedBySavedNameOrByHex() =
        runComposeUiTest {
            val design =
                SampleDesigns.pictureFrameWall.copy(
                    lowerWallColor = Rgb(0x2C3A4F),
                    layers =
                        SampleDesigns.pictureFrameWall.layers.map {
                            if (it.id ==
                                SampleDesigns.pictureFrames
                            ) {
                                it.copy(finish = Finish.Painted(Rgb(0x8A9A7B)))
                            } else {
                                it
                            }
                        },
                )
            show(SampleDesigns.state(design), SavedColors(listOf(PaintColor("Hallway", Rgb(0x8A9A7B)))))

            assertEquals(
                listOf(
                    "Greige | Eggshell | Wall",
                    "Navy | Eggshell | Lower wall",
                    "Warm white | Semi-gloss | Baseboard, Chair rail",
                    "Hallway | Semi-gloss | Picture frames",
                ),
                onAllNodesWithTag(PAINT).lines(),
            )
        }

    @Test
    fun woodIsListedApartFromPaint() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.slatsWall))

            assertEquals(listOf("Natural oak | Satin | Vertical slats"), onAllNodesWithTag(WOOD).lines())
            assertEquals(
                listOf("Greige | Eggshell | Wall", "Warm white | Semi-gloss | Baseboard"),
                onAllNodesWithTag(PAINT).lines(),
            )
        }

    @Test
    fun shelvesAreCutFromBoardsOfTheirOwnDepth() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.shelvesWall))

            val lines = onAllNodesWithTag(CUT).lines()
            assertTrue(lines.any { "9 1/4\" × 1 1/2\" floating shelf" in it }, "$lines")
        }

    @Test
    fun builtInsAreCutIntoCasesFramesShelvesAndDoorParts() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.builtInWall))

            val lines = onAllNodesWithTag(CUT).lines()
            val parts =
                listOf("back", "side", "shelf", "stile", "rail").map { "cabinet $it" } +
                    listOf("countertop", "door panel", "door stile", "door rail")
            parts.forEach { part -> assertTrue(lines.any { part in it }, "$part in $lines") }
            assertTrue(lines.none { "pull" in it }, "$lines")
        }

    @Test
    fun aMantelIsCutIntoLegsAHeaderAndAShelfOfItsOwnDepth() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.fireplaceWall))

            val lines = onAllNodesWithTag(CUT).lines()
            listOf(
                "5 1/2\" mantel leg",
                "7 1/4\" mantel header",
                "7 1/4\" × 1 1/2\" mantel shelf",
            ).forEach { piece -> assertTrue(lines.any { piece in it }, "$piece in $lines") }
        }

    @Test
    fun wallpaperIsCountedInRollsEvenOnABareWall() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.emptyWall.copy(wallFinish = WallFinish.LEAVES)))

            assertEquals(listOf("3 rolls | Leaf wallpaper, Greige | Wall"), onAllNodesWithTag(WALLPAPER).lines())
        }

    @Test
    fun brickIsMeasuredByAreaEvenOnABareWall() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.emptyWall.copy(wallFinish = WallFinish.RED_BRICK)))

            assertEquals(listOf("96 sq ft | Red brick | Wall"), onAllNodesWithTag(MASONRY).lines())
        }

    @Test
    fun limewashIsListedWithThePaint() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.chairRailWall.copy(wallFinish = WallFinish.LIMEWASH)))

            assertEquals(
                listOf("Warm white | Semi-gloss | Baseboard, Chair rail", "Greige | Limewash | Wall"),
                onAllNodesWithTag(PAINT).lines(),
            )
        }

    @Test
    fun aColourThatIsNotSavedIsListedByHex() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.chairRailWall.copy(wallColor = Rgb(0x123456))))

            assertEquals("#123456 | Eggshell | Wall", onAllNodesWithTag(PAINT).lines().first())
        }

    @Test
    fun casingIsListedWithItsMiters() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.casingWall))

            assertEquals(
                listOf(
                    "2 × 6' 10 1/4\" | 2 1/4\" casing | 45° miter, square",
                    "3 × 3' 4 1/2\" | 2 1/4\" casing | 45° miters",
                    "2 × 4' 4 1/2\" | 2 1/4\" casing | 45° miters",
                ),
                onAllNodesWithTag(CUT).lines().filter { "casing" in it },
            )
        }

    @Test
    fun anEmptyWallHasNothingToCut() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.emptyWall))

            onNodeWithText("Add trim to see what to cut").assertExists()
            onAllNodesWithTag(PURCHASE).assertCountEquals(0)
        }

    private fun Ui.show(
        state: EditorState,
        saved: SavedColorStore = SavedColors(),
    ) {
        setContent {
            CompositionLocalProvider(LocalSavedColors provides saved) {
                CutListScreen(
                    state,
                    onClose = {},
                    wallHeight = 160.dp,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                )
            }
        }
        waitForIdle()
    }

    private fun SemanticsNodeInteractionCollection.lines(): List<String> =
        fetchSemanticsNodes().map { node ->
            node.config[SemanticsProperties.Text]
                .map { it.text }
                .filter { it.isNotEmpty() }
                .joinToString(" | ")
        }
}
