package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.OnWallColors
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun ValuePill(
    text: String,
    description: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    val tappable =
        if (onClick == null) {
            Modifier.semantics { contentDescription = "$description $text" }
        } else {
            Modifier
                .clickable(role = Role.Button, onClickLabel = "Type ${description.lowercase()}", onClick = onClick)
                .semantics { contentDescription = "$description $text" }
        }
    val viewConfiguration = LocalViewConfiguration.current
    CompositionLocalProvider(LocalViewConfiguration provides viewConfiguration.withoutTouchTargetGrowth()) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = OnWallColors.onSurface,
            maxLines = 1,
            modifier =
                modifier
                    .testTag(VALUE_PILL)
                    .background(OnWallColors.surface, shape)
                    .border(1.dp, OnWallColors.edge, shape)
                    .then(tappable)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

private fun ViewConfiguration.withoutTouchTargetGrowth(): ViewConfiguration =
    object : ViewConfiguration by this {
        override val minimumTouchTargetSize: DpSize get() = DpSize.Zero
    }

internal const val VALUE_PILL = "value-pill"

@Preview
@Composable
private fun ValuePillPreview() =
    TrimLabPreview {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ValuePill("4\"", "Side margin", onClick = {})
            ValuePill("4 boxes", "Box count", onClick = null)
        }
    }
