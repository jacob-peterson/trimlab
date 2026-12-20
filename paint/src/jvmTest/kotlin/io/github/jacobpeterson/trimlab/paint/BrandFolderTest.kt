package io.github.jacobpeterson.trimlab.paint

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrandFolderTest {
    private val folder = File("brands")

    private val brandFiles: List<File>
        get() = folder.listFiles { file -> file.extension == "csv" }.orEmpty().sortedBy { it.name }

    @Test
    fun theFolderHoldsOnlyBrandFilesAndItsReadme() {
        assertTrue(folder.isDirectory, "no brand folder at ${folder.absolutePath}")
        assertEquals(
            emptyList(),
            folder
                .listFiles()
                .orEmpty()
                .map { it.name }
                .filterNot { it == "README.md" || it.endsWith(".csv") },
        )
    }

    @Test
    fun everyBrandFileParses() {
        for (file in brandFiles) {
            val colors = runCatching { BrandCsv.parse(file.readText()) }
            assertTrue(colors.isSuccess, "${file.name}: ${colors.exceptionOrNull()?.message}")
            assertTrue(colors.getOrThrow().isNotEmpty(), "${file.name} has no colours")
        }
    }

    @Test
    fun noBrandFileRepeatsACode() {
        for (file in brandFiles) {
            val repeated =
                BrandCsv
                    .parse(file.readText())
                    .groupBy { BrandCsv.codeKey(it.code) }
                    .filterValues { it.size > 1 }
                    .values
                    .map { same -> same.joinToString(" and ") { "${it.name} (${it.code})" } }
            assertEquals(emptyList(), repeated, "${file.name} repeats codes")
        }
    }
}
