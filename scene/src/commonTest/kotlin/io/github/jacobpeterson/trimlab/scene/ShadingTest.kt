package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.model.Rgb
import kotlin.test.Test
import kotlin.test.assertEquals

class ShadingTest {
    @Test
    fun zeroPercentKeepsTheColour() {
        assertEquals(Rgb(0x336699), Rgb(0x336699).toward(White, 0))
    }

    @Test
    fun hundredPercentReachesTheTarget() {
        assertEquals(Black, Rgb(0x336699).toward(Black, 100))
    }

    @Test
    fun eachChannelMovesOnItsOwn() {
        assertEquals(Rgb(0x7F4020), Rgb(0x000000).toward(Rgb(0xFF8040), 50))
        assertEquals(Rgb(0x804020), Rgb(0xFF8040).toward(Black, 50))
    }
}
