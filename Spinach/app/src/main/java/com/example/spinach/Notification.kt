package com.example.spinach

import com.google.firebase.firestore.DocumentId

/**
 * A message from an owner to one entrant. Stored in the "notifications" collection.
 *
 * @property id The Firestore document id.
 * @property recipientId The id of the entrant it was sent to.
 * @property senderId The id of the user who sent it.
 * @property lotteryId The id of the lottery it is about.
 * @property message The text of the notification.
 * @property createdAt When it was sent, in epoch millis.
 * @property read Whether the entrant has read it.
 */
class Notification(
    @DocumentId var id: String = "",
    var recipientId: String = "",
    var senderId: String = "",
    var lotteryId: String = "",
    var message: String = "",
    var createdAt: Long = 0L,
    var read: Boolean = false,
)