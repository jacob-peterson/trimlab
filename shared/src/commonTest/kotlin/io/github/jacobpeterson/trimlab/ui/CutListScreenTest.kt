package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class CutListScreenTest : ComposeUiTest() {
    @Test
    fun theCutListMatchesTheDesign() =
        runComposeUiTest {
            show(SampleDesigns.state(SampleDesigns.pictureFrameWall))

            assertEquals(
                listOf("Picture frames", "Baseboard", "Chair rail", "Buy", "Offcuts"),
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

    private fun Ui.show(state: EditorState) {
        setContent {
            CutListScreen(
                state,
                onClose = {},
                wallHeight = 160.dp,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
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
