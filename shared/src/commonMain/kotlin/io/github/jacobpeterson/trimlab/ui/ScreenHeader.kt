package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.theme.glassPane

internal enum class BackStyle { ARROW, GLASS }

internal expect val PlatformBackStyle: BackStyle

@Composable
internal fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backStyle: BackStyle = PlatformBackStyle,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BackButton(onBack, backStyle)
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    style: BackStyle,
) {
    when (style) {
        BackStyle.ARROW -> {
            IconButton(onClick, Modifier.offset(x = -ArrowInset)) { AppIcon(AppIcon.BACK, BACK) }
        }

        BackStyle.GLASS -> {
            IconButton(
                onClick,
                Modifier
                    .padding(end = 12.dp)
                    .size(GlassButtonSize)
                    .clip(CircleShape)
                    .glassPane(CircleShape),
            ) { AppIcon(AppIcon.CHEVRON_BACK, BACK) }
        }
    }
}

internal const val BACK = "Back"
private val ArrowInset = 12.dp
private val GlassButtonSize = 44.dp

@Preview(widthDp = 400)
@Composable
private fun ScreenHeaderPreview() =
    TrimLabPreview {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BackStyle.entries.forEach { ScreenHeader("Cut list", onBack = {}, backStyle = it) }
        }
    }

@Preview
@Composable
private fun BackButtonPreview() =
    TrimLabPreview {
        Row(Modifier.padding(16.dp)) {
            BackStyle.entries.forEach { BackButton(onClick = {}, style = it) }
        }
    }
