package com.example.spinach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.spinach.UserNames
import com.example.spinach.UserRepository

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "for things like sent notifications, I want to be able to see the user's name instead of their ID"

/**
 * Loads the names of the users a screen shows, so it can show names instead of IDs.
 * Only names not loaded yet are fetched when the list changes. Show each one with
 * UserNames.label, which covers names that are still loading or missing.
 *
 * @param userIds The users the screen shows. Blank IDs are ignored.
 * @return The names loaded so far, by user ID.
 */
@Composable
fun rememberUserNames(userIds: Collection<String>): Map<String, String> {
    val repository = remember { UserRepository() }
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val wanted = userIds.filter { it.isNotBlank() }.toSet()

    LaunchedEffect(wanted) {
        val missing = UserNames.missing(wanted, names.keys)
        if (missing.isNotEmpty()) repository.loadNames(missing) { names = names + it }
    }
    return names
}
