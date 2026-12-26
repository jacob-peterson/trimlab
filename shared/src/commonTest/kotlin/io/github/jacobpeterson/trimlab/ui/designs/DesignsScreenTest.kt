package io.github.jacobpeterson.trimlab.ui.designs

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.data.UnreadableDesign
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DesignsScreenTest : ComposeUiTest() {
    @Test
    fun everyCardIsTheSameSize() =
        runComposeUiTest {
            val longWall = Wall(Length.inches(386, 3, 4), Length.feetAndInches(8))
            val designs =
                listOf(
                    SavedDesign(1, "Hallway", SampleDesigns.chairRailWall),
                    SavedDesign(2, "Bedroom", SampleDesigns.emptyWall),
                    SavedDesign(3, "The wall with the doorway at the end", SampleDesigns.emptyWall),
                    SavedDesign(4, "Kitchen", SampleDesigns.emptyWall.copy(wall = longWall)),
                )
            setContent {
                DesignsScreen(
                    designs,
                    open = 1,
                    onOpen = {},
                    onNew = {},
                    onDelete = {},
                    onClose = {},
                    modifier = Modifier.requiredSize(360.dp, 900.dp),
                )
            }

            val sizes =
                designs.map { onNode(hasText(it.name) and hasClickAction()).fetchSemanticsNode().size }

            assertEquals(1, sizes.toSet().size, "$sizes")
        }

    @Test
    fun anUnreadableDesignIsShownAndCanOnlyBeDeleted() =
        runComposeUiTest {
            val deleted = mutableListOf<Long>()
            setContent {
                DesignsScreen(
                    listOf(UnreadableDesign(7, "From the future")),
                    open = 1,
                    onOpen = {},
                    onNew = {},
                    onDelete = { deleted += it },
                    onClose = {},
                    modifier = Modifier.requiredSize(360.dp, 900.dp),
                )
            }

            onNode(hasText("From the future") and hasClickAction()).assertDoesNotExist()
            onNodeWithContentDescription("Delete From the future").performClick()
            onNodeWithText("Delete").performClick()

            assertEquals(listOf(7L), deleted)
        }
}
