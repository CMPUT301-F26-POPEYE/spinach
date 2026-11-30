package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

//this code was partly produced by claude with the promt, "how would i go about adding these" nov 24 2026

/**
 * Tests the shared lottery story: several campsite owners listing campsites in one
 * lottery for the same period ([Lottery.addCampsiteError] and [Lottery.owners]).
 */
class SharedLotteryTest {

    /** A lottery for one campsite, which other owners can join if it is open. */
    private fun lottery(open: Boolean = true, drawn: Boolean = false) = Lottery(
        id = "L1",
        campsiteId = "c1",
        campsiteIds = mutableListOf("c1"),
        ownerId = "owner1",
        openToOtherOwners = open,
        drawn = drawn,
    )

    /** Other owner can add own campsite to open lottery. */
    @Test
    fun otherOwnerCanAddOwnCampsiteToOpenLottery() {
        assertNull(lottery().addCampsiteError("owner2", "c2", "owner2"))
    }

    /** Cannot add to lottery that is not open. */
    @Test
    fun cannotAddToLotteryThatIsNotOpen() {
        assertEquals(
            "This lottery is not open to other owners",
            lottery(open = false).addCampsiteError("owner2", "c2", "owner2"),
        )
    }

    /** Creator can add even if not open. */
    @Test
    fun creatorCanAddEvenIfNotOpen() {
        assertNull(lottery(open = false).addCampsiteError("owner1", "c3", "owner1"))
    }

    /** Cannot add someone else's campsite. */
    @Test
    fun cannotAddSomeoneElsesCampsite() {
        assertEquals(
            "You can only add your own campsites",
            lottery().addCampsiteError("owner2", "c9", "owner3"),
        )
    }

    /** Cannot add missing campsite. */
    @Test
    fun cannotAddMissingCampsite() {
        assertNotNull(lottery().addCampsiteError("owner2", "gone", null))
    }

    /** Cannot add after draw. */
    @Test
    fun cannotAddAfterDraw() {
        assertEquals(
            "This lottery has already been drawn",
            lottery(drawn = true).addCampsiteError("owner2", "c2", "owner2"),
        )
    }

    /** Cannot add campsite twice. */
    @Test
    fun cannotAddCampsiteTwice() {
        assertEquals(
            "That campsite is already in this lottery",
            lottery().addCampsiteError("owner1", "c1", "owner1"),
        )
    }

    /** Owners lists creator first without duplicates. */
    @Test
    fun ownersListsCreatorFirstWithoutDuplicates() {
        val shared = lottery()
        shared.ownerIds = mutableListOf("owner2", "owner1", "owner2")
        assertEquals(listOf("owner1", "owner2"), shared.owners())
    }

    /** New lottery is not shared by default. */
    @Test
    fun newLotteryIsNotSharedByDefault() {
        val plain = Lottery()
        assertEquals(false, plain.openToOtherOwners)
        assertEquals(emptyList<String>(), plain.ownerIds)
    }
}
