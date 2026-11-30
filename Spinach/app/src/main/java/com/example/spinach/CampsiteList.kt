package com.example.spinach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.spinach.ui.AppIcon
import com.example.spinach.ui.CampsitePhoto
import com.example.spinach.ui.IconLine
import com.example.spinach.ui.Pill
import com.example.spinach.ui.PillTone
import com.example.spinach.ui.SpinachCard




/**
 * CampsiteList
 * A scrollable list of campsites. Each item shows the campsite's name, location,
 * maximum occupancy and rating (the average of its ratings, or "Unrated" when it has none).
 * Tapping an item calls onCampsiteClick with that campsite's id so the details can be opened.
 *
 * To cover:
 * - US 01.01.03 As an entrant, I want to see a list of campsites based on my filters.
 * - US 01.01.04 As an entrant, I want to see campsite summary information including name, location, maximum occupancy, and rating.
 *
 * @param campsites The campsites to show.
 * @param onCampsiteClick Called with the id of the campsite that was tapped.
 * @param modifier Modifier for the list.
 */
@Composable
fun CampsiteList(
    campsites: List<Campsite>,
    onCampsiteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(campsites, key = { it.id }) { c -> CampsiteCard(c, onClick = { onCampsiteClick(c.id) }) }
    }
}

/** A campsite's summary (US 01.01.04). Also used for the owner's campsites (US 02.03.01). */
@Composable
fun CampsiteCard(campsite: Campsite, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SpinachCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        CampsitePhoto(
            campsite = campsite,
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
        )
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                campsite.name.ifEmpty { "Unnamed campsite" },
                style = MaterialTheme.typography.titleMedium,
            )
            if (campsite.location.isNotBlank()) {
                IconLine(AppIcon.Vector(Icons.Filled.LocationOn), campsite.location)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Pill(ratingLabel(campsite), tone = PillTone.AMBER)
                Pill("Max occupancy: ${campsite.maxOccupancy}", tone = PillTone.GREEN)
            }
        }
    }
}
