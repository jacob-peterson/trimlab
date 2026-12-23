package io.github.jacobpeterson.trimlab.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.cash.turbine.test
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.photo.ForegroundFinder
import io.github.jacobpeterson.trimlab.ui.photo.SamplePhoto
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WallEditorViewModelTest {
    private val design =
        WallDesign(
            Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8)),
            emptyList(),
            UnitSystem.IMPERIAL,
        )
    private val factory = viewModelFactory { initializer { WallEditorViewModel(design) } }
    private val store = ViewModelStore()

    private fun viewModel() = ViewModelProvider.create(store, factory)[WallEditorViewModel::class]

    @Test
    fun aRecreatedScreenGetsTheSameEditorWithItsHistory() =
        runTest {
            viewModel().onAction(EditorAction.AddLayer(Baseboard(Length.inches(5)), TrimLayer.DefaultColor))

            val again = viewModel()

            again.state.test {
                val state = awaitItem()
                assertEquals(listOf(LayerId("baseboard")), state.design.layers.map { it.id })
                assertTrue(state.canUndo)
            }
        }

    @Test
    fun aSettledEditIsSavedButADragInProgressIsNot() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val designs = InMemoryDesigns(hallway)
                val viewModel = WallEditorViewModel(hallway, designs)
                val wider = design.wall.width + Length.inches(6)

                viewModel.onAction(EditorAction.BeginDrag(HandleId.WallWidth))
                viewModel.onAction(EditorAction.DragTo(HandleId.WallWidth, wider, Length.Zero))
                assertEquals(emptyList(), designs.saves)

                viewModel.onAction(EditorAction.EndDrag)
                assertEquals(listOf(wider), designs.saves.map { it.wall.width })

                viewModel.onAction(EditorAction.Undo)
                assertEquals(listOf(hallway), designs.saved)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun switchingSavesADragInProgressAndDoesNotTouchTheNextDesign() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val dining = SavedDesign(2, "Dining room", design.copy(units = UnitSystem.METRIC))
                val designs = InMemoryDesigns(dining, hallway)
                val viewModel = WallEditorViewModel(hallway, designs)
                val wider = design.wall.width + Length.inches(6)
                viewModel.onAction(EditorAction.BeginDrag(HandleId.WallWidth))
                viewModel.onAction(EditorAction.DragTo(HandleId.WallWidth, wider, Length.Zero))

                viewModel.onAction(EditorAction.OpenDesign(dining.id))

                assertEquals(OpenDesign(dining.id, dining.name), viewModel.open.value)
                assertEquals(dining.design, viewModel.state.value.design)
                assertEquals(listOf(wider), designs.saves.map { it.wall.width })
                assertEquals(dining, designs.saved.first())
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun eachDesignKeepsItsOwnPhoto() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val dining = SavedDesign(2, "Dining room", design)
                val designs = InMemoryDesigns(dining, hallway)
                val viewModel = WallEditorViewModel(hallway, designs)

                viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
                assertSame(SamplePhoto.photo, viewModel.photo.value)

                viewModel.onAction(EditorAction.OpenDesign(dining.id))
                assertNull(viewModel.photo.value)

                viewModel.onAction(EditorAction.OpenDesign(hallway.id))
                assertSame(SamplePhoto.photo, viewModel.photo.value)
                assertEquals(setOf(hallway.id), designs.photos.keys)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun clearingTakesThePhotoAndUndoBringsItBack() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val designs = InMemoryDesigns(hallway)
                val viewModel = WallEditorViewModel(hallway, designs)
                viewModel.onAction(EditorAction.AddLayer(Baseboard(Length.inches(5)), TrimLayer.DefaultColor))
                viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))

                viewModel.onAction(EditorAction.ClearDesign)
                assertNull(viewModel.photo.value)
                assertEquals(emptyMap(), designs.photos)

                viewModel.onAction(EditorAction.Undo)
                assertSame(SamplePhoto.photo, viewModel.photo.value)
                assertSame(SamplePhoto.photo, designs.photos[hallway.id])
                assertEquals(1, viewModel.state.value.design.layers.size)

                viewModel.onAction(EditorAction.Redo)
                assertNull(viewModel.photo.value)
                assertEquals(emptyMap(), designs.photos)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun aDeletedPhotoComesBackWithItsLatestCorners() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val designs = InMemoryDesigns(hallway)
                val viewModel = WallEditorViewModel(hallway, designs)
                viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))
                viewModel.onAction(EditorAction.SetPhotoCorners(StartingCorners))

                viewModel.onAction(EditorAction.DeletePhoto)
                assertNull(viewModel.photo.value)
                assertEquals(emptyMap(), designs.photos)

                viewModel.onAction(EditorAction.Undo)
                assertEquals(StartingCorners, viewModel.photo.value?.corners)
                assertEquals(StartingCorners, designs.photos[hallway.id]?.corners)

                viewModel.onAction(EditorAction.Undo)
                assertNull(viewModel.photo.value)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun undoingTheClearOfABlankWallBringsBackOnlyItsPhoto() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val viewModel = WallEditorViewModel(design)
                val wider = design.wall.width + Length.inches(6)
                viewModel.onAction(EditorAction.SetWall(wider, design.wall.height))
                viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))

                viewModel.onAction(EditorAction.ClearDesign)
                assertNull(viewModel.photo.value)

                viewModel.onAction(EditorAction.Undo)
                assertSame(SamplePhoto.photo, viewModel.photo.value)
                assertEquals(wider, viewModel.state.value.design.wall.width)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun aNewPhotoIsSearchedOnceForWhatStandsInFront() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val designs = InMemoryDesigns(hallway)
                val couch = byteArrayOf(1)
                val searched = mutableListOf<ByteArray>()
                val finder =
                    ForegroundFinder {
                        searched += it.image
                        couch
                    }

                WallEditorViewModel(hallway, designs, finder).onAction(EditorAction.SetPhoto(SamplePhoto.photo))
                assertSame(couch, designs.photos[hallway.id]?.foreground)

                val reopened = WallEditorViewModel(hallway, designs, finder, designs.photo(hallway.id))
                reopened.onAction(EditorAction.SetPhotoCorners(StartingCorners))
                assertSame(couch, reopened.photo.value?.foreground)
                assertEquals(1, searched.size)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun whatIsPaintedByHandIsNotReplacedByALateFind() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            try {
                val hallway = SavedDesign(1, "Hallway", design)
                val designs = InMemoryDesigns(hallway)
                val found = CompletableDeferred<ByteArray?>()
                val viewModel = WallEditorViewModel(hallway, designs, ForegroundFinder { found.await() })
                val painted = byteArrayOf(2)
                viewModel.onAction(EditorAction.SetPhoto(SamplePhoto.photo))

                viewModel.onAction(EditorAction.SetPhotoForeground(painted))
                found.complete(byteArrayOf(1))

                assertSame(painted, viewModel.photo.value?.foreground)
                assertSame(painted, designs.photos[hallway.id]?.foreground)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun aClearedStoreStartsAFreshEditor() {
        val first = viewModel()

        store.clear()

        val second = viewModel()
        assertNotSame(first, second)
        assertSame(design, second.state.value.design)
    }
}
