package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.SceneElement.Bevel
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label
import kotlin.test.Test
import kotlin.test.assertEquals

class SceneTest {
    private val rect = Rect(Length.Zero, Length.inches(30), Length.inches(100), Length.inches(34))
    private val bevel = Bevel(rect, Length.inches(1), light = Rgb(0xFFFFFF), mid = Rgb(0x888888), dark = Rgb(0x000000))

    @Test
    fun bevelBandsStackToFillTheRect() {
        assertEquals(rect.copy(bottom = Length.inches(33)), bevel.lightBand)
        assertEquals(rect.copy(bottom = Length.inches(31), top = Length.inches(33)), bevel.midBand)
        assertEquals(rect.copy(top = Length.inches(31)), bevel.darkBand)
        assertEquals(
            rect.height,
            bevel.lightBand.height + bevel.midBand.height + bevel.darkBand.height,
        )
    }

    @Test
    fun labelsEndValueAwayAlongTheirAxis() {
        val start = Point(Length.inches(2), Length.inches(3))

        assertEquals(Point(Length.inches(12), Length.inches(3)), Label(start, Axis.HORIZONTAL, Length.inches(10)).end)
        assertEquals(Point(Length.inches(2), Length.inches(13)), Label(start, Axis.VERTICAL, Length.inches(10)).end)
    }
}
