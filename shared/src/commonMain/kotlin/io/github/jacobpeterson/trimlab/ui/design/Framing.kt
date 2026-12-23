package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.layout.Rect

private class Framing<T>(
    var subject: Any?,
    var frame: T,
)

@Composable
internal fun <T> rememberFraming(
    subject: Any?,
    still: Boolean,
    shows: (T) -> Boolean,
    frame: () -> T,
): T {
    val framing = remember { Framing(subject, frame()) }
    if (still && (framing.subject != subject || !shows(framing.frame))) {
        framing.subject = subject
        framing.frame = frame()
    }
    return framing.frame
}

internal val EditorState.selectedArea: Rect?
    get() {
        val opening = scene.openings.firstOrNull { it.id == selectedOpening }
        if (opening != null) return opening.rect
        return scene.pieces.filter { it.layer == selection }.map { it.rect }.reduceOrNull { a, b ->
            Rect(minOf(a.left, b.left), minOf(a.bottom, b.bottom), maxOf(a.right, b.right), maxOf(a.top, b.top))
        }
    }
