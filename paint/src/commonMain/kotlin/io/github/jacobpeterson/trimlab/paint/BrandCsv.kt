package io.github.jacobpeterson.trimlab.paint

import io.github.jacobpeterson.trimlab.model.Rgb

data class BrandColor(
    val name: String,
    val code: String,
    val color: Rgb,
)

class BrandCsvException(
    line: Int,
    problem: String,
) : IllegalArgumentException("line $line: $problem")

object BrandCsv {
    const val HEADER = "name,code,hex"

    fun parse(text: String): List<BrandColor> {
        val lines = text.lines().withIndex().filter { it.value.isNotBlank() }
        val header = lines.firstOrNull() ?: throw BrandCsvException(1, "the file is empty")
        if (header.value.trim() != HEADER) throw BrandCsvException(header.index + 1, "the header must be $HEADER")
        return lines.drop(1).map { (index, line) -> row(index + 1, line) }
    }

    fun codeKey(code: String): String = code.filterNot { it.isWhitespace() }.uppercase()

    private fun row(
        line: Int,
        text: String,
    ): BrandColor {
        val fields = fields(line, text).map { it.trim() }
        val problem =
            when {
                fields.size != FIELDS -> "expected $FIELDS fields, found ${fields.size}"
                fields[0].isEmpty() -> "the name is empty"
                fields[1].isEmpty() -> "the code is empty"
                !HexColor.matches(fields[2]) -> "\"${fields[2]}\" is not a #RRGGBB colour"
                else -> null
            }
        if (problem != null) throw BrandCsvException(line, problem)
        val (name, code, hex) = fields
        return BrandColor(name, code, Rgb(hex.drop(1).toInt(HEX_RADIX)))
    }

    private fun fields(
        line: Int,
        text: String,
    ): List<String> {
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> field.append('"').also { i++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> fields += field.toString().also { field.clear() }
                else -> field.append(c)
            }
            i++
        }
        if (quoted) throw BrandCsvException(line, "a quote is not closed")
        return fields + field.toString()
    }

    private val HexColor = Regex("#[0-9A-Fa-f]{6}")
    private const val HEX_RADIX = 16
    private const val FIELDS = 3
}
