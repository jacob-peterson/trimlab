package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun ScrollState.shownFirst(vararg keys: Any?): Modifier {
    val lead = with(LocalDensity.current) { ChipLead.roundToPx() }
    var selectedEnd by remember(*keys) { mutableStateOf<Int?>(null) }
    LaunchedEffect(selectedEnd) { selectedEnd?.let { scrollTo(it + lead - viewportSize) } }
    return Modifier.onPlaced {
        if (selectedEnd == null) selectedEnd = it.positionInParent().x.roundToInt() + it.size.width
    }
}

private val ChipLead = 32.dp
