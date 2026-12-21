package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

interface SavedColorStore {
    val colors: List<PaintColor>

    fun save(
        color: PaintColor,
        replacing: String? = null,
    )

    fun delete(name: String)
}

class SavedColors(
    initial: List<PaintColor> = emptyList(),
    private val write: (String) -> Unit = {},
) : SavedColorStore {
    override var colors by mutableStateOf(initial)
        private set

    override fun save(
        color: PaintColor,
        replacing: String?,
    ) {
        update(listOf(color) + colors.filterNot { it.named(color.name) || (replacing != null && it.named(replacing)) })
    }

    override fun delete(name: String) {
        update(colors.filterNot { it.named(name) })
    }

    private fun update(saved: List<PaintColor>) {
        colors = saved
        write(encodeSavedColors(saved))
    }

    private fun PaintColor.named(other: String) = name.equals(other, ignoreCase = true)
}

private object NoSavedColors : SavedColorStore {
    override val colors: List<PaintColor> = emptyList()

    override fun save(
        color: PaintColor,
        replacing: String?,
    ) = Unit

    override fun delete(name: String) = Unit
}

val LocalSavedColors = staticCompositionLocalOf<SavedColorStore> { NoSavedColors }

fun cleanColorName(typed: String): String = typed.replace('\n', ' ').take(MAX_NAME_LENGTH)

fun encodeSavedColors(colors: List<PaintColor>): String = colors.joinToString("\n") { "${it.rgb.hexText} ${it.name}" }

fun decodeSavedColors(text: String?): List<PaintColor> =
    text.orEmpty().lines().mapNotNull { line ->
        val hex = parseHex(line.substringBefore(' '))
        val name = line.substringAfter(' ', "").trim()
        if (hex == null || name.isEmpty()) null else PaintColor(name, hex)
    }

internal const val SAVED_COLORS_KEY = "colors.saved"
private const val MAX_NAME_LENGTH = 40

@Composable
internal expect fun rememberSavedColors(): SavedColorStore
