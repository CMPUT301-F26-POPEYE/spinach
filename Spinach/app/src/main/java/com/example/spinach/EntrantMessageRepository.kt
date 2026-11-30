package com.example.spinach

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

// This code was produced partly by Claude Sonnet 5.5, 29/11/2026 over the prompt
// "Proof-read and help me with this US 01.14.01 reccomend me any changes".

/**
 * EntrantMessageRepository
 * Saves the messages an entrant sends to a campsite owner.
 * They go in the same "messages" collection as MessageRepository, so the admin log (US 03.12.01) shows them.
 *
 * To cover:
 * - US 01.14.01 As an entrant, I want to message the campsite owner for a reservation that I have.
 *
 * @param db The Firestore instance, a parameter so it can be replaced in tests.
 */
class EntrantMessageRepository(
    db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    /** The Firestore collection of messages. */
    private val messages = db.collection("messages")

    /**
     * Sends a message to the owner of the reservation.
     *
     * @param reservation The reservation the message is about.
     * @param entrantId The id of the entrant sending the message.
     * @param text The message text.
     * @param onDone Called with the new message's id, or with the error.
     */
    fun send(
        reservation: Reservation,
        entrantId: String,
        text: String,
        onDone: (Result<String>) -> Unit,
    ) {
        val error = EntrantMessageRules.sendError(reservation, entrantId, text)
        if (error != null) {
            onDone(Result.failure(Exception(error)))
            return
        }
        val document = messages.document()
        val message = EntrantMessageRules.buildMessage(reservation, entrantId, text, System.currentTimeMillis())
        document.set(message)
            .addOnSuccessListener { onDone(Result.success(document.id)) }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }

    /**
     * Listens for the messages sent to a campsite owner, newest first, so the owner can see them.
     * Call remove() on the result when the screen goes away.
     *
     * @param ownerId The id of the campsite owner.
     * @param onResult Called with the owner's messages every time they change.
     * @param onError Called if the listener fails.
     */
    fun listenForOwner(
        ownerId: String,
        onResult: (List<Message>) -> Unit,
        onError: (Exception) -> Unit,
    ): ListenerRegistration =
        messages.whereEqualTo("recipientId", ownerId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }
            onResult(MessageRules.newestFirst(snapshot?.toObjects(Message::class.java).orEmpty()))
        }
}
