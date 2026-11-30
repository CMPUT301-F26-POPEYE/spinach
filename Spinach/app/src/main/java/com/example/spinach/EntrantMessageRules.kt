package com.example.spinach


/**
 * EntrantMessageRules
 * Plain functions, no Firebase, so JUnit can test them.
 * The owner's side of messaging (US 02.12.01) is in MessageRules.kt, this is the entrant's side.
 *
 * To cover:
 * - US 01.14.01 As an entrant, I want to message the campsite owner for a reservation that I have.
 */
object EntrantMessageRules {

    /**
     * Whether the entrant may message the owner about this reservation.
     *
     * @param reservation The reservation the message is about.
     * @param entrantId The id of the entrant who wants to send the message.
     * @return `true` only if the reservation is saved, has an owner and belongs to the entrant.
     */
    fun canMessage(reservation: Reservation, entrantId: String): Boolean =
        reservation.id.isNotEmpty() &&
                reservation.ownerId.isNotBlank() &&
                entrantId.isNotBlank() &&
                reservation.entrantId == entrantId

    /**
     * Why the message cannot be sent.
     *
     * @param reservation The reservation the message is about.
     * @param entrantId The id of the entrant sending the message.
     * @param text The message text.
     * @return An error message, or `null` when the message can be sent.
     */
    fun sendError(reservation: Reservation, entrantId: String, text: String): String? {
        // empty message first, same wording as the owner's side
        MessageRules.error(text)?.let { return it }
        if (!canMessage(reservation, entrantId)) {
            return "You can only message the owner about your own reservations"
        }
        return null
    }

    /**
     * Builds the message to save. It is linked to the reservation and sent to the campsite's owner.
     *
     * @param reservation The reservation the message is about.
     * @param entrantId The id of the entrant sending the message.
     * @param text The message text, trimmed before it is saved.
     * @param now The time the message is sent, in epoch millis.
     * @return The new [Message].
     */
    fun buildMessage(reservation: Reservation, entrantId: String, text: String, now: Long): Message =
        Message(
            senderId = entrantId,
            recipientId = reservation.ownerId,
            reservationId = reservation.id,
            campsiteId = reservation.campsiteId,
            campsiteName = reservation.campsiteName,
            text = text.trim(),
            createdAt = now,
        )
}
