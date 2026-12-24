package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.resources.Res
import io.github.jacobpeterson.trimlab.ui.resources.ic_add
import io.github.jacobpeterson.trimlab.ui.resources.ic_back
import io.github.jacobpeterson.trimlab.ui.resources.ic_chevron_back
import io.github.jacobpeterson.trimlab.ui.resources.ic_delete
import io.github.jacobpeterson.trimlab.ui.resources.ic_expand
import io.github.jacobpeterson.trimlab.ui.resources.ic_more
import io.github.jacobpeterson.trimlab.ui.resources.ic_photo
import io.github.jacobpeterson.trimlab.ui.resources.ic_redo
import io.github.jacobpeterson.trimlab.ui.resources.ic_share
import io.github.jacobpeterson.trimlab.ui.resources.ic_undo
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal enum class AppIcon(
    val resource: DrawableResource,
) {
    UNDO(Res.drawable.ic_undo),
    REDO(Res.drawable.ic_redo),
    ADD(Res.drawable.ic_add),
    DELETE(Res.drawable.ic_delete),
    MORE(Res.drawable.ic_more),
    EXPAND(Res.drawable.ic_expand),
    SHARE(Res.drawable.ic_share),
    PHOTO(Res.drawable.ic_photo),
    BACK(Res.drawable.ic_back),
    CHEVRON_BACK(Res.drawable.ic_chevron_back),
}

@Composable
internal fun AppIcon(
    icon: AppIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(painterResource(icon.resource), contentDescription, modifier, tint)
}

@Preview
@Composable
private fun AppIconPreview() =
    TrimLabPreview {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AppIcon.entries.forEach { AppIcon(it, it.name) }
        }
    }
