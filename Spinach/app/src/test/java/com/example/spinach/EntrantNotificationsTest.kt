package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Test

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "i'd also like a page where entrants can see their notifications and the name of the user who sent them, not just the id"

/** Tests which of an entrant's notifications are unread. */
class EntrantNotificationsTest {

    /** unreadIds: only includes unread notifications. */
    @Test
    fun unreadIds_onlyIncludesUnreadNotifications() {
        val notifications = listOf(
            Notification(id = "n1", read = false),
            Notification(id = "n2", read = true),
            Notification(id = "", read = false),
        )

        assertEquals(setOf("n1"), EntrantNotifications.unreadIds(notifications))
    }
}
