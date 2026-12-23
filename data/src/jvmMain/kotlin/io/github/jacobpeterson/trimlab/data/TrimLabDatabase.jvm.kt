package io.github.jacobpeterson.trimlab.data

import androidx.room3.Room
import java.io.File

val trimLabDesigns: DesignStore by lazy {
    val folder = File(System.getProperty("user.home"), ".trimlab").apply { mkdirs() }
    RoomDesignStore(
        Room.databaseBuilder<TrimLabDatabase>(File(folder, DATABASE_NAME).absolutePath).open().designs(),
        PhotoFiles(File(folder, PHOTO_FOLDER).absolutePath),
    )
}
