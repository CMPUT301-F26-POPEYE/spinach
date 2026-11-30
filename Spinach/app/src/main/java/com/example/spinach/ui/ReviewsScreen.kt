package com.example.spinach.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.AdminRepository
import com.example.spinach.Campsite
import com.example.spinach.CampsiteRepository
import com.example.spinach.Review
import com.example.spinach.ReviewRepository
import com.example.spinach.ReviewRules
import com.example.spinach.ui.theme.SpinachTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "only show campsite details and then reviews are in another page"

/**
 * ReviewsScreen
 * The ratings and reviews of one campsite, opened from its details popup. The entrant's own
 * rating and review are at the top, so they can add or change them.
 *
 * To cover:
 * - US 01.13.01 As an entrant, I want to give a rating for a campsite.
 * - US 01.13.02 As an entrant, I want to post a review for a campsite.
 *
 * Based on the rating and review form that was in CampsiteDetailsDialog, which was developed with
 * the help of ChatGPT, OpenAI, "CMPUT 301 Campsite Ratings and Reviews", November 23, 2026.
 *
 * @param campsite The campsite to show reviews for.
 * @param entrantId The id of the signed-in entrant.
 * @param onCampsiteChanged Called with the updated campsite after a rating or review is saved,
 * so the caller can show the new average.
 */
@Composable
fun ReviewsScreen(
    campsite: Campsite,
    entrantId: String,
    onCampsiteChanged: (Campsite) -> Unit,
    modifier: Modifier = Modifier,
) {
    val repository = remember { ReviewRepository() }
    val scope = rememberCoroutineScope()
    var reviews by remember(campsite.id) { mutableStateOf<List<Review>>(emptyList()) }
    var rating by remember(campsite.id) { mutableIntStateOf(0) }
    var comment by remember(campsite.id) { mutableStateOf("") }
    var postedComment by remember(campsite.id) { mutableStateOf("") }
    // true until the entrant's earlier review has loaded, and while saving
    var busy by remember(campsite.id) { mutableStateOf(true) }
    var message by remember(campsite.id) { mutableStateOf("") }

    // The same list the admin screen uses. Anyone signed in can read it.
    DisposableEffect(campsite.id) {
        val registration = AdminRepository().listenCampsiteReviews(
            campsiteId = campsite.id,
            onResult = { reviews = it },
            onError = { message = it.message ?: "Could not load the reviews" },
        )
        onDispose { registration.remove() }
    }

    // Fill in the entrant's earlier rating and review, so they can change them
    LaunchedEffect(campsite.id, entrantId) {
        try {
            rating = repository.getMyRating(campsite.id, entrantId)
            postedComment = repository.getMyReview(campsite.id, entrantId)
            comment = postedComment
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = e.message ?: "Could not load your review"
        }
        busy = false
    }

    fun submit() {
        busy = true
        message = ""
        scope.launch {
            try {
                // the rating goes first, because a comment can only be added to a saved rating
                repository.saveRating(campsite.id, entrantId, rating)
                if (comment.isNotBlank()) {
                    repository.saveReview(campsite.id, entrantId, comment)
                    postedComment = comment.trim()
                }
                message = "Review saved"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Could not save your review"
            }
            // also after an error, because the rating may have been saved before the comment failed
            try {
                CampsiteRepository().getCampsite(campsite.id)?.let(onCampsiteChanged)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // the new average shows the next time the campsite is loaded
            }
            busy = false
        }
    }

    ReviewsContent(
        campsite = campsite,
        reviews = reviews,
        entrantId = entrantId,
        rating = rating,
        onRatingChange = { rating = it },
        comment = comment,
        onCommentChange = { comment = it },
        postedComment = postedComment,
        busy = busy,
        message = message,
        onSubmit = { submit() },
        modifier = modifier,
    )
}

// No Firebase in here, so it can be previewed and tested.
@Composable
fun ReviewsContent(
    campsite: Campsite,
    reviews: List<Review>,
    entrantId: String,
    rating: Int,
    onRatingChange: (Int) -> Unit,
    comment: String,
    onCommentChange: (String) -> Unit,
    postedComment: String,
    busy: Boolean,
    message: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = remember(reviews, entrantId) { ReviewRules.visible(reviews, entrantId) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                campsite.name.ifEmpty { "Unnamed campsite" },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(ReviewRules.summary(campsite))
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Your review")
                StarPicker(rating = rating, enabled = !busy, onChange = onRatingChange)
                OutlinedTextField(
                    value = comment,
                    onValueChange = onCommentChange,
                    label = { Text("Comment (optional)") },
                    minLines = 3,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = !busy && ReviewRules.canSubmit(rating, comment, postedComment),
                    onClick = onSubmit,
                ) {
                    Text("Submit review")
                }
                if (message.isNotEmpty()) Text(message)
            }
        }

        item { SectionTitle("All reviews") }
        if (visible.isEmpty()) {
            item { Text("No reviews yet") }
        }
        items(visible, key = { it.id }) { review ->
            ReviewCard(review, isMine = review.authorId == entrantId)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .padding(top = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun StarPicker(rating: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    // wraps so all five stars fit at the largest text size
    FlowRow {
        (1..5).forEach { star ->
            TextButton(
                onClick = { onChange(star) },
                enabled = enabled,
                modifier = Modifier.semantics {
                    contentDescription = if (star == 1) "1 star" else "$star stars"
                    selected = star == rating
                },
            ) {
                Text(
                    if (star <= rating) "★" else "☆",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

@Composable
private fun ReviewCard(review: Review, isMine: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (isMine) Text("You", style = MaterialTheme.typography.titleSmall)
            Text(
                ReviewRules.stars(review.rating),
                modifier = Modifier.semantics {
                    contentDescription =
                        if (review.rating in 1..5) "${review.rating} out of 5 stars" else "No rating"
                },
            )
            if (review.comment.isNotBlank()) Text(review.comment)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReviewsPreview() {
    SpinachTheme {
        ReviewsContent(
            campsite = Campsite(id = "c1", name = "Lakeside Site 4", ratings = mutableListOf(4.0, 5.0)),
            reviews = listOf(
                Review(id = "e1", authorId = "e1", rating = 4, comment = "Great view of the lake"),
                Review(id = "e2", authorId = "e2", rating = 5),
            ),
            entrantId = "e1",
            rating = 4,
            onRatingChange = {},
            comment = "Great view of the lake",
            onCommentChange = {},
            postedComment = "Great view of the lake",
            busy = false,
            message = "",
            onSubmit = {},
        )
    }
}
