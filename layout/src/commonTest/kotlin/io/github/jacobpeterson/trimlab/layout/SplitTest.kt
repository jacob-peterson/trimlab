package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SplitTest {
    private fun ticks(vararg values: Long) = values.map(::Length)

    @Test
    fun anEvenTotalSplitsIntoEqualParts() {
        assertEquals(ticks(25, 25, 25, 25), Length(100).splitFromCentre(4))
    }

    @Test
    fun leftoverTicksGoToTheMiddlePartsFirst() {
        assertEquals(ticks(20, 21, 20), Length(61).splitFromCentre(3))
        assertEquals(ticks(25, 26, 26, 25), Length(102).splitFromCentre(4))
        assertEquals(ticks(25, 26, 26, 26, 25), Length(128).splitFromCentre(5))
    }

    @Test
    fun aNegativeTotalStillAddsUp() {
        assertEquals(Length(-7), Length(-7).splitFromCentre(3).reduce(Length::plus))
    }

    @Test
    fun partsAlwaysAddUpToTheTotal() {
        for (total in 0L..200L) {
            for (parts in 1..9) assertEquals(Length(total), Length(total).splitFromCentre(parts).reduce(Length::plus))
        }
    }

    @Test
    fun thereMustBeAPart() {
        assertFailsWith<IllegalArgumentException> { Length(10).splitFromCentre(0) }
    }
}
