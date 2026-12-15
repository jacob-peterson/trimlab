package io.github.jacobpeterson.trimlab.editor

import androidx.lifecycle.ViewModel
import io.github.jacobpeterson.trimlab.model.WallDesign

/** Holds the [editor] for a screen, so the design and its undo history outlive configuration changes on Android. */
class WallEditorViewModel(initial: WallDesign) : ViewModel() {
    val editor = WallEditor(initial)
}
