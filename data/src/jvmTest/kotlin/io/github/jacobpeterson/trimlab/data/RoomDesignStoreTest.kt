package io.github.jacobpeterson.trimlab.data

import androidx.room3.Room
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoPoint
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RoomDesignStoreTest {
    private val database = Room.inMemoryDatabaseBuilder<TrimLabDatabase>().open()
    private var clock = 0L
    private val wide =
        WallDesign(Wall(Length.feetAndInches(14), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)
    private val tall = wide.copy(wall = Wall(Length.feetAndInches(14), Length.feetAndInches(9)))

    private val folder = createTempDirectory("photos").toFile()
    private val corners =
        PhotoCorners(PhotoPoint(0.1, 0.2), PhotoPoint(0.9, 0.25), PhotoPoint(0.9, 0.8), PhotoPoint(0.1, 1.0 / 3))

    private fun store() = RoomDesignStore(database.designs(), PhotoFiles(folder.path)) { ++clock }

    @AfterTest
    fun close() {
        database.close()
        folder.deleteRecursively()
    }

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
    fun aDesignThatCannotBeReadIsListedAsUnreadable() =
        runTest {
            val unread =
                database.designs().insert(
                    DesignRow(name = "From the future", document = "{}", updatedAt = ++clock),
                )
            val hallway = insert("Hallway", wide)

            assertEquals(
                listOf(SavedDesign(hallway, "Hallway", wide), UnreadableDesign(unread, "From the future")),
                store().all().first(),
            )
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

    @Test
    fun aPhotoComesBackWithItsDesignAlone() =
        runTest {
            val hallway = store().create("Hallway", wide).id
            val dining = store().create("Dining room", tall).id

            store().setPhoto(hallway, WallPhoto(byteArrayOf(1, 2, 3), corners))

            val photo = assertNotNull(store().photo(hallway))
            assertContentEquals(byteArrayOf(1, 2, 3), photo.image)
            assertEquals(corners, photo.corners)
            assertNull(store().photo(dining))
        }

    @Test
    fun aNewPhotoTakesThePlaceOfTheOldFile() =
        runTest {
            val id = store().create("Hallway", wide).id
            store().setPhoto(id, WallPhoto(byteArrayOf(1), corners))

            store().setPhoto(id, WallPhoto(byteArrayOf(2), corners))

            assertContentEquals(byteArrayOf(2), store().photo(id)?.image)
            assertEquals(1, folder.list()?.size)
        }

    @Test
    fun movedCornersKeepThePhotoAndLaterEditsKeepBoth() =
        runTest {
            val id = store().create("Hallway", wide).id
            store().setPhoto(id, WallPhoto(byteArrayOf(1), corners))
            val moved = corners.copy(topLeft = PhotoPoint(0.0, 0.0))

            store().setPhotoCorners(id, moved)
            store().save(id, tall)

            assertEquals(moved, store().photo(id)?.corners)
            assertContentEquals(byteArrayOf(1), store().photo(id)?.image)
        }

    @Test
    fun whatStandsInFrontStaysWithThePhotoWhenItsCornersMove() =
        runTest {
            val id = store().create("Hallway", wide).id
            store().setPhoto(id, WallPhoto(byteArrayOf(1), corners, foreground = byteArrayOf(2)))

            store().setPhotoCorners(id, corners.copy(topLeft = PhotoPoint(0.0, 0.0)))
            assertContentEquals(byteArrayOf(2), store().photo(id)?.foreground)

            store().setPhotoForeground(id, byteArrayOf(3))
            assertContentEquals(byteArrayOf(3), store().photo(id)?.foreground)
            assertContentEquals(byteArrayOf(1), store().photo(id)?.image)
            assertEquals(2, folder.list()?.size)
        }

    @Test
    fun aNewPhotoStartsWithNothingInFront() =
        runTest {
            val id = store().create("Hallway", wide).id
            store().setPhoto(id, WallPhoto(byteArrayOf(1), corners, foreground = byteArrayOf(2)))

            store().setPhoto(id, WallPhoto(byteArrayOf(3), corners))

            assertNull(store().photo(id)?.foreground)
            assertEquals(1, folder.list()?.size)
        }

    @Test
    fun takingAPhotoAwayDeletesItsFileAndKeepsTheDesign() =
        runTest {
            val hallway = store().create("Hallway", wide)
            store().setPhoto(hallway.id, WallPhoto(byteArrayOf(1), corners))

            store().setPhoto(hallway.id, null)

            assertNull(store().photo(hallway.id))
            assertEquals(0, folder.list()?.size)
            assertEquals(hallway, store().open(hallway.id))
        }

    @Test
    fun deletingADesignDeletesItsPhotoFiles() =
        runTest {
            val id = store().create("Hallway", wide).id
            store().setPhoto(id, WallPhoto(byteArrayOf(1), corners, foreground = byteArrayOf(2)))

            store().delete(id)

            assertEquals(0, folder.list()?.size)
        }

    @Test
    fun aPhotoWhoseFileIsGoneIsNoPhoto() =
        runTest {
            val id = store().create("Hallway", wide).id
            store().setPhoto(id, WallPhoto(byteArrayOf(1), corners))

            folder.listFiles()?.forEach { it.delete() }

            assertNull(store().photo(id))
        }

    private suspend fun insert(
        name: String,
        design: WallDesign,
    ) = database.designs().insert(DesignRow(name = name, document = design.toDocument(), updatedAt = ++clock))
}
