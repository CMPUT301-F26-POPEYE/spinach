package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// This code was produced partly by Claude Opus 5.5, 30/11/2026 over the prompt "i want to see the photo instead of the campsite default"

/** Tests which image links are shown as photos (US 02.01.02). */
class CampsitePhotosTest {

    /** Https link is a photo link. */
    @Test
    fun httpsLinkIsAPhotoLink() {
        assertTrue(CampsitePhotos.isPhotoLink("https://example.com/images?q=lake&s=10"))
        assertTrue(CampsitePhotos.isPhotoLink(" HTTPS://example.com/lake.jpg "))
    }

    /** Other text is not a photo link. */
    @Test
    fun otherTextIsNotAPhotoLink() {
        listOf("", "lake.jpg", "http://example.com/lake.jpg", "file:///data/lake.jpg", "content://media/1")
            .forEach { assertFalse(it, CampsitePhotos.isPhotoLink(it)) }
    }

    /** Campsite with no link has no photo. */
    @Test
    fun campsiteWithNoLinkHasNoPhoto() {
        assertNull(CampsitePhotos.linkFor(Campsite()))
        assertNull(CampsitePhotos.linkFor(Campsite(images = mutableListOf("", "lake.jpg"))))
    }

    /** First usable link is shown. */
    @Test
    fun firstUsableLinkIsShown() {
        val campsite = Campsite(
            images = mutableListOf("lake.jpg", " https://example.com/a.jpg ", "https://example.com/b.jpg"),
        )
        assertEquals("https://example.com/a.jpg", CampsitePhotos.linkFor(campsite))
    }
}
