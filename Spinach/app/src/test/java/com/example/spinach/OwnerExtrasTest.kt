package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the rules for reservations, messages, notifications, campsite rules and the admin lists. */
class OwnerExtrasTest {

    /** One day in milliseconds. */
    private val day = ReservationQueries.DAY_MILLIS
    /** A fixed day used as today, so the tests do not depend on the real date. */
    private val today = 100 * day

    /** A reservation, where a test sets only what it needs. */
    private fun reservation(
        id: String = "r",
        status: ReservationStatus = ReservationStatus.ACTIVE,
        dates: List<Long> = listOf(today + day),
        createdAt: Long = 0L,
    ) = Reservation(
        id = id,
        ownerId = "owner",
        entrantId = "entrant",
        dates = dates.toMutableList(),
        status = status,
        createdAt = createdAt,
    )

    /** Cancelled keeps only cancelled newest first (US 02.07.03). */
    @Test
    fun cancelledKeepsOnlyCancelledNewestFirst() {
        val list = listOf(
            reservation("a", ReservationStatus.CANCELLED, createdAt = 1),
            reservation("b", ReservationStatus.ACTIVE),
            reservation("c", ReservationStatus.CANCELLED, createdAt = 5),
            reservation("d", ReservationStatus.REJECTED),
        )
        assertEquals(listOf("c", "a"), ReservationQueries.cancelled(list).map { it.id })
    }

    /** Rejected keeps only rejected. */
    @Test
    fun rejectedKeepsOnlyRejected() {
        val list = listOf(
            reservation("a", ReservationStatus.REJECTED),
            reservation("b", ReservationStatus.CANCELLED),
        )
        assertEquals(listOf("a"), ReservationQueries.rejected(list).map { it.id })
    }

    /** Upcoming active can be rejected (US 02.08.01). */
    @Test
    fun upcomingActiveCanBeRejected() {
        assertTrue(ReservationQueries.canReject(reservation(), today))
    }

    /** Past reservation cannot be rejected. */
    @Test
    fun pastReservationCannotBeRejected() {
        assertFalse(ReservationQueries.canReject(reservation(dates = listOf(today - 3 * day)), today))
    }

    /** Cancelled reservation cannot be rejected. */
    @Test
    fun cancelledReservationCannotBeRejected() {
        assertFalse(ReservationQueries.canReject(reservation(status = ReservationStatus.CANCELLED), today))
    }

    /** Rejected dates are freed for booked dates. */
    @Test
    fun rejectedDatesAreFreedForBookedDates() {
        val list = listOf(reservation(status = ReservationStatus.REJECTED))
        assertTrue(ReservationQueries.bookedDates(list, "", today).isEmpty())
    }

    /** Blank message is rejected (US 02.12.01). */
    @Test
    fun blankMessageIsRejected() {
        assertNotNull(MessageRules.error("   "))
        assertNull(MessageRules.error("See you Friday"))
    }

    /** Owner can only message own reservations. */
    @Test
    fun ownerCanOnlyMessageOwnReservations() {
        assertTrue(MessageRules.canMessage(reservation(), "owner"))
        assertFalse(MessageRules.canMessage(reservation(), "someone-else"))
    }

    /** Cannot message a reservation without an entrant or id. */
    @Test
    fun cannotMessageAReservationWithoutAnEntrantOrId() {
        assertFalse(MessageRules.canMessage(Reservation(id = "r", ownerId = "owner"), "owner"))
        assertFalse(MessageRules.canMessage(Reservation(ownerId = "owner", entrantId = "e"), "owner"))
    }

    /** Messages are newest first. */
    @Test
    fun messagesAreNewestFirst() {
        val list = listOf(Message(id = "old", createdAt = 1), Message(id = "new", createdAt = 9))
        assertEquals(listOf("new", "old"), MessageRules.newestFirst(list).map { it.id })
    }

    /** Notifications are newest first (US 02.10.02 and US 03.08.01). */
    @Test
    fun notificationsAreNewestFirst() {
        val list = listOf(Notification(id = "old", createdAt = 1), Notification(id = "new", createdAt = 9))
        assertEquals(listOf("new", "old"), NotificationRules.newestFirst(list).map { it.id })
    }

    /** No rules needs no confirmation (US 02.11.01). */
    @Test
    fun noRulesNeedsNoConfirmation() {
        assertTrue(RulesPolicy.canConfirm("", false))
        assertTrue(RulesPolicy.canConfirm("   ", false))
    }

    /** Rules need the box ticked. */
    @Test
    fun rulesNeedTheBoxTicked() {
        assertFalse(RulesPolicy.canConfirm("No fires", false))
        assertTrue(RulesPolicy.canConfirm("No fires", true))
    }

    /** Rules have a length limit. */
    @Test
    fun rulesHaveALengthLimit() {
        assertNull(RulesPolicy.error("a".repeat(RulesPolicy.MAX_LENGTH)))
        assertNotNull(RulesPolicy.error("a".repeat(RulesPolicy.MAX_LENGTH + 1)))
    }

    /** Images are listed with their campsite (US 03.03.01 and US 03.06.01). */
    @Test
    fun imagesAreListedWithTheirCampsite() {
        val a = Campsite(id = "c1", name = "Lakeside", images = mutableListOf("u1", "", "u2"))
        val b = Campsite(id = "c2", name = "Pine Ridge")
        val images = AdminRules.images(listOf(a, b))
        assertEquals(listOf("u1", "u2"), images.map { it.url })
        assertTrue(images.all { it.campsiteId == "c1" && it.campsiteName == "Lakeside" })
    }

    /** Search matches any field ignoring case. */
    @Test
    fun searchMatchesAnyFieldIgnoringCase() {
        assertTrue(AdminRules.matches("", "anything"))
        assertTrue(AdminRules.matches("lake", "Lakeside Site 4", "Banff"))
        assertTrue(AdminRules.matches(" banff ", "Lakeside", "Banff"))
        assertFalse(AdminRules.matches("zzz", "Lakeside", "Banff"))
    }
}
