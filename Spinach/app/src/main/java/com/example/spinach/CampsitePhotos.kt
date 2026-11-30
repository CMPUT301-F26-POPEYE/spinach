package com.example.spinach

// This code was produced partly by Claude Opus 5.5, 30/11/2026 over the prompt "i want to see the photo instead of the campsite default"

/** Plain functions for the campsite photos, no Firebase, so JUnit can test them (US 02.01.02). */
object CampsitePhotos {

    /**
     * Whether the app will load this link as a photo. Only https links are loaded. Android
     * blocks http, and a link must never open a file on the phone.
     */
    fun isPhotoLink(link: String): Boolean = link.trim().startsWith("https://", ignoreCase = true)

    /** The photo to show for a campsite, or null when it has none. */
    fun linkFor(campsite: Campsite): String? = campsite.images.firstOrNull { isPhotoLink(it) }?.trim()
}
