package com.example.spinach

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "only show campsite details and then reviews are in another page"

// Plain functions for the campsite reviews, no Firebase, so JUnit can test them (US 01.13.01, US 01.13.02).
object ReviewRules {

    // An admin removes a rating by setting it to 0 and a comment by clearing it, so a review
    // with neither is hidden. The entrant's own review comes first, then ones with a comment.
    fun visible(reviews: List<Review>, entrantId: String): List<Review> =
        reviews
            .filter { it.rating in 1..5 || it.comment.isNotBlank() }
            .sortedWith(
                compareByDescending<Review> { it.authorId == entrantId }
                    .thenByDescending { it.comment.isNotBlank() }
                    .thenByDescending { it.rating },
            )

    // For example "★★★★☆"
    fun stars(rating: Int): String =
        if (rating in 1..5) "★".repeat(rating) + "☆".repeat(5 - rating) else "No rating"

    // For example "★ 4.5 from 2 ratings"
    fun summary(campsite: Campsite): String {
        val count = campsite.ratings.size
        if (count == 0) return ratingLabel(campsite)
        return "${ratingLabel(campsite)} from $count ${if (count == 1) "rating" else "ratings"}"
    }

    // A comment is optional, but one that was already posted can be changed, not cleared
    fun canSubmit(rating: Int, comment: String, postedComment: String): Boolean =
        rating in 1..5 && (comment.isNotBlank() || postedComment.isBlank())
}
