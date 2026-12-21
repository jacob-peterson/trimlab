package io.github.jacobpeterson.trimlab.data

import android.content.Context
import androidx.room3.Room

private var designs: DesignStore? = null

fun trimLabDesigns(context: Context): DesignStore =
    synchronized(DATABASE_NAME) {
        designs ?: RoomDesignStore(
            Room
                .databaseBuilder<TrimLabDatabase>(
                    context.applicationContext,
                    context.getDatabasePath(DATABASE_NAME).absolutePath,
                ).open()
                .designs(),
        ).also { designs = it }
    }
