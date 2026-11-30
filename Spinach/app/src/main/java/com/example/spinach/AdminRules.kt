package com.example.spinach

/**
 * An uploaded image, found through the campsite that holds its URL.
 *
 * @property campsiteId The id of the campsite the image is on.
 * @property campsiteName The name of that campsite.
 * @property url The image's address.
 */
data class ImageRef(val campsiteId: String, val campsiteName: String, val url: String)

/**
 * What the admin sees of a profile. Read from the "users" collection field by field,
 * so it does not depend on the User class.
 *
 * @property id The user's id.
 * @property name The user's name.
 * @property email The user's email.
 * @property phone The user's phone number.
 */
data class ProfileSummary(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
)

/** Plain functions, no Firebase, so JUnit can test them. */
object AdminRules {

    /** US 03.03.01 and US 03.06.01: every image on these campsites, leaving out blank addresses. */
    fun images(campsites: List<Campsite>): List<ImageRef> =
        campsites.flatMap { campsite ->
            campsite.images
                .filter { it.isNotBlank() }
                .map { ImageRef(campsite.id, campsite.name, it) }
        }

    /** Whether any of the fields contains the search text, ignoring case. A blank query matches everything. */
    fun matches(query: String, vararg fields: String): Boolean =
        query.isBlank() || fields.any { it.contains(query.trim(), ignoreCase = true) }
}
