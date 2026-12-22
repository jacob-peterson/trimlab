package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.jacobpeterson.trimlab.model.Rgb

interface SavedColorStore {
    val colors: List<PaintColor>
    val recent: List<Rgb>

    fun save(
        color: PaintColor,
        replacing: String? = null,
    )

    fun delete(name: String)

    fun use(color: Rgb)
}

class SavedColors(
    initial: List<PaintColor> = emptyList(),
    initialRecent: List<Rgb> = emptyList(),
    private val writeRecent: (String) -> Unit = {},
    private val write: (String) -> Unit = {},
) : SavedColorStore {
    override var colors by mutableStateOf(initial)
        private set

    override var recent by mutableStateOf(initialRecent)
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

    override fun use(color: Rgb) {
        recent = (listOf(color) + (recent - color)).take(MAX_RECENT)
        writeRecent(encodeRecentColors(recent))
    }

    private fun update(saved: List<PaintColor>) {
        colors = saved
        write(encodeSavedColors(saved))
    }

    private fun PaintColor.named(other: String) = name.equals(other, ignoreCase = true)
}

private object NoSavedColors : SavedColorStore {
    override val colors: List<PaintColor> = emptyList()
    override val recent: List<Rgb> = emptyList()

    override fun save(
        color: PaintColor,
        replacing: String?,
    ) = Unit

    override fun delete(name: String) = Unit

    override fun use(color: Rgb) = Unit
}

val LocalSavedColors = staticCompositionLocalOf<SavedColorStore> { NoSavedColors }

fun encodeSavedColors(colors: List<PaintColor>): String = colors.joinToString("\n") { "${it.rgb.hexText} ${it.name}" }

fun decodeSavedColors(text: String?): List<PaintColor> =
    text.orEmpty().lines().mapNotNull { line ->
        val hex = parseHex(line.substringBefore(' '))
        val name = line.substringAfter(' ', "").trim()
        if (hex == null || name.isEmpty()) null else PaintColor(name, hex)
    }

fun encodeRecentColors(colors: List<Rgb>): String = colors.joinToString("\n") { it.hexText }

fun decodeRecentColors(text: String?): List<Rgb> = text.orEmpty().lines().mapNotNull(::parseHex)

internal fun List<PaintColor>.byRecentUse(recent: List<Rgb>): List<PaintColor> =
    sortedBy { paint -> recent.indexOf(paint.rgb).takeIf { it >= 0 } ?: recent.size }

internal fun storedColors(
    read: (String) -> String?,
    write: (String, String) -> Unit,
) = SavedColors(
    initial = decodeSavedColors(read(SAVED_COLORS_KEY)),
    initialRecent = decodeRecentColors(read(RECENT_COLORS_KEY)),
    writeRecent = { write(RECENT_COLORS_KEY, it) },
    write = { write(SAVED_COLORS_KEY, it) },
)

private const val SAVED_COLORS_KEY = "colors.saved"
private const val RECENT_COLORS_KEY = "colors.recent"
private const val MAX_RECENT = 50

@Composable
internal expect fun rememberSavedColors(): SavedColorStore
