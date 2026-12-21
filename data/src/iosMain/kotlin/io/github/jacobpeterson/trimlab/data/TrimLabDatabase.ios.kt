package io.github.jacobpeterson.trimlab.data

import androidx.room3.Room
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
val trimLabDesigns: DesignStore by lazy {
    val documents =
        NSFileManager.defaultManager.URLForDirectory(NSDocumentDirectory, NSUserDomainMask, null, true, null)
    val path = requireNotNull(documents?.path) + "/" + DATABASE_NAME
    RoomDesignStore(Room.databaseBuilder<TrimLabDatabase>(path).open().designs())
}
