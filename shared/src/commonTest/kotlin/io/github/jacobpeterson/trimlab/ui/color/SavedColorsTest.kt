package io.github.jacobpeterson.trimlab.ui.color

import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.ui.format.cleanName
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedColorsTest {
    private val hallway = PaintColor("Hallway", Rgb(0x8A9A7B))
    private val door = PaintColor("Front door", Rgb(0x7A2E2E))

    @Test
    fun theNewestSaveComesFirstAndIsWrittenOut() {
        var written = ""
        val saved = SavedColors { written = it }

        saved.save(hallway)
        saved.save(door)

        assertEquals(listOf(door, hallway), saved.colors)
        assertEquals("#7A2E2E Front door\n#8A9A7B Hallway", written)
        assertEquals(saved.colors, decodeSavedColors(written))
    }

    @Test
    fun savingUnderATakenNameReplacesItWhateverTheCase() {
        val saved = SavedColors(listOf(hallway, door))

        saved.save(PaintColor("HALLWAY", Rgb(0x123456)))

        assertEquals(listOf(PaintColor("HALLWAY", Rgb(0x123456)), door), saved.colors)
    }

    @Test
    fun renamingReplacesTheOldName() {
        val saved = SavedColors(listOf(hallway, door))

        saved.save(PaintColor("Landing", hallway.rgb), replacing = "Hallway")

        assertEquals(listOf(PaintColor("Landing", hallway.rgb), door), saved.colors)
    }

    @Test
    fun deletingRemovesOnlyThatName() {
        var written: String? = null
        val saved = SavedColors(listOf(hallway, door)) { written = it }

        saved.delete("hallway")

        assertEquals(listOf(door), saved.colors)
        assertEquals("#7A2E2E Front door", written)
    }

    @Test
    fun linesThatDoNotReadAsAColorAreSkipped() {
        assertEquals(
            listOf(hallway, PaintColor("Two  spaces", Rgb(0x010203))),
            decodeSavedColors("#8A9A7B Hallway\n\n#XYZ Bad\n#123456\n#010203 Two  spaces \nnonsense"),
        )
        assertEquals(emptyList(), decodeSavedColors(null))
    }

    @Test
    fun usedColorsAreKeptNewestFirstAndSurviveAReopen() {
        val stored = mutableMapOf<String, String>()
        val open = { storedColors(read = { stored[it] }, write = { key, text -> stored[key] = text }) }

        with(open()) {
            save(hallway)
            use(hallway.rgb)
            use(door.rgb)
            use(hallway.rgb)
        }

        assertEquals(listOf(hallway.rgb, door.rgb), open().recent)
        assertEquals(listOf(hallway), open().colors)
    }

    @Test
    fun colorsNeverUsedKeepTheirOrderAfterTheUsedOnes() {
        val cream = PaintColor("Cream", Rgb(0xF3E9D2))

        assertEquals(listOf(cream, hallway, door), listOf(hallway, door, cream).byRecentUse(listOf(cream.rgb)))
    }

    @Test
    fun namesStayOnOneLineAndShort() {
        assertEquals("a b", cleanName("a\nb"))
        assertEquals(40, cleanName("x".repeat(60)).length)
    }
}
