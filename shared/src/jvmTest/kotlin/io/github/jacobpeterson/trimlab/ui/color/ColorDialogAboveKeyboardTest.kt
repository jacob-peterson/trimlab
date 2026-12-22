package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ColorDialogAboveKeyboardTest {
    @Test
    fun theHexFieldIsInFullViewWhileTyping() = assertInFullViewWhileTyping(HEX_FIELD, "#123456")

    @Test
    fun theNameFieldIsInFullViewWhileTyping() = assertInFullViewWhileTyping(NAME_FIELD, "Hallway")

    private fun assertInFullViewWhileTyping(
        field: String,
        text: String,
    ) = runDesktopComposeUiTest(PHONE_WIDTH, HEIGHT_ABOVE_KEYBOARD) {
        setContent { TrimLabTheme { ColorPickerDialog(Rgb(0x8A9A7B), onDismiss = {}, onPick = { _, _ -> }) } }

        onNodeWithTag(field).performSemanticsAction(SemanticsActions.RequestFocus)
        onNodeWithTag(field).performTextReplacement(text)
        waitForIdle()

        val node = onNodeWithTag(field).fetchSemanticsNode()
        assertEquals(node.size.height.toFloat(), node.boundsInRoot.height, absoluteTolerance = 1f)
        assertEquals(true, node.size.height >= MIN_FIELD_HEIGHT)
    }

    private companion object {
        const val PHONE_WIDTH = 393
        const val HEIGHT_ABOVE_KEYBOARD = 440
        const val MIN_FIELD_HEIGHT = 56
    }
}
