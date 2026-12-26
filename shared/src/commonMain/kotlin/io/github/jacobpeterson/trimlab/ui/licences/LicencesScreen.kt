package io.github.jacobpeterson.trimlab.ui.licences

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.style.m3VariantColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.style.LicenseHueResolver
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import io.github.jacobpeterson.trimlab.ui.components.ScreenHeader
import io.github.jacobpeterson.trimlab.ui.components.bottomInset
import io.github.jacobpeterson.trimlab.ui.photo.RoomCredits
import io.github.jacobpeterson.trimlab.ui.resources.Res
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Composable
fun LicencesScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val libraries by produceLibraries { readLicences() }
    LicencesScreen(libraries, onClose, modifier, contentPadding)
}

@Composable
internal fun LicencesScreen(
    libraries: Libs?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val sides = Modifier.padding(contentPadding)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader("Open-source licences", onClose = onClose, modifier = sides)
        Text(
            "TrimLab is built with these libraries. Tap one to read its licence.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = sides,
        )
        Text(
            RoomCredits,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = sides,
        )
        LibrariesContainer(
            libraries = libraries,
            modifier = Modifier.fillMaxWidth().weight(1f).testTag(LICENCES),
            contentPadding = PaddingValues(bottom = bottomInset),
            detailMode = LibraryDetailMode.Sheet,
            variantColors =
                LibraryDefaults.m3VariantColors(
                    rowBackground = Color.Transparent,
                    licenseHueResolver = LicenseHueResolver.None,
                    licenseBadgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                    licenseBadgeContent = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
        )
    }
}

@OptIn(ExperimentalResourceApi::class)
internal suspend fun readLicences(): String = Res.readBytes(LICENCES_FILE).decodeToString()

internal fun licences(json: String): Libs = Libs.Builder().withJson(json).build()

internal const val LICENCES = "licences"
private const val LICENCES_FILE = "files/aboutlibraries.json"

@Preview(widthDp = 400, heightDp = 820)
@Composable
private fun LicencesScreenPreview() =
    TrimLabPreview {
        LicencesScreen(
            libraries = licences(PreviewLicences),
            onClose = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

private val PreviewLicences =
    """
    {
      "libraries": [
        {
          "uniqueId": "io.github.jacob-peterson:tapeline-core",
          "artifactVersion": "0.1.0",
          "name": "Tapeline core",
          "developers": [{ "name": "Jacob Peterson" }],
          "licenses": ["Apache-2.0"]
        },
        {
          "uniqueId": "org.jetbrains.kotlin:kotlin-stdlib",
          "artifactVersion": "2.5.0",
          "name": "Kotlin Stdlib",
          "developers": [{ "name": "Kotlin Team" }],
          "licenses": ["Apache-2.0"]
        }
      ],
      "licenses": {
        "Apache-2.0": {
          "name": "Apache License 2.0",
          "url": "https://spdx.org/licenses/Apache-2.0.html",
          "spdxId": "Apache-2.0",
          "hash": "Apache-2.0",
          "content": "Apache License\nVersion 2.0, January 2004"
        }
      }
    }
    """.trimIndent()
