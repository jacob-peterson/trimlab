package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.LayerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BuyListTest {
    private val rail = Material(LayerId("rail"), Part.RUN, Length.inches(3))
    private val base = Material(LayerId("base"), Part.RUN, Length.inches(4, 1, 4))

    private val eightFeet = Length.feetAndInches(8)
    private val twelveFeet = Length.feetAndInches(12)
    private val sixteenFeet = Length.feetAndInches(16)

    private fun cuts(vararg cuts: Cut) = CutList(cuts.toList())

    private fun cut(
        inches: Long,
        quantity: Int = 1,
        material: Material = rail,
    ) = Cut(material, Length.inches(inches), quantity, EndCut.SQUARE)

    @Test
    fun cutsArePackedLongestFirstIntoTheFewestSticks() {
        val buy = cuts(cut(50, quantity = 5)).buyList()

        assertEquals(listOf(Purchase(rail, twelveFeet, 1), Purchase(rail, sixteenFeet, 1)), buy.purchases)
    }

    @Test
    fun eachStickShrinksToTheShortestStockThatHoldsItsCuts() {
        val buy = cuts(cut(60), cut(20)).buyList()

        assertEquals(listOf(Purchase(rail, eightFeet, 1)), buy.purchases)
        assertEquals(listOf(Offcut(rail, Length.inches(15, 6, 8))), buy.leftovers)
    }

    @Test
    fun theKerfBetweenCutsCanPushThemIntoLongerStock() {
        val buy = cuts(cut(48, quantity = 2)).buyList()

        assertEquals(listOf(Purchase(rail, twelveFeet, 1)), buy.purchases)
        assertEquals(listOf(Offcut(rail, Length.inches(47, 6, 8))), buy.leftovers)
    }

    @Test
    fun withNoKerfFourQuartersFillOneStick() {
        val buy = cuts(cut(48, quantity = 4)).buyList(kerf = Length.Zero, wastePercent = 0)

        assertEquals(listOf(Purchase(rail, sixteenFeet, 1)), buy.purchases)
        assertEquals(emptyList(), buy.leftovers)
    }

    @Test
    fun aRunLongerThanTheLongestStockIsSplicedFromFullSticks() {
        val buy = cuts(cut(240)).buyList()

        assertEquals(listOf(Purchase(rail, eightFeet, 1), Purchase(rail, sixteenFeet, 1)), buy.purchases)
        assertEquals(listOf(Offcut(rail, Length.inches(47, 7, 8))), buy.leftovers)
    }

    @Test
    fun spareStockMakesUpTheWasteAllowanceWhenOffcutsDoNot() {
        val buy = cuts(cut(96, quantity = 4)).buyList()

        assertEquals(listOf(Purchase(rail, eightFeet, 5, spare = 1)), buy.purchases)
        assertEquals(emptyList(), buy.leftovers)
    }

    @Test
    fun offcutsThatCoverTheWasteAllowanceNeedNoSpare() {
        assertEquals(listOf(Purchase(rail, eightFeet, 1)), cuts(cut(80)).buyList().purchases)
    }

    @Test
    fun aRunThatUsesAWholeStickComesWithTheShortestSpare() {
        val buy = cuts(cut(144)).buyList()

        assertEquals(listOf(Purchase(rail, eightFeet, 1, spare = 1), Purchase(rail, twelveFeet, 1)), buy.purchases)
    }

    @Test
    fun eachMaterialIsBoughtSeparately() {
        val buy = cuts(cut(50, material = base), cut(50)).buyList()

        assertEquals(listOf(Purchase(base, eightFeet, 1), Purchase(rail, eightFeet, 1)), buy.purchases)
        assertEquals(
            listOf(Offcut(base, Length.inches(45, 7, 8)), Offcut(rail, Length.inches(45, 7, 8))),
            buy.leftovers,
        )
    }

    @Test
    fun anEmptyCutListBuysNothing() {
        assertEquals(BuyList(emptyList(), emptyList()), CutList(emptyList()).buyList())
    }

    @Test
    fun stockMustBeGiven() {
        assertFailsWith<IllegalArgumentException> { cuts(cut(50)).buyList(stock = emptyList()) }
    }
}
