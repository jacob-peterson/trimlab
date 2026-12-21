package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class WallSetupKeyboardTest : ComposeUiTest() {
    private val requests = mutableListOf<PlatformTextInputMethodRequest>()

    @Test
    fun tappingAWallSideLeavesThePhoneKeyboardDown() =
        runComposeUiTest {
            show()

            onNodeWithTag(WIDTH_FIELD).performClick()
            waitForIdle()

            assertEquals(0, requests.size)
        }

    @Test
    fun tappingAnOrdinaryFieldStillAsksForThePhoneKeyboard() =
        runComposeUiTest {
            show()

            onNodeWithTag(PLAIN_FIELD).performClick()
            waitForIdle()

            assertEquals(1, requests.size)
        }

    private fun Ui.show() {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            InterceptPlatformTextInput({ request, _ ->
                requests += request
                awaitCancellation()
            }) {
                Column {
                    BasicTextField(rememberTextFieldState(), Modifier.testTag(PLAIN_FIELD))
                    WallSetupScreen(
                        state,
                        viewModel::onAction,
                        onClose = {},
                        wallHeight = 240.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        waitForIdle()
    }

    private companion object {
        const val PLAIN_FIELD = "plain"
    }
}
