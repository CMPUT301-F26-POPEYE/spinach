package com.example.spinach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.spinach.ui.ReviewsSection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * CampsiteDetailsScreen
 * A full page with all the details of a campsite and, when the campsite has an active lottery,
 * its lottery information. Its ratings and reviews are at the end. The button at the bottom joins the lottery's waiting list,
 * or leaves it if the entrant is already on it.
 *
 * To cover:
 * - US 01.01.05 As an entrant, I want to see details of a campsite.
 * - US 01.01.06 As an entrant, I want to join an active lottery from the campsite details screen.
 * - US 01.02.01 As an entrant, I want to join the waiting list for a campsite lottery.
 * - US 01.02.02 As an entrant, I want to leave the waiting list for a campsite lottery.
 * - US 01.13.01: Rate a campsite.
 * - US 01.13.02: Write a campsite review.
 *
 *  Rating and review functionality developed with the help of ChatGPT, OpenAI, "CMPUT 301 Campsite Ratings and Reviews", November 29, 2026.
 *  It is now in ReviewsSection, which also has its other AI citations.
 *
 * @param campsite The campsite to show.
 * @param onBack Called when the entrant goes back (back button or system back).
 * @param modifier The modifier for the screen's layout.
 * @param onCampsiteChanged Called with the updated campsite after the entrant saves a review.
 * @param backLabel The back button's text, which says where it goes.
 */
@Composable
fun CampsiteDetailsScreen(
    campsite: Campsite,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCampsiteChanged: (Campsite) -> Unit = {},
    backLabel: String = "← Back To Campsites",
) {
    val context = LocalContext.current
    val entrantId = remember { deviceEntrantId(context) }

    var lottery by remember { mutableStateOf<Lottery?>(null) }
    var checked by remember { mutableStateOf(false) } // finished looking for an active lottery
    var joined by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Replaced after a review is saved, to show the new average rating
    var currentCampsite by remember(campsite.id) { mutableStateOf(campsite) }

    // System back gesture/button does the same as the back button instead of leaving the screen
    BackHandler(onBack = onBack)

    LaunchedEffect(campsite.id) {
        try {
            lottery = getActiveLottery(campsite.id)
            joined = lottery?.waitlist?.contains(entrantId) == true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = e.message
        }
        checked = true
    }

    val l = lottery

    Column(modifier = modifier.fillMaxSize()) {
        // Top bar: back button + campsite name
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(onClick = onBack) { Text(backLabel) }
        }
        Text(
            text = campsite.name,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // Scrollable details; weight(1f) leaves room for the bottom button
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            detailLines(currentCampsite).forEach { Text(it) }

            if (l != null) lotteryLines(l).forEach { Text(it) }

            // US 01.13.01 and US 01.13.02
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            ReviewsSection(
                campsite = currentCampsite,
                entrantId = entrantId,
                onCampsiteChanged = {
                    currentCampsite = it
                    onCampsiteChanged(it)
                },
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }

        // Outside the scrolling part, so it can be seen from anywhere on the page
        message?.let { Text(it, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }

        // US 01.01.06: only shows when an active lottery includes this campsite.
        // Joins the waiting list, or leaves it when the entrant is already on it.
        if (l != null) {
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                if (joined) {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                try {
                                    leaveLottery(l.id, entrantId)
                                    joined = false
                                    message = "You left the lottery's waiting list"
                                    runCatching { getActiveLottery(campsite.id) }.getOrNull()?.let { lottery = it }
                                } catch (e: Exception) {
                                    message = e.message ?: "Could not leave the lottery"
                                }
                            }
                        },
                    ) { Text("Leave lottery") }
                } else {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = canJoin(joined, l),
                        onClick = {
                            scope.launch {
                                try {
                                    joinLottery(l.id, entrantId)
                                    joined = true
                                    message = "You joined the lottery's waiting list!"
                                    runCatching { getActiveLottery(campsite.id) }.getOrNull()?.let { lottery = it }
                                } catch (e: Exception) {
                                    message = e.message ?: "Could not join the lottery"
                                }
                            }
                        },
                    ) { Text(joinButtonLabel(checked, joined, l)) }
                }
            }
        }
    }
}