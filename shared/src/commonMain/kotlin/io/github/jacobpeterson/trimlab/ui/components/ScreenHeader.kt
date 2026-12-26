package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.theme.glassPane

@Composable
internal fun ScreenHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    style: ModalStyle = PlatformModalStyle,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (style == ModalStyle.FULL) {
            IconButton(onClose, Modifier.offset(x = -ArrowInset)) { AppIcon(AppIcon.BACK, style.closeLabel) }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (style == ModalStyle.CARD) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides GlassButtonSize) {
                IconButton(
                    onClose,
                    Modifier
                        .padding(start = 12.dp)
                        .size(GlassButtonSize)
                        .clip(CircleShape)
                        .glassPane(CircleShape),
                ) { AppIcon(AppIcon.CLOSE, style.closeLabel) }
            }
        }
    }
}

private val ArrowInset = 12.dp
private val GlassButtonSize = 44.dp

@Preview(widthDp = 400)
@Composable
private fun ScreenHeaderPreview() =
    TrimLabPreview {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ModalStyle.entries.forEach { ScreenHeader("Cut list", onClose = {}, style = it) }
        }
    }
