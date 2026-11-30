package com.example.spinach

import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot

/**
 * Everything the admin screens read and change.
 * Being an admin means a document exists at admins/{userId}. Create it by hand in the Firebase console.
 * The app only hides the admin screens from other people. Real protection needs Firestore security rules.
 */
class AdminRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    /** Checks whether the user is listed as an admin. Reports false if the check fails. */
    fun isAdmin(userId: String, onDone: (Boolean) -> Unit) {
        db.collection("admins").document(userId).get()
            .addOnSuccessListener { onDone(it.exists()) }
            .addOnFailureListener { onDone(false) }
    }

    /**
     * Listens to every campsite. Call remove() when the screen goes away.
     * US 03.04.01 and US 03.03.01 read the campsites, US 03.06.01 reads their images.
     */
    fun listenCampsites(
        onResult: (List<Campsite>) -> Unit,
        onError: (Exception) -> Unit,
    ): ListenerRegistration =
        db.collection("campsites").addSnapshotListener { snapshot, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }
            onResult(snapshot?.toObjects(Campsite::class.java).orEmpty())
        }



    /**
     * US 03.09.01 and US 03.10.01
     *
     * Listens for ratings and reviews belonging to one campsite.
     * The admin screen updates automatically when the data changes.
     *
     * @param campsiteId ID of the campsite being moderated.
     * @param onResult Returns the campsite's ratings and reviews.
     * @param onError Called when Firestore cannot load the data.
     * @return Listener that should be removed when the screen closes.
     *
     * Created with the help of ChatGPT, OpenAI,
     * "CMPUT 301 Admin Ratings and Reviews",
     * November 28, 2026.
     */
    fun listenCampsiteReviews(
        campsiteId: String,
        onResult: (List<Review>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("campsites")
            .document(campsiteId)
            .collection("reviews") // Reviews belonging to this campsite
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error) // Report Firebase errors
                    return@addSnapshotListener
                }

                // Convert Firestore documents into Review objects
                onResult(
                    snapshot?.toObjects(Review::class.java).orEmpty()
                )
            }
    }




    /**
     * US 03.09.01
     *
     * Removes an inappropriate campsite rating.
     * The numerical rating is removed from the campsite average,
     * while the entrant's written review is preserved.
     *
     * Both Firestore documents are updated in one transaction.
     *
     * @param campsiteId ID of the campsite.
     * @param reviewId ID of the review being moderated.
     * @param onDone Returns success or an error.
     *
     * Created with the help of ChatGPT, OpenAI,
     * "CMPUT 301 Admin Ratings and Reviews",
     * November 28, 2026.
     */
    fun removeRating(
        campsiteId: String,
        reviewId: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        // Make sure we have valid document IDs
        if (campsiteId.isBlank() || reviewId.isBlank()) {
            onDone(
                Result.failure(
                    IllegalArgumentException("Missing campsite or review ID")
                )
            )
            return
        }

        // Reference to the campsite document
        val campsiteRef = db.collection("campsites")
            .document(campsiteId)

        // Reference to the entrant's individual review
        val reviewRef = campsiteRef.collection("reviews")
            .document(reviewId)

        db.runTransaction { transaction ->

            // Load the campsite and its saved ratings
            val campsite = transaction.get(campsiteRef)
                .toObject(Campsite::class.java)
                ?: throw IllegalArgumentException("Campsite not found")

            // Load the specific rating selected by the admin
            val review = transaction.get(reviewRef)
                .toObject(Review::class.java)
                ?: throw IllegalArgumentException("Rating not found")

            // A rating of 0 means it has already been removed
            if (review.rating !in 1..5) {
                throw IllegalArgumentException(
                    "This rating has already been removed"
                )
            }

            // Copy the campsite's current rating list
            val ratings = campsite.ratings.toMutableList()

            // Remove one matching score, not every identical score
            val removed = ratings.remove(review.rating.toDouble())

            if (!removed) {
                throw IllegalStateException(
                    "Rating missing from campsite summary"
                )
            }

            // Update the campsite average data
            transaction.update(campsiteRef, "ratings", ratings)

            // Clear the rating but keep the written review
            transaction.update(reviewRef, "rating", 0)

            Unit
        }
            .addOnSuccessListener {onDone(Result.success(Unit)) // Rating removed
            }
            .addOnFailureListener {onDone(Result.failure(it)) // Show Firebase error
            }
    }


    /**
     * US 03.10.01
     *
     * Removes an inappropriate written campsite review.
     * The review's text is deleted, but the entrant's numerical
     * rating remains unchanged.
     *
     * Both Firestore documents are updated in one transaction.
     *
     * @param campsiteId ID of the campsite.
     * @param reviewId ID of the review being moderated.
     * @param onDone Returns success or an error.
     *
     * Created with the help of ChatGPT, OpenAI,
     * "CMPUT 301 Admin Ratings and Reviews",
     * November 28, 2026.
     */
    fun removeReview(
        campsiteId: String,
        reviewId: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        // Check that both IDs are provided
        if (campsiteId.isBlank() || reviewId.isBlank()) {
            onDone(
                Result.failure(
                    IllegalArgumentException("Missing campsite or review ID")
                )
            )
            return
        }

        // Find the campsite document
        val campsiteRef = db.collection("campsites")
            .document(campsiteId)

        // Find the review document
        val reviewRef = campsiteRef.collection("reviews")
            .document(reviewId)

        db.runTransaction { transaction ->

            // Read campsite information
            val campsite = transaction.get(campsiteRef)
                .toObject(Campsite::class.java)
                ?: throw IllegalArgumentException("Campsite not found")

            // Read the review selected by the admin
            val review = transaction.get(reviewRef)
                .toObject(Review::class.java)
                ?: throw IllegalArgumentException("Review not found")

            // Do not remove an already empty review
            if (review.comment.isBlank()) {
                throw IllegalArgumentException(
                    "This review has already been removed"
                )
            }

            // Make a copy of the existing written reviews
            val comments = campsite.reviews.toMutableList()

            // Remove only one matching comment
            val removed = comments.remove(review.comment)

            if (!removed) {
                throw IllegalStateException(
                    "Review missing from campsite summary"
                )
            }

            // Update the campsite's list of comments
            transaction.update(campsiteRef, "reviews", comments)

            // Clear the comment without changing its rating
            transaction.update(reviewRef, "comment", "")

            Unit
        }
            .addOnSuccessListener {
                onDone(Result.success(Unit)) // Review removed
            }
            .addOnFailureListener {
                onDone(Result.failure(it)) // Report failure
            }
    }


    /** US 03.05.01: listens to every profile. Call remove() when the screen goes away. */
    fun listenProfiles(
        onResult: (List<ProfileSummary>) -> Unit,
        onError: (Exception) -> Unit,
    ): ListenerRegistration =
        db.collection("users").addSnapshotListener { snapshot, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }
            onResult(
                snapshot?.documents.orEmpty().map {
                    ProfileSummary(
                        id = it.id,
                        name = it.getString("name").orEmpty(),
                        email = it.getString("email").orEmpty(),
                        phone = it.getString("phoneNumber").orEmpty(),
                    )
                },
            )
        }

    /** US 03.01.01: deletes the campsite's document. */
    fun deleteCampsite(campsiteId: String, onDone: (Result<Unit>) -> Unit) =
        finish(db.collection("campsites").document(campsiteId).delete(), onDone)

    /** US 03.02.01: removes the profile document. The sign-in account itself stays. */
    fun deleteProfile(userId: String, onDone: (Result<Unit>) -> Unit) =
        finish(db.collection("users").document(userId).delete(), onDone)

    /** US 03.03.01: takes the image off the campsite. */
    fun removeImage(campsiteId: String, url: String, onDone: (Result<Unit>) -> Unit) =
        finish(
            db.collection("campsites").document(campsiteId)
                .update("images", FieldValue.arrayRemove(url)),
            onDone,
        )

    /** US 03.07.01: deletes the owner's profile, campsites and lotteries. */
    fun removeOwner(ownerId: String, onDone: (Result<Unit>) -> Unit) {
        if (ownerId.isBlank()) {
            onDone(Result.failure(Exception("This campsite has no owner id")))
            return
        }
        Tasks.whenAllSuccess<QuerySnapshot>(
            db.collection("campsites").whereEqualTo("ownerId", ownerId).get(),
            db.collection("lotteries").whereEqualTo("ownerId", ownerId).get(),
        )
            .addOnSuccessListener { results ->
                val refs: List<DocumentReference> =
                    results.flatMap { snapshot -> snapshot.documents.map { it.reference } } +
                        db.collection("users").document(ownerId)
                val tasks = refs.chunked(400).map { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    batch.commit()
                }
                Tasks.whenAll(tasks)
                    .addOnSuccessListener { onDone(Result.success(Unit)) }
                    .addOnFailureListener { onDone(Result.failure(it)) }
            }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    /** Reports to [onDone] whether [task] worked. */
    private fun finish(task: com.google.android.gms.tasks.Task<Void>, onDone: (Result<Unit>) -> Unit) {
        task.addOnSuccessListener { onDone(Result.success(Unit)) }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }
}
