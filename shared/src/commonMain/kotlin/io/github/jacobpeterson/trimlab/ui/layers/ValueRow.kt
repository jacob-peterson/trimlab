package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun ValueRow(
    name: String,
    value: Length,
    format: MeasurementFormat,
    units: UnitSystem,
    range: ClosedRange<Length>?,
    onEdit: () -> Unit,
    onChange: (Length) -> Unit,
    onScrubStart: () -> Unit,
    onScrub: (Length) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val step = units.nudge
    val haptics = LocalHapticFeedback.current
    val latest by rememberUpdatedState(value)
    val limits by rememberUpdatedState(range)
    val begin by rememberUpdatedState(onScrubStart)
    val move by rememberUpdatedState(onScrub)
    val end by rememberUpdatedState(onScrubEnd)
    var origin by remember { mutableStateOf(value) }
    var travelled by remember { mutableStateOf(0f) }
    var scrubbed by remember { mutableStateOf(value) }
    val lower = range?.let { value.nudged(step, -1).coerceIn(it) }?.takeIf { it != value }
    val higher = range?.let { value.nudged(step, 1).coerceIn(it) }?.takeIf { it != value }
    val noun = name.lowercase()

    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .pointerInput(units) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        origin = latest
                        scrubbed = latest
                        travelled = 0f
                        begin()
                    },
                    onDragEnd = { end() },
                    onDragCancel = { end() },
                ) { change, dx ->
                    change.consume()
                    travelled += dx
                    val bounds = limits ?: return@detectHorizontalDragGestures
                    val next = origin.nudged(step, (travelled / ScrubPerStep.toPx()).toInt()).coerceIn(bounds)
                    if (next == scrubbed) return@detectHorizontalDragGestures
                    scrubTick(scrubbed, next, units.whole, bounds)?.let(haptics::performHapticFeedback)
                    scrubbed = next
                    move(next)
                }
            }.clickable(role = Role.Button, onClickLabel = "Edit $noun", onClick = onEdit),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(
            onClick = { lower?.let(onChange) },
            enabled = lower != null,
            modifier =
                Modifier.semantics {
                    contentDescription =
                        "Decrease $noun"
                },
        ) {
            Text("−", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            value.format(format),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        IconButton(
            onClick = { higher?.let(onChange) },
            enabled = higher != null,
            modifier =
                Modifier.semantics {
                    contentDescription =
                        "Increase $noun"
                },
        ) {
            Text("+", style = MaterialTheme.typography.titleMedium)
        }
    }
}

internal fun <T : Any> Modifier.touching(
    setting: T,
    onTouch: (T?) -> Unit,
): Modifier =
    pointerInput(setting) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onTouch(setting)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                onTouch(null)
            }
        }
    }

internal fun Length.nudged(
    step: Length,
    steps: Int,
): Length {
    if (steps == 0 || step <= Length.Zero) return this
    val below = ticks.floorDiv(step.ticks)
    val base = if (steps > 0 || below * step.ticks == ticks) below else below + 1
    return Length((base + steps) * step.ticks)
}

internal fun scrubTick(
    from: Length,
    to: Length,
    whole: Length,
    range: ClosedRange<Length>,
): HapticFeedbackType? =
    when {
        to == range.start || to == range.endInclusive -> HapticFeedbackType.GestureThresholdActivate

        to > from && to.ticks.floorDiv(
            whole.ticks,
        ) > from.ticks.floorDiv(whole.ticks) -> HapticFeedbackType.SegmentFrequentTick

        to < from && -to.ticks.floorDiv(
            -whole.ticks,
        ) < -from.ticks.floorDiv(-whole.ticks) -> HapticFeedbackType.SegmentFrequentTick

        else -> null
    }

internal val UnitSystem.whole: Length
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> Length.inches(1)
            UnitSystem.METRIC -> Length.millimetres(10)
        }

internal val UnitSystem.nudge: Length
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> Length.inches(0, 1, 8)
            UnitSystem.METRIC -> Length.millimetres(1)
        }

private val ScrubPerStep = 6.dp

@Preview(widthDp = 360)
@Composable
private fun ValueRowPreview() =
    TrimLabPreview {
        val format = MeasurementFormat()
        Column(Modifier.padding(16.dp)) {
            ValueRow(
                "Side margin",
                Length.inches(
                    4,
                ),
                format,
                UnitSystem.IMPERIAL,
                Length.inches(0, 1, 8)..Length.inches(20),
                {
                },
                {},
                {},
                {},
                {},
            )
            ValueRow(
                "Gap between boxes",
                Length.inches(0, 1, 8),
                format,
                UnitSystem.IMPERIAL,
                Length.inches(0, 1, 8)..Length.inches(20),
                {},
                {},
                {},
                {},
                {},
            )
        }
    }
