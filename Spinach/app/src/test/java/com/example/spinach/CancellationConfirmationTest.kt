package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "can you help with US 1.07.02?"

/** US 01.07.02: confirmation of a cancellation, on screen and as a downloadable CSV. */
class CancellationConfirmationTest {
    /** One day in milliseconds. */
    private val day = ReservationQueries.DAY_MILLIS
    /** The first reserved day. */
    private val start = 1_798_761_600_000L // 2027-01-01 UTC midnight

    /** A reservation to cancel. */
    private fun reservation(name: String = "Lakeside Site 4") = Reservation(
        id = "r1",
        campsiteId = "c1",
        campsiteName = name,
        lotteryId = "l1",
        entrantId = "e1",
        ownerId = "o1",
        dates = mutableListOf(start, start + day),
        status = ReservationStatus.ACTIVE,
        rulesAcknowledged = true,
        createdAt = 42L,
    )

    /** message: names the campsite and dates. */
    @Test
    fun message_namesTheCampsiteAndDates() {
        val r = reservation()

        assertEquals(
            "Your reservation at Lakeside Site 4 for " +
                ReservationQueries.describeDates(r.dates) + " is cancelled.",
            CancellationConfirmation.message(r),
        )
    }

    /** message: handles a missing campsite name. */
    @Test
    fun message_handlesAMissingCampsiteName() {
        assertTrue(
            CancellationConfirmation.message(reservation(name = ""))
                .startsWith("Your reservation at Unnamed campsite for "),
        )
    }

    /** cancelledCopy: is cancelled and keeps everything else. */
    @Test
    fun cancelledCopy_isCancelledAndKeepsEverythingElse() {
        val original = reservation()

        val copy = CancellationConfirmation.cancelledCopy(original)

        assertEquals(ReservationStatus.CANCELLED, copy.status)
        assertEquals(original.id, copy.id)
        assertEquals(original.campsiteId, copy.campsiteId)
        assertEquals(original.campsiteName, copy.campsiteName)
        assertEquals(original.lotteryId, copy.lotteryId)
        assertEquals(original.entrantId, copy.entrantId)
        assertEquals(original.ownerId, copy.ownerId)
        assertEquals(original.dates, copy.dates)
        assertEquals(original.rulesAcknowledged, copy.rulesAcknowledged)
        assertEquals(original.createdAt, copy.createdAt)
    }

    /** cancelledCopy: leaves the original unchanged. */
    @Test
    fun cancelledCopy_leavesTheOriginalUnchanged() {
        val original = reservation()

        val copy = CancellationConfirmation.cancelledCopy(original)
        copy.dates.add(start + 5 * day)

        assertEquals(ReservationStatus.ACTIVE, original.status)
        assertEquals(listOf(start, start + day), original.dates)
        assertNotSame(original.dates, copy.dates)
    }

    /** csv: shows the reservation as cancelled. */
    @Test
    fun csv_showsTheReservationAsCancelled() {
        val copy = CancellationConfirmation.cancelledCopy(reservation())

        val csv = ExportService.toCsv(listOf(copy)) { "Banff, AB" }

        assertEquals(
            ExportService.HEADER + "\r\n" +
                "Lakeside Site 4,\"Banff, AB\",2027-01-01,2027-01-02,CANCELLED\r\n",
            csv,
        )
    }
}
