package com.example.spinach

import com.google.firebase.firestore.DocumentId

/**
 * Whether a reservation is active, was cancelled by the entrant, or was rejected by the owner.
 * Past is not stored. An ACTIVE reservation is past once its last date is before today.
 */
enum class ReservationStatus { ACTIVE, CANCELLED, REJECTED }

/**
 * An entrant's reservation of a campsite. campsiteName and ownerId are copied onto the
 * reservation so an owner's list needs one query.
 *
 * @property id The Firestore document id.
 * @property campsiteId The id of the reserved campsite.
 * @property campsiteName The name of the reserved campsite.
 * @property lotteryId The id of the lottery the entrant won.
 * @property entrantId The id of the entrant.
 * @property ownerId The id of the campsite's owner.
 * @property dates Epoch millis at UTC midnight of each reserved day.
 * @property status Whether it is active, cancelled or rejected.
 * @property rulesAcknowledged Whether the entrant confirmed that they read the campsite's rules.
 * @property createdAt When it was made, in epoch millis.
 */
class Reservation(
    @DocumentId var id: String = "",
    var campsiteId: String = "",
    var campsiteName: String = "",
    var lotteryId: String = "",
    var entrantId: String = "",
    var ownerId: String = "",
    var dates: MutableList<Long> = mutableListOf(),
    var status: ReservationStatus = ReservationStatus.ACTIVE,
    var rulesAcknowledged: Boolean = false,
    var createdAt: Long = 0L,
)