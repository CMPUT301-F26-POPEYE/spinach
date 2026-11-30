package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Test

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "for things like sent notifications, I want to be able to see the user's name instead of their ID"

class UserNamesTest {

    @Test
    fun label_usesTheLoadedName() {
        assertEquals("Talha", UserNames.label("o1", mapOf("o1" to "Talha")))
    }

    @Test
    fun label_showsLoadingUntilTheNameIsLoaded() {
        assertEquals(UserNames.LOADING, UserNames.label("o1", emptyMap()))
    }

    @Test
    fun label_isUnknownForADeletedOrBlankUser() {
        assertEquals(UserNames.UNKNOWN, UserNames.label("o1", mapOf("o1" to "")))
        assertEquals(UserNames.UNKNOWN, UserNames.label("", emptyMap()))
    }

    @Test
    fun label_neverShowsTheId() {
        val shown = listOf(
            UserNames.label("abc123", emptyMap()),
            UserNames.label("abc123", mapOf("abc123" to "")),
            UserNames.label("abc123", mapOf("abc123" to "Sam")),
        )

        shown.forEach { assertEquals(false, it.contains("abc123")) }
    }

    @Test
    fun missing_skipsLoadedAndBlankIds() {
        assertEquals(setOf("o2"), UserNames.missing(listOf("o1", "o2", "o2", ""), setOf("o1")))
    }
}
