package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length

val StockLengths: List<Length> = listOf(Length.feetAndInches(8), Length.feetAndInches(12), Length.feetAndInches(16))

val DefaultKerf: Length = Length.inches(0, 1, 8)

const val DEFAULT_WASTE_PERCENT: Int = 10

data class Purchase(
    val material: Material,
    val stock: Length,
    val count: Int,
    val spare: Int = 0,
)

data class Offcut(
    val material: Material,
    val length: Length,
)

data class BuyList(
    val purchases: List<Purchase>,
    val leftovers: List<Offcut>,
)

fun CutList.buyList(
    stock: List<Length> = StockLengths,
    kerf: Length = DefaultKerf,
    wastePercent: Int = DEFAULT_WASTE_PERCENT,
): BuyList {
    require(stock.isNotEmpty() && stock.all { it > Length.Zero }) { "stock lengths must be positive, were $stock" }
    val lengths = stock.sorted()
    val packed = cuts.groupBy { it.material }.map { (material, cuts) -> material to pack(cuts, lengths, kerf) }
    return BuyList(
        purchases = packed.flatMap { (material, sticks) -> sticks.purchases(material, lengths, wastePercent) },
        leftovers =
            packed.flatMap { (material, sticks) ->
                sticks
                    .map { it.leftover }
                    .filter { it > Length.Zero }
                    .sortedDescending()
                    .map { Offcut(material, it) }
            },
    )
}

private class Stick(
    var stock: Length,
    private val kerf: Length,
) {
    val cuts = mutableListOf<Length>()

    val used: Length get() = cuts.fold(Length.Zero, Length::plus) + kerf * maxOf(0, cuts.size - 1)

    val leftover: Length get() = maxOf(Length.Zero, stock - used - kerf)

    fun fits(length: Length): Boolean = used + (if (cuts.isEmpty()) Length.Zero else kerf) + length <= stock
}

private fun pack(
    cuts: List<Cut>,
    lengths: List<Length>,
    kerf: Length,
): List<Stick> {
    val longest = lengths.last()
    val pieces =
        cuts
            .flatMap { cut -> List(cut.quantity) { cut.length } }
            .flatMap { it.splitInto(longest) }
            .sortedDescending()
    val sticks = mutableListOf<Stick>()
    for (piece in pieces) {
        val stick = sticks.firstOrNull { it.fits(piece) } ?: Stick(longest, kerf).also { sticks += it }
        stick.cuts += piece
    }
    sticks.forEach { stick -> stick.stock = lengths.first { stick.used <= it } }
    return sticks
}

private fun Length.splitInto(longest: Length): List<Length> =
    List((ticks / longest.ticks).toInt()) { longest } +
        listOf(Length(ticks % longest.ticks)).filter { it > Length.Zero }

private fun List<Stick>.purchases(
    material: Material,
    lengths: List<Length>,
    wastePercent: Int,
): List<Purchase> {
    val allowance = Length(sumOf { stick -> stick.cuts.sumOf { it.ticks } } * wastePercent / 100)
    var short = allowance - fold(Length.Zero) { slack, stick -> slack + stick.leftover }
    val spares = mutableListOf<Length>()
    while (short > Length.Zero) {
        val spare = lengths.firstOrNull { it >= short } ?: lengths.last()
        spares += spare
        short -= spare
    }
    val used = groupingBy { it.stock }.eachCount()
    val spared = spares.groupingBy { it }.eachCount()
    return (used.keys + spared.keys).sorted().map { stock ->
        val spare = spared[stock] ?: 0
        Purchase(material, stock, (used[stock] ?: 0) + spare, spare)
    }
}
