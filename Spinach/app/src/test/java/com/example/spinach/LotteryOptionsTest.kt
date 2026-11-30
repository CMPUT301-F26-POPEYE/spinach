package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests a lottery's waitlist capacity and its list of campsites. */
class LotteryOptionsTest {

    /** One day in milliseconds. */
    private val day = 86_400_000L

    /** A lottery that can be saved. */
    private fun valid() = Lottery(
        campsiteId = "c1",
        registrationStart = 10 * day,
        registrationEnd = 12 * day,
        bookingStart = 13 * day,
        bookingEnd = 15 * day,
        winnerCount = 2,
    )

    /** No capacity means no limit. */
    @Test
    fun noCapacityMeansNoLimit() {
        val l = valid()
        l.waitlist = MutableList(500) { "u$it" }
        assertTrue(l.hasWaitlistRoom())
    }

    /** Room while below capacity. */
    @Test
    fun roomWhileBelowCapacity() {
        val l = valid()
        l.waitlistCapacity = 3
        l.waitlist = mutableListOf("a", "b")
        assertTrue(l.hasWaitlistRoom())
    }

    /** No room at capacity. */
    @Test
    fun noRoomAtCapacity() {
        val l = valid()
        l.waitlistCapacity = 3
        l.waitlist = mutableListOf("a", "b", "c")
        assertFalse(l.hasWaitlistRoom())
    }

    /** No capacity is valid. */
    @Test
    fun noCapacityIsValid() {
        assertNull(valid().validationError())
    }

    /** Positive capacity is valid. */
    @Test
    fun positiveCapacityIsValid() {
        val l = valid()
        l.waitlistCapacity = 5
        assertNull(l.validationError())
    }

    /** Zero capacity is rejected. */
    @Test
    fun zeroCapacityIsRejected() {
        val l = valid()
        l.waitlistCapacity = 0
        assertEquals("Waitlist capacity must be a whole number above 0", l.validationError())
    }

    /** Negative capacity is rejected. */
    @Test
    fun negativeCapacityIsRejected() {
        val l = valid()
        l.waitlistCapacity = -1
        assertEquals("Waitlist capacity must be a whole number above 0", l.validationError())
    }

    /** Campsites falls back to the single campsite id. */
    @Test
    fun campsitesFallsBackToTheSingleCampsiteId() {
        assertEquals(listOf("c1"), valid().campsites())
    }

    /** Campsites uses the list when set. */
    @Test
    fun campsitesUsesTheListWhenSet() {
        val l = valid()
        l.campsiteIds = mutableListOf("c1", "c2")
        assertEquals(listOf("c1", "c2"), l.campsites())
    }
}