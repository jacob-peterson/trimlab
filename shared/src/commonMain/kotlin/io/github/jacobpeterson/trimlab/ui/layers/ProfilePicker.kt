package io.github.jacobpeterson.trimlab.ui.layers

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.MoldingSpec
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun ProfilePicker(
    layer: TrimLayer,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val spec = layer.spec as? MoldingSpec ?: return
    val scroll = rememberScrollState()
    val shownFirst = scroll.shownFirst(layer.id)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Profile", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(scroll).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            spec.mostCommonProfiles.forEach { profile ->
                val selected = profile == spec.profile
                ProfileOption(profile, spec.iconFor(profile), selected, if (selected) shownFirst else Modifier) {
                    if (!selected) onAction(EditorAction.SetSpec(layer.id, spec.withProfile(profile)))
                }
            }
        }
    }
}

@Composable
private fun ProfileOption(
    profile: Profile,
    icon: DrawableResource,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(OptionShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, OptionShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(IconSize).testTag(profileSampleTag(profile)),
            tint = colors.onSurface,
        )
        Text(profile.displayName, style = MaterialTheme.typography.bodySmall)
    }
}

private val OptionShape = RoundedCornerShape(10.dp)
private val IconSize = 48.dp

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

@Preview(widthDp = 400)
@Composable
private fun CasingProfilePickerPreview() =
    TrimLabPreview {
        ProfilePicker(
            SampleDesigns.casingWall.layer(SampleDesigns.casing)!!,
            onAction = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 400)
@Composable
private fun CrownProfilePickerPreview() =
    TrimLabPreview {
        ProfilePicker(
            TrimLayer(LayerId("crown"), Crown.forWall(SampleDesigns.chairRailWall.wall), TrimLayer.DefaultColor),
            onAction = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
