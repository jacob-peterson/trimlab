package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

internal class SystemBack {
    private val dispatcher = NavigationEventDispatcher()
    private val input = DirectNavigationEventInput().also(dispatcher::addInput)
    private val owner =
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = dispatcher
        }

    fun press() = input.backCompleted()

    @Composable
    fun Provide(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)
}
