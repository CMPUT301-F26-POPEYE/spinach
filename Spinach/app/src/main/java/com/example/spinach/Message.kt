package com.example.spinach

import com.google.firebase.firestore.DocumentId

/**
 * A message about a reservation, either from the campsite owner to the entrant (US 02.12.01) or
 * from the entrant to the owner (US 01.14.01). Stored in the "messages" collection. The admin
 * log (US 03.12.01) reads the same collection.
 *
 * @property id The Firestore document id.
 * @property senderId The id of the user who sent the message.
 * @property recipientId The id of the user it was sent to.
 * @property reservationId The id of the reservation it is about.
 * @property campsiteId The id of the reserved campsite.
 * @property campsiteName The name of the reserved campsite.
 * @property text The message.
 * @property createdAt When it was sent, in epoch millis.
 */
class Message(
    @DocumentId var id: String = "",
    var senderId: String = "",
    var recipientId: String = "",
    var reservationId: String = "",
    var campsiteId: String = "",
    var campsiteName: String = "",
    var text: String = "",
    var createdAt: Long = 0L,
)
