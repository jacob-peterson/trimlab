package io.github.jacobpeterson.trimlab.data

import androidx.room3.Room
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoomDesignStoreTest {
    private val database = Room.inMemoryDatabaseBuilder<TrimLabDatabase>().open()
    private var clock = 0L
    private val wide =
        WallDesign(Wall(Length.feetAndInches(14), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)
    private val tall = wide.copy(wall = Wall(Length.feetAndInches(14), Length.feetAndInches(9)))

    private fun store() = RoomDesignStore(database.designs()) { ++clock }

    @AfterTest
    fun close() = database.close()

    @Test
    fun anEmptyDatabaseHasNoDesign() =
        runTest {
            assertNull(store().latest())
        }

    @Test
    fun theLastSavedDesignOpensNextTime() =
        runTest {
            val first = store()
            first.save(wide)
            first.save(tall)

            assertEquals(tall, store().latest())
        }

    @Test
    fun savingTheOpenDesignKeepsOneRow() =
        runTest {
            val first = store()
            first.save(wide)
            val second = store()
            second.latest()

            second.save(tall)
            second.save(wide)

            assertEquals(wide, store().latest())
            assertEquals(1, database.designs().count())
        }
}
