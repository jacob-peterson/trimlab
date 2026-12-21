package io.github.jacobpeterson.trimlab.ui.licences

import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LicencesTest : ComposeUiTest() {
    @Test
    fun tapelineShipsUnderTheApacheLicenceWithItsText() =
        runTest {
            val tapeline =
                licences(readLicences())
                    .libraries
                    .filter { it.uniqueId.startsWith("io.github.jacob-peterson:tapeline-") }

            assertEquals(listOf("Tapeline Compose", "Tapeline core"), tapeline.map { it.name }.sorted())
            for (library in tapeline) {
                val licence = library.licenses.single()
                assertEquals("Apache-2.0", licence.spdxId)
                assertTrue(licence.licenseContent.orEmpty().startsWith("Apache License"))
            }
        }

    @Test
    fun everyLibraryHasALicenceText() =
        runTest {
            val libraries = licences(readLicences()).libraries
            assertTrue(libraries.size > 50)
            val missing = libraries.filter { library -> library.licenses.none { !it.licenseContent.isNullOrBlank() } }
            assertEquals(emptyList(), missing.map { it.uniqueId })
        }
}
