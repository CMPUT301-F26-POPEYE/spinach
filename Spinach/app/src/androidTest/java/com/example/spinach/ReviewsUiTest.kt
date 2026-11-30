package com.example.spinach

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.spinach.ui.ReviewsContent
import com.example.spinach.ui.theme.SpinachTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "only show campsite details and then reviews are in another page"

/** Tests the reviews on a device (US 01.13.01 and US 01.13.02). */
@RunWith(AndroidJUnit4::class)
class ReviewsUiTest {

    /** Shows the screens and taps on them. */
    @get:Rule
    val compose = createComposeRule()

    /** The chosen rating. */
    private var rating by mutableIntStateOf(0)
    /** The comment typed in. */
    private var comment by mutableStateOf("")
    /** How many times the review was submitted. */
    private var submitted = 0

    /** Shows the reviews section with these reviews. */
    private fun show(reviews: List<Review>) = compose.setContent {
        SpinachTheme {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ReviewsContent(
                    campsite = Campsite(id = "c1", name = "Lakeside", ratings = mutableListOf(4.0, 5.0)),
                    reviews = reviews,
                    entrantId = "me",
                    rating = rating,
                    onRatingChange = { rating = it },
                    comment = comment,
                    onCommentChange = { comment = it },
                    postedComment = "",
                    busy = false,
                    message = "",
                    onSubmit = { submitted++ },
                )
            }
        }
    }

    /** Submit needs a star rating. */
    @Test
    fun submitNeedsAStarRating() {
        show(emptyList())
        compose.onNodeWithText("Submit review").assertIsNotEnabled()

        compose.onNodeWithContentDescription("4 stars").performClick()
        compose.onNodeWithText("Submit review").assertIsEnabled().performClick()

        compose.runOnIdle {
            assertEquals(4, rating)
            assertEquals(1, submitted)
        }
    }

    /** Each review shows its stars and comment. */
    @Test
    fun eachReviewShowsItsStarsAndComment() {
        show(
            listOf(
                Review(id = "a", authorId = "a", rating = 5, comment = "Great view"),
                Review(id = "me", authorId = "me", rating = 2, comment = "Too noisy"),
            ),
        )
        compose.onNodeWithText("★ 4.5 from 2 ratings").assertIsDisplayed()
        for (text in listOf("You", "Too noisy", "Great view")) {
            compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("5 out of 5 stars").assertExists()
    }
}
