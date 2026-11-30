package com.example.spinach

/** Plain functions, no Firebase, so JUnit can test them. */
object MessageRules {

    /** Why this message can't be sent, or null if it can. */
    fun error(text: String): String? =
        if (text.isBlank()) "Write a message first" else null

    /** An owner can only message the entrant on one of their own reservations. */
    fun canMessage(reservation: Reservation, ownerId: String): Boolean =
        reservation.id.isNotEmpty() &&
            reservation.ownerId == ownerId &&
            reservation.entrantId.isNotBlank()

    /** The messages from newest to oldest. */
    fun newestFirst(messages: List<Message>): List<Message> =
        messages.sortedByDescending { it.createdAt }
}
