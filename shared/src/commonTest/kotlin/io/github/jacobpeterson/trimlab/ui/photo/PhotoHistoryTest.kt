package io.github.jacobpeterson.trimlab.ui.photo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PhotoHistoryTest {
    private val photos = PhotoHistory(initial = null)

    @Test
    fun aReplacedPhotoComesBackWithItsChanges() {
        photos.add(1, SamplePhoto.photo)
        assertTrue(photos.moveTo(1))
        photos.change { it.copy(corners = StartingCorners) }

        photos.moveTo(0)
        assertNull(photos.current.value)

        photos.moveTo(1)
        assertEquals(StartingCorners, photos.current.value?.corners)
        assertFalse(photos.moveTo(1))
    }

    @Test
    fun aPhotoOutOfReachIsLetGo() {
        photos.add(1, SamplePhoto.photo)
        photos.moveTo(1)
        photos.moveTo(0)

        photos.keepOnly(setOf(0))

        assertEquals(setOf(0), photos.versions)
    }

    @Test
    fun startingOverForgetsEarlierPhotos() {
        photos.add(1, SamplePhoto.photo)

        photos.startOver(SamplePhoto.photo)

        assertSame(SamplePhoto.photo, photos.current.value)
        assertEquals(setOf(0), photos.versions)
    }
}
