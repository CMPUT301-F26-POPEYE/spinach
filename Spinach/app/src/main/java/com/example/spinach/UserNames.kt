package com.example.spinach

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "for things like sent notifications, I want to be able to see the user's name instead of their ID"

/**
 * UserNames
 * Plain functions (no Firebase, no Android) for showing a user's name instead of their ID,
 * so JUnit can test them (see UserNamesTest). The names are loaded by
 * UserRepository.loadNames.
 */
object UserNames {

    /** Shown while the name is still loading. */
    const val LOADING = "Loading..."

    /** Shown when the user has no name, for example because their profile was deleted. */
    const val UNKNOWN = "Unknown user"

    /**
     * The name to show for a user.
     * @param userId The user's ID.
     * @param names Names loaded so far, by user ID. A blank name means the user wasn't found.
     */
    fun label(userId: String, names: Map<String, String>): String {
        val name = names[userId] ?: return if (userId.isBlank()) UNKNOWN else LOADING
        return name.ifBlank { UNKNOWN }
    }

    /**
     * The users whose names haven't been loaded yet.
     * @param userIds The users being shown.
     * @param loaded The user IDs whose names are already loaded.
     */
    fun missing(userIds: Collection<String>, loaded: Set<String>): Set<String> =
        userIds.filter { it.isNotBlank() && it !in loaded }.toSet()
}
