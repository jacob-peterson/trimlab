package io.github.jacobpeterson.trimlab.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class StoredNamesTest {
    @Test
    fun unitSystemNamesStayAsSaved() =
        assertReads(
            UnitSystemNames,
            "IMPERIAL",
            "METRIC",
        )

    @Test
    fun sheenNamesStayAsSaved() =
        assertReads(
            SheenNames,
            "FLAT",
            "EGGSHELL",
            "SATIN",
            "SEMI_GLOSS",
        )

    @Test
    fun photoLightNamesStayAsSaved() =
        assertReads(
            PhotoLightNames,
            "AUTO",
            "LEFT",
            "ABOVE",
            "RIGHT",
        )

    @Test
    fun wallFinishNamesStayAsSaved() =
        assertReads(
            WallFinishNames,
            "PAINT",
            "LIMEWASH",
            "STRIPES",
            "TRELLIS",
            "LEAVES",
            "GRASSCLOTH",
            "HERRINGBONE",
            "SCALLOPS",
            "POLKA_DOTS",
            "FLORAL",
            "DAMASK",
            "PALM",
            "PAINTED_BRICK",
            "WHITEWASHED_BRICK",
            "RED_BRICK",
            "STACKED_STONE",
            "FIELDSTONE",
            "LIMESTONE",
        )

    @Test
    fun woodNamesStayAsSaved() =
        assertReads(
            WoodNames,
            "NATURAL_OAK",
            "WALNUT",
            "BLACK_STAINED",
        )

    @Test
    fun openingKindNamesStayAsSaved() =
        assertReads(
            OpeningKindNames,
            "DOOR",
            "DOORWAY",
            "WINDOW",
            "FIREPLACE",
            "OUTLET",
        )

    @Test
    fun profileNamesStayAsSaved() =
        assertReads(
            ProfileNames,
            "COLONIAL",
            "CRAFTSMAN",
            "FLAT",
            "ROUNDED",
            "BEVELED",
            "COVE",
        )

    @Test
    fun regionNamesStayAsSaved() =
        assertReads(
            RegionNames,
            "BELOW_RAIL",
            "ABOVE_RAIL",
            "FULL_HEIGHT",
        )

    @Test
    fun balanceNamesStayAsSaved() =
        assertReads(
            BalanceNames,
            "TOP",
            "BOTTOM",
            "SPLIT",
        )

    @Test
    fun mantelStyleNamesStayAsSaved() =
        assertReads(
            MantelStyleNames,
            "SURROUND",
            "BEAM",
        )

    @Test
    fun builtInStyleNamesStayAsSaved() =
        assertReads(
            BuiltInStyleNames,
            "SHELVES_OVER_CABINETS",
            "CABINETS",
            "BOOKCASE",
        )

    @Test
    fun shelfContentsNamesStayAsSaved() =
        assertReads(
            ShelfContentsNames,
            "EMPTY",
            "BOOKS",
            "STYLED",
        )

    @Test
    fun speakerStyleNamesStayAsSaved() =
        assertReads(
            SpeakerStyleNames,
            "SOUNDBAR",
            "BOOKSHELF",
            "TOWERS",
        )

    @Test
    fun artPictureNamesStayAsSaved() =
        assertReads(
            HungLookNames,
            "ABSTRACT",
            "LANDSCAPE",
            "BOTANICAL",
            "LINES",
            "ARCHED_MIRROR",
            "ROUND_MIRROR",
            "RECTANGLE_MIRROR",
        )

    @Test
    fun artArrangementNamesStayAsSaved() =
        assertReads(
            ArtArrangementNames,
            "SINGLE",
            "PAIR",
            "TRIO",
            "GRID",
        )

    @Test
    fun sconceStyleNamesStayAsSaved() =
        assertReads(
            SconceStyleNames,
            "SHADED",
            "GLOBE",
            "LINEAR",
            "DOME",
        )

    @Test
    fun vaseStyleNamesStayAsSaved() =
        assertReads(
            VaseStyleNames,
            "ROUND",
            "URN",
            "BOTTLE",
            "CYLINDER",
        )

    @Test
    fun vaseStemsNamesStayAsSaved() =
        assertReads(
            VaseStemsNames,
            "NONE",
            "BRANCHES",
            "OLIVE",
            "PAMPAS",
        )

    private fun <T> assertReads(
        names: StoredNames<T>,
        vararg saved: String,
    ) {
        val list = ListSerializer(names)
        val text = saved.joinToString(",", "[", "]") { "\"$it\"" }

        val read = Json.decodeFromString(list, text)

        assertEquals(saved.size, read.distinct().size)
        assertEquals(text, Json.encodeToString(list, read))
    }
}
