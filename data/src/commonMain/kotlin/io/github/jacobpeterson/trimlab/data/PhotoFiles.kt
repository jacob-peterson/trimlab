package io.github.jacobpeterson.trimlab.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

class PhotoFiles(
    private val folder: String,
) {
    suspend fun read(name: String): ByteArray? =
        withContext(Dispatchers.IO) {
            file(name)
                .takeIf(SystemFileSystem::exists)
                ?.let { file -> SystemFileSystem.source(file).buffered().use { it.readByteArray() } }
        }

    suspend fun write(
        name: String,
        image: ByteArray,
    ) = withContext(Dispatchers.IO) {
        SystemFileSystem.createDirectories(Path(folder))
        SystemFileSystem.sink(file(name)).buffered().use { it.write(image) }
    }

    suspend fun delete(name: String) =
        withContext(Dispatchers.IO) { SystemFileSystem.delete(file(name), mustExist = false) }

    private fun file(name: String) = Path(folder, name)
}

internal const val PHOTO_FOLDER = "photos"
