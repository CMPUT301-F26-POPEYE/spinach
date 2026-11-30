package com.example.spinach

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "i'd also like a page where entrants can see their notifications and the name of the user who sent them, not just the id"

/**
 * EntrantNotificationRepository
 * Entrant side of notifications in Firestore: the notifications an entrant received.
 * Sending is NotificationRepository, and sender names come from UserRepository.loadNames.
 *
 * @param db The Firestore database. Can be replaced in tests.
 */
class EntrantNotificationRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    /**
     * Listens for the notifications sent to one entrant.
     *
     * @param recipientId The entrant's user ID.
     * @param onResult Called with the notifications now and every time they change.
     * @param onError Called if Firestore could not load them.
     * @return The registration to remove() when the screen goes away.
     */
    fun listenForRecipient(
        recipientId: String,
        onResult: (List<Notification>) -> Unit,
        onError: (Exception) -> Unit,
    ): ListenerRegistration =
        db.collection(NOTIFICATIONS).whereEqualTo("recipientId", recipientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                onResult(snapshot?.toObjects(Notification::class.java).orEmpty())
            }

    /**
     * Marks notifications as read. Only the read field changes, which is all the Firestore
     * rules let a recipient change. A failure is ignored, so they stay unread.
     *
     * @param ids The IDs of the notifications to mark.
     */
    fun markRead(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val batch = db.batch()
        ids.forEach { batch.update(db.collection(NOTIFICATIONS).document(it), "read", true) }
        batch.commit()
    }

    companion object {
        /** Name of the Firestore collection of notifications. */
        private const val NOTIFICATIONS = "notifications"
    }
}
