package io.github.jacobpeterson.trimlab.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppTest : ComposeUiTest() {
    @Test
    fun showsTheAppName() = runComposeUiTest {
        setContent { App() }

        onNodeWithText("TrimLab").assertIsDisplayed()
    }
}
