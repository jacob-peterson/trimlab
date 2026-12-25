package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.graphics.ImageBitmap
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoPoint
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.ui.resources.Res
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.decodeToImageBitmap

enum class Room(
    val label: String,
    val photographer: String,
    val site: String,
    private val file: String,
    private val corners: PhotoCorners,
    val wall: Wall,
) {
    STUDIO(
        "Bright studio",
        "Andrew Neel",
        "Unsplash",
        "studio",
        PhotoCorners(
            topLeft = PhotoPoint(0.0, 0.0),
            topRight = PhotoPoint(0.7475, 0.0),
            bottomRight = PhotoPoint(0.7465, 0.7273),
            bottomLeft = PhotoPoint(0.0, 0.7273),
        ),
        Wall(Length.feetAndInches(12, 4), Length.feetAndInches(8)),
    ),
    EMPTY(
        "Empty room",
        "Curtis Adams",
        "Pexels",
        "empty",
        PhotoCorners(
            topLeft = PhotoPoint(0.4313, 0.1898),
            topRight = PhotoPoint(0.8813, 0.1078),
            bottomRight = PhotoPoint(0.8797, 0.6508),
            bottomLeft = PhotoPoint(0.4302, 0.5914),
        ),
        Wall(Length.feetAndInches(10, 10), Length.feetAndInches(8)),
    ),
    WARM(
        "Warm corner",
        "mk. s",
        "Unsplash",
        "warm",
        PhotoCorners(
            topLeft = PhotoPoint(0.0, 0.0),
            topRight = PhotoPoint(0.8654, 0.0),
            bottomRight = PhotoPoint(0.8651, 0.8624),
            bottomLeft = PhotoPoint(0.0, 0.8766),
        ),
        Wall(Length.feetAndInches(11, 8), Length.feetAndInches(9)),
    ),
    ARMCHAIR(
        "Reading chair",
        "Virender Singh",
        "Unsplash",
        "armchair",
        PhotoCorners(
            topLeft = PhotoPoint(0.0, 0.0),
            topRight = PhotoPoint(1.0, 0.0),
            bottomRight = PhotoPoint(1.0, 0.7491),
            bottomLeft = PhotoPoint(0.0, 0.7491),
        ),
        Wall(Length.feetAndInches(19), Length.feetAndInches(8)),
    ),
    LIVING(
        "Living room",
        "Alexandra Gorn",
        "Unsplash",
        "living",
        PhotoCorners(
            topLeft = PhotoPoint(0.0, 0.0),
            topRight = PhotoPoint(1.0, 0.0),
            bottomRight = PhotoPoint(1.0, 0.9219),
            bottomLeft = PhotoPoint(0.0, 0.9023),
        ),
        Wall(Length.feetAndInches(16, 5), Length.feetAndInches(10)),
    ),
    ;

    val thumbnail: ImageBitmap by lazy { runBlocking { read("${file}_small.jpg") }.decodeToImageBitmap() }

    suspend fun photo() = WallPhoto(read("$file.jpg"), corners, read("${file}_front.png"))

    private suspend fun read(name: String): ByteArray = Res.readBytes("files/rooms/$name")
}

internal fun WallDesign.wallIn(room: Room): Wall =
    if (isBlank || Room.entries.any { it.wall == wall }) room.wall else wall

internal suspend fun DesignStore.photoOrRoom(saved: SavedDesign): WallPhoto? =
    photo(saved.id)
        ?: if (saved.design.isBlank) null else Room.STUDIO.photo().also { setPhoto(saved.id, it) }

internal val RoomCredits: String =
    "Room photos by " +
        Room.entries
            .groupBy({ it.site }, { it.photographer })
            .map { (site, photographers) -> "${photographers.joinToString()} on $site" }
            .joinToString(" and ") + "."
