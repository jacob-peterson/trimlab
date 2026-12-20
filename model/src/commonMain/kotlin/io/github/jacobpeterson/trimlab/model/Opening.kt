package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import kotlin.jvm.JvmInline

@JvmInline
value class OpeningId(
    val value: String,
)

enum class OpeningKind(
    val defaultWidth: Length,
    val defaultHeight: Length,
    val defaultBottom: Length,
) {
    DOOR(Length.inches(36), Length.inches(80), Length.Zero),
    WINDOW(Length.inches(36), Length.inches(48), Length.inches(36)),
    OUTLET(Length.inches(2, 3, 4), Length.inches(4, 1, 2), Length.inches(12)),
}

data class Opening(
    val id: OpeningId,
    val kind: OpeningKind,
    val left: Length,
    val width: Length = kind.defaultWidth,
    val height: Length = kind.defaultHeight,
    val bottom: Length = kind.defaultBottom,
) {
    val right: Length get() = left + width
    val top: Length get() = bottom + height
}
