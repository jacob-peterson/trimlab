package io.github.jacobpeterson.trimlab.ui.design

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class SingleTask(
    private val scope: CoroutineScope,
) {
    private var running: Job? = null

    fun start(work: suspend () -> Unit) {
        if (running?.isActive != true) running = scope.launch { work() }
    }
}
