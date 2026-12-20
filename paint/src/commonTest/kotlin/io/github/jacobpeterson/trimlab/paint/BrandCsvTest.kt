package io.github.jacobpeterson.trimlab.paint

import io.github.jacobpeterson.trimlab.model.Rgb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BrandCsvTest {
    @Test
    fun readsANameCodeAndHexPerRow() {
        val colors = BrandCsv.parse("name,code,hex\nCreamy,SW 7012,#EFE8DB\n\"Warm, Grey\",AB-1,#0a0B0c\n")

        assertEquals(
            listOf(BrandColor("Creamy", "SW 7012", Rgb(0xEFE8DB)), BrandColor("Warm, Grey", "AB-1", Rgb(0x0A0B0C))),
            colors,
        )
    }

    @Test
    fun aDoubledQuoteInsideAQuotedNameIsOneQuote() {
        assertEquals("Say \"Hi\"", BrandCsv.parse("name,code,hex\n\"Say \"\"Hi\"\"\",X1,#000000").single().name)
    }

    @Test
    fun badRowsNameTheirLine() {
        val cases =
            listOf(
                "" to "line 1: the file is empty",
                "code,name,hex" to "line 1: the header must be name,code,hex",
                "name,code,hex\nA,B" to "line 2: expected 3 fields, found 2",
                "name,code,hex\nA,B,#12345" to "line 2: \"#12345\" is not a #RRGGBB colour",
                "name,code,hex\n,B,#123456" to "line 2: the name is empty",
                "name,code,hex\nA,,#123456" to "line 2: the code is empty",
                "name,code,hex\n\"A,B,#123456" to "line 2: a quote is not closed",
            )
        for ((text, message) in cases) {
            assertEquals(message, assertFailsWith<BrandCsvException> { BrandCsv.parse(text) }.message)
        }
    }

    @Test
    fun codesMatchIgnoringCaseAndSpaces() {
        assertEquals(BrandCsv.codeKey("SW 7012"), BrandCsv.codeKey("sw7012"))
    }
}
