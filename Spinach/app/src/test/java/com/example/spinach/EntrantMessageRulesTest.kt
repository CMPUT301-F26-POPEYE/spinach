package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * EntrantMessageRulesTest
 * Unit tests for EntrantMessageRules.
 * Lives in app/src/test/java/com/example/spinach/.
 *
 * To cover:
 * - US 01.14.01 As an entrant, I want to message the campsite owner for a reservation that I have.
 */
class EntrantMessageRulesTest {

    // a saved reservation that belongs to e1, at a campsite owned by o1
    private fun reservation(id: String = "r1", entrantId: String = "e1") = Reservation(
        id = id,
        campsiteId = "c1",
        campsiteName = "Pine Hollow",
        entrantId = entrantId,
        ownerId = "o1",
    )

    // null means "allowed"
    @Test
    fun realMessageOnOwnReservationIsAllowed() {
        assertNull(EntrantMessageRules.sendError(reservation(), "e1", "What time is check in?"))
    }

    @Test
    fun emptyMessageIsRejected() {
        assertEquals("Write a message first", EntrantMessageRules.sendError(reservation(), "e1", ""))
        assertEquals("Write a message first", EntrantMessageRules.sendError(reservation(), "e1", "   "))
    }

    @Test
    fun cannotMessageAboutSomeoneElsesReservation() {
        assertFalse(EntrantMessageRules.canMessage(reservation(), "e2"))
        assertEquals(
            "You can only message the owner about your own reservations",
            EntrantMessageRules.sendError(reservation(), "e2", "Hello"),
        )
    }

    @Test
    fun cannotMessageAboutAReservationThatIsNotSaved() {
        assertFalse(EntrantMessageRules.canMessage(reservation(id = ""), "e1"))
    }

    @Test
    fun ownReservationCanBeMessagedAbout() {
        assertTrue(EntrantMessageRules.canMessage(reservation(), "e1"))
    }

    @Test
    fun messageIsLinkedToTheReservationAndGoesToTheOwner() {
        val message = EntrantMessageRules.buildMessage(reservation(), "e1", "  Hello  ", 1234L)
        assertEquals("e1", message.senderId)
        assertEquals("o1", message.recipientId)
        assertEquals("r1", message.reservationId)
        assertEquals("Pine Hollow", message.campsiteName)
        assertEquals("Hello", message.text) // trimmed
        assertEquals(1234L, message.createdAt)
    }
}
