package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppIconTest : ComposeUiTest() {
    @Test
    fun everyIconLoadsFromItsVectorResource() =
        runComposeUiTest {
            setContent {
                AppIcon.entries.forEach { AppIcon(it, it.name) }
            }

            AppIcon.entries.forEach { onNodeWithContentDescription(it.name).assertIsDisplayed() }
        }
}
