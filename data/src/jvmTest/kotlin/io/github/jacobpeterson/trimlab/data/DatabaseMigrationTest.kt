package io.github.jacobpeterson.trimlab.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DatabaseMigrationTest {
    private val file = File.createTempFile("trimlab", ".db")
    private val design =
        WallDesign(Wall(Length.feetAndInches(14), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)

    @AfterTest
    fun delete() {
        file.delete()
    }

    @Test
    fun aDesignSavedByVersionOneStillOpens() =
        runTest {
            writeVersionOne()

            val database = Room.databaseBuilder<TrimLabDatabase>(file.absolutePath).open()
            val opened =
                RoomDesignStore(
                    database.designs(),
                    PhotoFiles(file.absolutePath + "-photos"),
                ).openLast(orStartWith = design.copy(units = UnitSystem.METRIC))
            database.close()

            assertEquals(SavedDesign(1, "My wall", design), opened)
        }

    private suspend fun writeVersionOne() {
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        connection.execSQL(
            "CREATE TABLE designs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                "document TEXT NOT NULL, updatedAt INTEGER NOT NULL)",
        )
        connection.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        connection.execSQL("INSERT INTO room_master_table VALUES (42, '03912201ff67bc64d66b953541a79b6b')")
        connection.execSQL("INSERT INTO designs VALUES (1, 'My wall', '${design.toDocument()}', 1)")
        connection.execSQL("PRAGMA user_version = 1")
        connection.close()
    }
}
