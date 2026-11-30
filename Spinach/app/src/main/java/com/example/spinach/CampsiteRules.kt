package com.example.spinach

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * US 02.11.01: the rules and policies an owner writes for one campsite.
 * Stored in the "campsiteRules" collection, one document per campsite, with the campsite id as the document id.
 *
 * @property id The document id, which is the campsite's id.
 * @property ownerId The id of the owner who wrote the rules.
 * @property text The rules.
 * @property updatedAt When the rules were last saved, in epoch millis.
 */
class CampsiteRules(
    @DocumentId var id: String = "",
    var ownerId: String = "",
    var text: String = "",
    var updatedAt: Long = 0L,
)

/** Plain functions for campsite rules, no Firebase, so JUnit can test them (US 02.11.01). */
object RulesPolicy {

    /** The most characters the rules can have. */
    const val MAX_LENGTH = 2000

    /** Why these rules can't be saved, or null if they can. */
    fun error(text: String): String? =
        if (text.length > MAX_LENGTH) "Rules must be $MAX_LENGTH characters or fewer" else null

    /**
     * A campsite with no rules needs no confirmation. Otherwise the entrant must tick the box.
     * The reservation flow (US 01.04.x) should only save a reservation when this is true.
     */
    fun canConfirm(rulesText: String, acknowledged: Boolean): Boolean =
        rulesText.isBlank() || acknowledged
}

/** Reads and saves campsite rules in Firestore (US 02.11.01). */
class CampsiteRulesRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    /**
     * Listens to a campsite's rules. Null means no rules yet. Call remove() when the screen goes away.
     * Also used by the entrant side to read the rules before reserving.
     */
    fun listen(campsiteId: String, onResult: (CampsiteRules?) -> Unit): ListenerRegistration =
        db.collection("campsiteRules").document(campsiteId)
            .addSnapshotListener { snapshot, _ ->
                onResult(snapshot?.toObject(CampsiteRules::class.java))
            }

    /** Saves a campsite's rules. Fails if they are too long or ownerId does not own the campsite. */
    fun save(campsiteId: String, ownerId: String, text: String, onDone: (Result<Unit>) -> Unit) {
        val error = RulesPolicy.error(text)
        if (error != null) {
            onDone(Result.failure(Exception(error)))
            return
        }
        db.collection("campsites").document(campsiteId).get()
            .addOnSuccessListener { campsite ->
                if (campsite.getString("ownerId") != ownerId) {
                    onDone(Result.failure(Exception("Only the campsite owner can set the rules")))
                    return@addOnSuccessListener
                }
                db.collection("campsiteRules").document(campsiteId)
                    .set(CampsiteRules(ownerId = ownerId, text = text.trim(), updatedAt = System.currentTimeMillis()))
                    .addOnSuccessListener { onDone(Result.success(Unit)) }
                    .addOnFailureListener { onDone(Result.failure(it)) }
            }
            .addOnFailureListener { onDone(Result.failure(it)) }
    }
}
