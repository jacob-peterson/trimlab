package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Hint {
    DRAG,
}

interface HintStore {
    fun seen(hint: Hint): Boolean

    fun markSeen(hint: Hint)
}

class InMemoryHints(
    vararg seen: Hint,
) : HintStore {
    private var seen by mutableStateOf(seen.toSet())

    override fun seen(hint: Hint): Boolean = hint in seen

    override fun markSeen(hint: Hint) {
        seen = seen + hint
    }
}

internal class SavedHints(
    private val load: (String) -> Boolean,
    private val save: (String) -> Unit,
) : HintStore {
    private var seen by mutableStateOf(Hint.entries.filter { load(it.key) }.toSet())

    override fun seen(hint: Hint): Boolean = hint in seen

    override fun markSeen(hint: Hint) {
        if (hint in seen) return
        save(hint.key)
        seen = seen + hint
    }
}

private val Hint.key: String get() = "hint.${name.lowercase()}.seen"

@Composable
internal expect fun rememberSavedHints(): HintStore
