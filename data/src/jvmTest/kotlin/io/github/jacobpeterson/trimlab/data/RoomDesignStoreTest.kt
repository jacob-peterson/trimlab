package io.github.jacobpeterson.trimlab.data

import androidx.room3.Room
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.flow.first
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
    fun anEmptyDatabaseStartsMyWall() =
        runTest {
            val started = store().openLast(orStartWith = wide)

            assertEquals("My wall", started.name)
            assertEquals(wide, started.design)
            assertEquals(started, store().openLast(orStartWith = tall))
            assertEquals(1, database.designs().count())
        }

    @Test
    fun theLastSavedDesignOpensNextTime() =
        runTest {
            val id = store().openLast(orStartWith = wide).id

            store().save(id, tall)

            assertEquals(SavedDesign(id, "My wall", tall), store().openLast(orStartWith = wide))
            assertEquals(1, database.designs().count())
        }

    @Test
    fun aRenamedDesignKeepsItsNameThroughLaterEdits() =
        runTest {
            val id = store().openLast(orStartWith = wide).id

            store().rename(id, "Dining room")
            store().save(id, tall)

            assertEquals(SavedDesign(id, "Dining room", tall), store().openLast(orStartWith = wide))
        }

    @Test
    fun aDesignThatCannotBeReadIsLeftAloneAndANewOneStarts() =
        runTest {
            database.designs().insert(DesignRow(name = "From the future", document = "{}", updatedAt = ++clock))

            assertEquals(wide, store().openLast(orStartWith = wide).design)
            assertEquals(2, database.designs().count())
        }

    @Test
    fun designsAreListedNewestEditFirst() =
        runTest {
            val hallway = insert("Hallway", wide)
            val dining = insert("Dining room", wide)
            assertEquals(listOf(dining, hallway), store().all().first().map { it.id })

            store().save(hallway, tall)

            assertEquals(
                listOf(SavedDesign(hallway, "Hallway", tall), SavedDesign(dining, "Dining room", wide)),
                store().all().first(),
            )
        }

    @Test
    fun aDesignThatCannotBeReadIsNotListed() =
        runTest {
            database.designs().insert(DesignRow(name = "From the future", document = "{}", updatedAt = ++clock))
            val hallway = insert("Hallway", wide)

            assertEquals(listOf(hallway), store().all().first().map { it.id })
        }

    @Test
    fun theOpenDesignComesBackEvenIfAnotherWasEditedLast() =
        runTest {
            val hallway = insert("Hallway", wide)
            val dining = insert("Dining room", tall)

            assertEquals(SavedDesign(hallway, "Hallway", wide), store().open(hallway))

            assertEquals(hallway, store().openLast(orStartWith = wide).id)
            assertEquals(listOf(dining, hallway), store().all().first().map { it.id })
        }

    @Test
    fun aDesignThatIsNotThereDoesNotOpen() =
        runTest {
            assertNull(store().open(7))
        }

    @Test
    fun aNewDesignIsItsOwnRowAndOpensNextTime() =
        runTest {
            val hallway = insert("Hallway", wide)

            val bedroom = store().create("Bedroom", tall)

            assertEquals(
                listOf(bedroom, SavedDesign(hallway, "Hallway", wide)),
                store().all().first(),
            )
            assertEquals(bedroom, store().openLast(orStartWith = wide))
        }

    @Test
    fun deletingTheOpenDesignFallsBackToTheOneOpenedBeforeIt() =
        runTest {
            val hallway = store().create("Hallway", wide)
            val dining = store().create("Dining room", tall)

            store().delete(dining.id)

            assertEquals(listOf(hallway), store().all().first())
            assertEquals(hallway, store().openLast(orStartWith = tall))
        }

    private suspend fun insert(
        name: String,
        design: WallDesign,
    ) = database.designs().insert(DesignRow(name = name, document = design.toDocument(), updatedAt = ++clock))
}
