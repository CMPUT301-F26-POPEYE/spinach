package com.example.spinach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "only show campsite details and then reviews are in another page"

/** Tests which reviews are shown and which can be submitted (US 01.13.01, US 01.13.02). */
class ReviewRulesTest {

    /** A review by this author. */
    private fun review(author: String, rating: Int, comment: String = "") =
        Review(id = author, campsiteId = "c1", authorId = author, rating = rating, comment = comment)

    /**
     * Review with nothing left is hidden.
     * US 03.09.01 and US 03.10.01: content an admin removed must not show up here.
     */
    @Test
    fun reviewWithNothingLeftIsHidden() {
        val reviews = listOf(review("a", 0), review("b", 0, "Nice"), review("c", 4))
        assertEquals(listOf("b", "c"), ReviewRules.visible(reviews, "me").map { it.id })
    }

    /** Own review is first then comments then highest rating. */
    @Test
    fun ownReviewIsFirstThenCommentsThenHighestRating() {
        val reviews = listOf(
            review("noComment", 5),
            review("low", 2, "Noisy"),
            review("high", 5, "Great"),
            review("me", 1),
        )
        assertEquals(
            listOf("me", "high", "low", "noComment"),
            ReviewRules.visible(reviews, "me").map { it.id },
        )
    }

    /** Stars match the rating. */
    @Test
    fun starsMatchTheRating() {
        assertEquals("★☆☆☆☆", ReviewRules.stars(1))
        assertEquals("★★★★★", ReviewRules.stars(5))
        assertEquals("No rating", ReviewRules.stars(0))
    }

    /** Summary shows the average and count. */
    @Test
    fun summaryShowsTheAverageAndCount() {
        assertEquals("Unrated", ReviewRules.summary(Campsite()))
        assertEquals("★ 4.0 from 1 rating", ReviewRules.summary(Campsite(ratings = mutableListOf(4.0))))
        assertEquals("★ 4.5 from 2 ratings", ReviewRules.summary(Campsite(ratings = mutableListOf(4.0, 5.0))))
    }

    /** Rating is needed and comment is optional. */
    @Test
    fun ratingIsNeededAndCommentIsOptional() {
        assertFalse(ReviewRules.canSubmit(0, "Great", ""))
        assertTrue(ReviewRules.canSubmit(4, "", ""))
        assertTrue(ReviewRules.canSubmit(4, "Great", ""))
    }

    /** Posted comment can be changed but not cleared. */
    @Test
    fun postedCommentCanBeChangedButNotCleared() {
        assertTrue(ReviewRules.canSubmit(4, "Even better", "Great"))
        assertFalse(ReviewRules.canSubmit(4, " ", "Great"))
    }
}
