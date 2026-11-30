package com.example.spinach

import com.google.firebase.firestore.GeoPoint
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/**
 * SearchLogicTest
 * Unit tests for the search, filter and display functions in SearchLogic.kt.
 * The join / leave functions are tested in JoinLeaveLotteryTest.kt.
 * Lives in app/src/test/java/com/example/spinach/.
 *
 * To cover:
 * - US 01.01.01 As an entrant, I want to search for campsites.
 * - US 01.01.02 As an entrant, I want to filter campsites by location, date, and number of guests.
 * - US 01.01.03 As an entrant, I want to see a list of campsites based on my filters.
 * - US 01.01.04 As an entrant, I want to see campsite summary information including name, location, maximum occupancy, and rating.
 * - US 01.01.05 As an entrant, I want to see details of a campsite.
 */

//used Claude to help make tests using the prompt 'make tests for the Search logic following
//user story parameters
class SearchLogicTest {

    /** One day in milliseconds. */
    private val day = ReservationQueries.DAY_MILLIS
    /** The language to put back after each test. */
    private val oldLocale = Locale.getDefault()

    /** The rating text uses a decimal point, so fix the language for the tests. */
    @Before
    fun useEnglish() {
        Locale.setDefault(Locale.US)
    }

    /** Puts the language back after each test. */
    @After
    fun putLocaleBack() {
        Locale.setDefault(oldLocale)
    }

    /** Builds a campsite, the tests only change what they care about. */
    private fun campsite(
        id: String = "c1",
        name: String = "Pine Hollow",
        location: String = "Banff",
        maxOccupancy: Int = 4,
        ratings: List<Double> = emptyList(),
        tags: List<String> = emptyList(),
        reviews: List<String> = emptyList(),
        description: String = "A quiet spot by the river",
    ) = Campsite(
        id = id,
        name = name,
        location = location,
        description = description,
        maxOccupancy = maxOccupancy,
        mapCoordinates = GeoPoint(51.5, -115.5),
        tags = tags.toMutableList(),
        ratings = ratings.toMutableList(),
        reviews = reviews.toMutableList(),
    )

    /** A reservation for a campsite on these dates. */
    private fun reservation(
        campsiteId: String,
        dates: List<Long>,
        status: ReservationStatus = ReservationStatus.ACTIVE,
    ) = Reservation(
        id = "r-$campsiteId",
        campsiteId = campsiteId,
        dates = dates.toMutableList(),
        status = status,
    )

    // three campsites used by the search and filter tests
    /** A campsite in Banff. */
    private val pine = campsite(id = "c1", name = "Pine Hollow", location = "Banff", maxOccupancy = 4)
    /** A campsite in Jasper for up to 8 people. */
    private val lake = campsite(id = "c2", name = "Lakeside", location = "Jasper", maxOccupancy = 8)
    /** A campsite in Banff for up to 2 people. */
    private val ridge = campsite(id = "c3", name = "Ridge View", location = "Banff", maxOccupancy = 2)
    /** All three campsites. */
    private val all = listOf(pine, lake, ridge)

    // ----------------------------------------------------- US 01.01.01 search

    /** Search matches the name. */
    @Test
    fun searchMatchesTheName() {
        assertEquals(listOf(lake), searchByQuery(all, "lake"))
    }

    /** Search matches the location. */
    @Test
    fun searchMatchesTheLocation() {
        assertEquals(listOf(pine, ridge), searchByQuery(all, "banff"))
    }

    /** Search ignores case and spaces. */
    @Test
    fun searchIgnoresCaseAndSpaces() {
        assertEquals(listOf(pine), searchByQuery(all, "  PINE  "))
    }

    /** Blank search returns everything. */
    @Test
    fun blankSearchReturnsEverything() {
        assertEquals(all, searchByQuery(all, ""))
        assertEquals(all, searchByQuery(all, "   "))
    }

    /** Search with no match returns an empty list. */
    @Test
    fun searchWithNoMatchReturnsAnEmptyList() {
        assertTrue(searchByQuery(all, "desert").isEmpty())
    }

    // ----------------------------------------------------- US 01.01.02 / 01.01.03 filter

    /** No filters keeps everything. */
    @Test
    fun noFiltersKeepsEverything() {
        assertEquals(all, filterByCriteria(all, emptyList()))
    }

    /** Filter by location. */
    @Test
    fun filterByLocation() {
        assertEquals(listOf(lake), filterByCriteria(all, emptyList(), location = "jasper"))
    }

    /** Filter by guests keeps campsites that fit everyone. */
    @Test
    fun filterByGuestsKeepsCampsitesThatFitEveryone() {
        assertEquals(listOf(pine, lake), filterByCriteria(all, emptyList(), guests = 4))
    }

    /** Filter by dates removes campsites with an active reservation in the range. */
    @Test
    fun filterByDatesRemovesCampsitesWithAnActiveReservationInTheRange() {
        val reservations = listOf(reservation("c1", listOf(10 * day)))
        assertEquals(listOf(lake, ridge), filterByCriteria(all, reservations, startDate = 10 * day))
    }

    /** Filter with only a start date checks that one day. */
    @Test
    fun filterWithOnlyAStartDateChecksThatOneDay() {
        val reservations = listOf(reservation("c1", listOf(11 * day)))
        assertEquals(all, filterByCriteria(all, reservations, startDate = 10 * day))
    }

    /** Date range includes both the first and last day. */
    @Test
    fun dateRangeIncludesBothTheFirstAndLastDay() {
        val first = listOf(reservation("c1", listOf(10 * day)))
        val last = listOf(reservation("c1", listOf(12 * day)))
        assertEquals(listOf(lake, ridge), filterByCriteria(all, first, startDate = 10 * day, endDate = 12 * day))
        assertEquals(listOf(lake, ridge), filterByCriteria(all, last, startDate = 10 * day, endDate = 12 * day))
    }

    /** Reservation outside the range does not remove the campsite. */
    @Test
    fun reservationOutsideTheRangeDoesNotRemoveTheCampsite() {
        val reservations = listOf(reservation("c1", listOf(13 * day)))
        assertEquals(all, filterByCriteria(all, reservations, startDate = 10 * day, endDate = 12 * day))
    }

    /** Cancelled and rejected reservations do not block dates. */
    @Test
    fun cancelledAndRejectedReservationsDoNotBlockDates() {
        val reservations = listOf(
            reservation("c1", listOf(10 * day), ReservationStatus.CANCELLED),
            reservation("c2", listOf(10 * day), ReservationStatus.REJECTED),
        )
        assertEquals(all, filterByCriteria(all, reservations, startDate = 10 * day))
    }

    /** Filters can be combined. */
    @Test
    fun filtersCanBeCombined() {
        val reservations = listOf(reservation("c3", listOf(10 * day)))
        // Banff + 2 guests + day 10 free: Pine Hollow only, Ridge View is booked
        assertEquals(
            listOf(pine),
            filterByCriteria(all, reservations, location = "banff", startDate = 10 * day, guests = 2),
        )
    }

    // ----------------------------------------------------- US 01.01.04 summary

    /** Campsite without ratings is unrated. */
    @Test
    fun campsiteWithoutRatingsIsUnrated() {
        assertEquals("Unrated", ratingLabel(campsite()))
    }

    /** Rating is the average with one decimal. */
    @Test
    fun ratingIsTheAverageWithOneDecimal() {
        assertEquals("★ 4.0", ratingLabel(campsite(ratings = listOf(5.0, 3.0))))
        assertEquals("★ 3.7", ratingLabel(campsite(ratings = listOf(4.0, 4.0, 3.0))))
    }

    /** Summary shows name location occupancy and rating. */
    @Test
    fun summaryShowsNameLocationOccupancyAndRating() {
        assertEquals(
            listOf("Pine Hollow", "Banff", "Max occupancy: 4", "Unrated"),
            summaryLines(campsite()),
        )
    }

    // ----------------------------------------------------- US 01.01.05 details

    /** Details show location rating occupancy map and description. */
    @Test
    fun detailsShowLocationRatingOccupancyMapAndDescription() {
        val lines = detailLines(campsite(ratings = listOf(5.0)))
        assertTrue("Banff" in lines)
        assertTrue("★ 5.0" in lines)
        assertTrue("Max occupancy: 4" in lines)
        assertTrue("Map: 51.5, -115.5" in lines)
        assertTrue("A quiet spot by the river" in lines)
    }

    /** Details only show tags when there are some. */
    @Test
    fun detailsOnlyShowTagsWhenThereAreSome() {
        assertTrue(detailLines(campsite()).none { it.startsWith("Tags:") })
        assertTrue("Tags: lake, quiet" in detailLines(campsite(tags = listOf("lake", "quiet"))))
    }

    /**
     * Details do not include reviews.
     * Reviews are in ReviewsSection (US 01.13.02).
     */
    @Test
    fun detailsDoNotIncludeReviews() {
        val lines = detailLines(campsite(reviews = listOf("Great view")))
        assertTrue(lines.none { "Great view" in it || "Reviews" in it })
    }

    // ----------------------------------------------------- US 01.01.06 lottery section

    /** A lottery, where a test sets only what it needs. */
    private fun lottery(
        id: String = "l1",
        campsiteId: String = "c1",
        capacity: Int? = null,
        waitlist: List<String> = emptyList(),
    ) = Lottery(
        id = id,
        campsiteId = campsiteId,
        registrationStart = day,
        registrationEnd = 10 * day,
        bookingStart = 20 * day,
        bookingEnd = 25 * day,
        winnerCount = 3,
        waitlist = waitlist.toMutableList(),
        waitlistCapacity = capacity,
    )

    /** Lottery lines show registration booking and winners. */
    @Test
    fun lotteryLinesShowRegistrationBookingAndWinners() {
        val lines = lotteryLines(lottery())
        assertTrue("Lottery:" in lines)
        assertTrue("Registration closes: ${ReservationQueries.formatDay(10 * day)}" in lines)
        assertTrue(
            "Booking period: ${ReservationQueries.formatDay(20 * day)} to ${ReservationQueries.formatDay(25 * day)}" in lines,
        )
        assertTrue("Winners: 3" in lines)
    }

    /** Lottery lines show the waiting list count. */
    @Test
    fun lotteryLinesShowTheWaitingListCount() {
        assertTrue("Waiting list: 2" in lotteryLines(lottery(waitlist = listOf("a", "b"))))
    }

    /** Lottery lines show the capacity when there is one. */
    @Test
    fun lotteryLinesShowTheCapacityWhenThereIsOne() {
        assertTrue("Waiting list: 2 of 5" in lotteryLines(lottery(capacity = 5, waitlist = listOf("a", "b"))))
    }

    // ----------------------------------------------------- finding the active lottery

    /** A fixed time during registration, so the tests do not depend on the real date. */
    private val now = 5 * day

    /** Finds the open lottery of the campsite. */
    @Test
    fun findsTheOpenLotteryOfTheCampsite() {
        val open = lottery()
        assertSame(open, findActiveLottery(listOf(open), "c1", now))
    }

    /** No lottery when registration has closed. */
    @Test
    fun noLotteryWhenRegistrationHasClosed() {
        assertNull(findActiveLottery(listOf(lottery()), "c1", 20 * day))
    }

    /** No lottery for a different campsite. */
    @Test
    fun noLotteryForADifferentCampsite() {
        assertNull(findActiveLottery(listOf(lottery(campsiteId = "c2")), "c1", now))
    }

    /** Skips lotteries that do not match and picks the open one. */
    @Test
    fun skipsLotteriesThatDoNotMatchAndPicksTheOpenOne() {
        val other = lottery(id = "l1", campsiteId = "c2")
        val mine = lottery(id = "l2", campsiteId = "c1")
        assertSame(mine, findActiveLottery(listOf(other, mine), "c1", now))
    }

    /** Finds a lottery that covers several campsites. */
    @Test
    fun findsALotteryThatCoversSeveralCampsites() {
        val multi = Lottery(
            id = "l3",
            campsiteIds = mutableListOf("c1", "c2"),
            registrationStart = day,
            registrationEnd = 10 * day,
        )
        assertSame(multi, findActiveLottery(listOf(multi), "c2", now))
    }

    /** No lottery when there are none. */
    @Test
    fun noLotteryWhenThereAreNone() {
        assertNull(findActiveLottery(emptyList(), "c1", now))
    }
}
