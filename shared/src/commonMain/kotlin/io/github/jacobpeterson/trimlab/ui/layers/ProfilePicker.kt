package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.MoldingSpec
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun ProfilePicker(
    layer: TrimLayer,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val spec = layer.spec as? MoldingSpec ?: return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Profile", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Profile.entries.forEach { profile ->
                val selected = profile == spec.profile
                ProfileOption(profile, spec.withProfile(profile).section, selected) {
                    if (!selected) onAction(EditorAction.SetProfile(layer.id, profile))
                }
            }
        }
    }
}

@Composable
private fun ProfileOption(
    profile: Profile,
    section: List<SectionPoint>,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .clip(OptionShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, OptionShape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SideProfile(profile, section, colors.onSurface)
        Text(profile.displayName, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SideProfile(
    profile: Profile,
    section: List<SectionPoint>,
    color: Color,
) {
    Canvas(Modifier.size(SampleWidth, SampleHeight).testTag(profileSampleTag(profile))) {
        val outline = section.sideOutline(size.width, size.height)
        val path =
            Path().apply {
                moveTo(outline.first().x, outline.first().y)
                outline.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
        drawPath(path, color)
    }
}

internal fun List<SectionPoint>.sideOutline(
    width: Float,
    height: Float,
): List<Offset> {
    val outline =
        listOf(Offset(width, 0f)) +
            map {
                Offset(
                    width * (1 - (it.depth / DeepestProfile).toFloat()),
                    height * it.across.toFloat(),
                )
            } +
            Offset(width, height)
    val centring = outline.minOf { it.x } / 2
    return outline.map { it.copy(x = it.x - centring) }
}

private val DeepestProfile: Double =
    Profile.entries.maxOf { profile -> (profile.crossSection + profile.baseboardSection).maxOf { it.depth } }

private val OptionShape = RoundedCornerShape(10.dp)
private val SampleWidth = 28.dp
private val SampleHeight = 48.dp

internal fun profileSampleTag(profile: Profile) = "profile-sample-${profile.name}"

@Preview(widthDp = 400)
@Composable
private fun BaseboardProfilePickerPreview() =
    TrimLabPreview {
        ProfilePicker(
            SampleDesigns.chairRailWall.layer(SampleDesigns.baseboard)!!,
            onAction = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 400)
@Composable
private fun ChairRailProfilePickerPreview() =
    TrimLabPreview {
        ProfilePicker(
            SampleDesigns.chairRailWall.layer(SampleDesigns.chairRail)!!,
            onAction = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
