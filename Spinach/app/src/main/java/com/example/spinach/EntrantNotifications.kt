package com.example.spinach

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "i'd also like a page where entrants can see their notifications and the name of the user who sent them, not just the id"

/**
 * EntrantNotifications
 * Plain functions (no Firebase, no Android) for the entrant's notifications page, so JUnit
 * can test them (see EntrantNotificationsTest). The newest-first order is
 * NotificationRules.newestFirst, and sender names are shown with UserNames.label.
 */
object EntrantNotifications {

    /**
     * The IDs of the notifications the entrant hasn't read yet.
     * @param notifications The entrant's notifications.
     */
    fun unreadIds(notifications: List<Notification>): Set<String> =
        notifications.filter { !it.read && it.id.isNotBlank() }.map { it.id }.toSet()
}
