package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.scrollClearOfTheControls(target: SemanticsNodeInteraction): SemanticsNodeInteraction {
    target.performScrollTo()
    waitForIdle()
    val controls = onAllNodesWithTag(CONTROLS).fetchSemanticsNodes().singleOrNull() ?: return target
    val covered = target.fetchSemanticsNode().boundsInRoot.bottom - controls.boundsInRoot.top
    if (covered > 0) {
        val scrolls = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        onNode(scrolls and hasAnyAncestor(hasTestTag(LAYER_SHEET)))
            .performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> assertTrue(scroll(0f, covered)) }
        waitForIdle()
    }
    return target
}
