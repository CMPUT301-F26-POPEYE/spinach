package com.example.spinach

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import com.example.spinach.ui.AppIcon
import com.example.spinach.ui.EmptyState
import com.example.spinach.ui.PageTitle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

/** Shown when no campsite matches the search and filters. */
private const val NO_RESULTS = "Sorry, There doesn't seem to be anything matching your search."


/**
 * SearchScreen
 * The entrant's search screen. Flow: search bar -> searchCampsites -> filterCampsites (popup filters)
 * -> CampsiteList (summaries) -> tap an item -> CampsiteDetailsScreen (details, joining the lottery
 * waiting list, and reviews).
 * The list is loaded again whenever the query or the applied filters change.
 *
 * The page functionality was modified with the use of Claude using the prompt 'how would i wire this page instead of the popup'
 *
 * To cover:
 * - US 01.01.01 As an entrant, I want to search for campsites.
 * - US 01.01.02 As an entrant, I want to filter campsites by location, date, and number of guests.
 * - US 01.01.03 As an entrant, I want to see a list of campsites based on my filters.
 * - US 01.01.04 As an entrant, I want to see campsite summary information including name, location, maximum occupancy, and rating.
 * - US 01.01.05 As an entrant, I want to see details of a campsite.
 * - US 01.01.06 As an entrant, I want to join an active lottery from the campsite details screen.
 * - US 01.02.01 As an entrant, I want to join the waiting list for a campsite lottery.
 *
 * @param modifier The modifier for the screen's layout.
 * @param onScanQr Called when the entrant wants to scan a campsite's QR code (US 01.12.01).
 */
@Composable
fun SearchScreen(modifier: Modifier = Modifier.Companion, onScanQr: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(CampsiteFilters()) }
    var results by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Campsite?>(null) }

    // Runs on first display and again whenever the query or the applied filters change (the old run is cancelled).
    LaunchedEffect(query, filters) {
        try {
            results = filterCampsites(
                searchCampsites(query),
                filters.location,
                filters.startDate,
                filters.endDate,
                filters.guests,
            )
            message = if (results.isEmpty()) NO_RESULTS else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            results = emptyList()
            message = e.message ?: "Could not load campsites"
        }
    }
    val current = selected
    if (current != null) {
        // Full page instead of a popup
        CampsiteDetailsScreen(
            campsite = current,
            onBack = { selected = null },
            // keeps the average rating in the list up to date
            onCampsiteChanged = { updated ->
                results = results.map { if (it.id == updated.id) updated else it }
            },
            modifier = modifier,
        )
    } else {
        Column(modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
            PageTitle("Find your campsite", subtitle = "Search, filter and join a lottery")
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search campsites") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = onScanQr) {
                        Icon(painterResource(R.drawable.ic_qr), contentDescription = "Scan a QR code")
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
            FilterChip(
                selected = filters.isActive,
                onClick = { showFilters = true },
                label = { Text(if (filters.isActive) "Filters (on)" else "Filters") },
                modifier = Modifier.padding(top = 4.dp),
            )

            message?.let { EmptyState(AppIcon.Drawable(R.drawable.ic_tent), it) }

            CampsiteList(results, onCampsiteClick = { id -> selected = results.find { it.id == id } })
        }

        if (showFilters) {
            FilterDialog(
                filters = filters,
                onApply = { filters = it; showFilters = false },
                onDismiss = { showFilters = false },
            )
        }
    }
}