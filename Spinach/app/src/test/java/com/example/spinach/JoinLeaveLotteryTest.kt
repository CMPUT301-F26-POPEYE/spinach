package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test


/**
 * JoinLeaveLotteryTest
 * Unit tests for joinProblem, leaveProblem, canJoin and joinButtonLabel in SearchLogic.kt.
 * Lives in app/src/test/java/com/example/spinach/.
 *
 * To cover:
 * - US 01.01.06 As an entrant, I want to join an active lottery from the campsite details screen.
 * - US 01.02.01 As an entrant, I want to join the waiting list for a campsite lottery.
 */

//used Claude Sonnet to help make tests using the prompt 'make tests for the Search logic following
//user story parameters

class JoinLeaveLotteryTest {

    /** One day in milliseconds. */
    private val day = ReservationQueries.DAY_MILLIS
    /** Fixed time inside the registration period so the tests do not depend on the real date. */
    private val now = 5 * day

    /** A lottery that is open for registration from day 1 to day 10. */
    private fun lottery(
        waitlist: List<String> = emptyList(),
        capacity: Int? = null,
        drawn: Boolean = false,
    ) = Lottery(
        id = "l1",
        campsiteId = "c1",
        registrationStart = day,
        registrationEnd = 10 * day,
        waitlist = waitlist.toMutableList(),
        waitlistCapacity = capacity,
        drawn = drawn,
    )

    // ---------------------------------------------- US 01.02.01 join the waitlist

    /**
     * Can join an open lottery.
     * Null means "allowed"
     */
    @Test
    fun canJoinAnOpenLottery() {
        assertNull(joinProblem(lottery(), "e1", now))
    }

    /** Cannot join a lottery that no longer exists. */
    @Test
    fun cannotJoinALotteryThatNoLongerExists() {
        assertEquals("This lottery no longer exists", joinProblem(null, "e1", now))
    }

    /** Cannot join after registration closes. */
    @Test
    fun cannotJoinAfterRegistrationCloses() {
        assertEquals(
            "Registration for this lottery has closed",
            joinProblem(lottery(), "e1", 20 * day),
        )
    }

    /** Cannot join twice. */
    @Test
    fun cannotJoinTwice() {
        assertEquals(
            "You are already on this waiting list",
            joinProblem(lottery(waitlist = listOf("e1")), "e1", now),
        )
    }

    /** Cannot join a full waitlist. */
    @Test
    fun cannotJoinAFullWaitlist() {
        val full = lottery(waitlist = listOf("a", "b"), capacity = 2)
        assertEquals("The waiting list for this lottery is full", joinProblem(full, "e1", now))
    }

    // ------------------------------------------------ US 01.01.06 join / leave button

    /** Join button text follows the state. */
    @Test
    fun joinButtonTextFollowsTheState() {
        assertEquals("Checking lottery…", joinButtonLabel(false, false, null))
        assertEquals("No active lottery", joinButtonLabel(true, false, null))
        assertEquals("Join lottery", joinButtonLabel(true, false, lottery()))
        assertEquals("Joined ✓", joinButtonLabel(true, true, lottery()))
        assertEquals("Waiting list full", joinButtonLabel(true, false, lottery(listOf("a"), capacity = 1)))
    }

    /** Can only tap join when not joined and there is room. */
    @Test
    fun canOnlyTapJoinWhenNotJoinedAndThereIsRoom() {
        assertTrue(canJoin(false, lottery()))
        assertFalse(canJoin(true, lottery()))
        assertFalse(canJoin(false, null))
        assertFalse(canJoin(false, lottery(listOf("a"), capacity = 1)))
    }

    // ---------------------------------------------- leave the waitlist

    /** Can leave when on the waitlist. */
    @Test
    fun canLeaveWhenOnTheWaitlist() {
        assertNull(leaveProblem(lottery(waitlist = listOf("e1")), "e1"))
    }

    /** Cannot leave when not on the waitlist. */
    @Test
    fun cannotLeaveWhenNotOnTheWaitlist() {
        assertEquals("You are not on this waiting list", leaveProblem(lottery(), "e1"))
    }

    /** Cannot leave after the draw. */
    @Test
    fun cannotLeaveAfterTheDraw() {
        assertEquals("The draw already happened", leaveProblem(lottery(drawn = true), "e1"))
    }

    /** Cannot leave a lottery that no longer exists. */
    @Test
    fun cannotLeaveALotteryThatNoLongerExists() {
        assertEquals("This lottery no longer exists", leaveProblem(null, "e1"))
    }
}
