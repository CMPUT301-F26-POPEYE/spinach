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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * CampsiteDetailsScreen
 * A full page with all the details of a campsite and, when the campsite has an active lottery,
 * its lottery information. The button at the bottom joins the lottery's waiting list,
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
 *
 *
 * @param campsite The campsite to show.
 * @param onBack Called when the entrant goes back to the search list (back button or system back).
 * @param modifier The modifier for the screen's layout.
 */
@Composable
fun CampsiteDetailsScreen(
    campsite: Campsite,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val entrantId = remember { deviceEntrantId(context) }

    var lottery by remember { mutableStateOf<Lottery?>(null) }
    var checked by remember { mutableStateOf(false) } // finished looking for an active lottery
    var joined by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val reviewRepository = remember { ReviewRepository() }
    val campsiteRepository = remember { CampsiteRepository() }

    var myRating by remember(campsite.id) { mutableStateOf(0) }
    var currentCampsite by remember(campsite.id) { mutableStateOf(campsite) }
    var savingRating by remember { mutableStateOf(false) }
    var reviewText by remember(campsite.id) { mutableStateOf("") }
    var savingReview by remember { mutableStateOf(false) }

    // System back gesture/button returns to the list instead of closing the app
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

    // US 01.13.01: Load the entrant's previous rating and review
    LaunchedEffect(campsite.id, entrantId) {
        try {
            myRating = reviewRepository.getMyRating(campsite.id, entrantId)
            reviewText = reviewRepository.getMyReview(campsite.id, entrantId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = e.message ?: "Could not load rating or review"
        }
    }

    val l = lottery

    Column(modifier = modifier.fillMaxSize()) {
        // Top bar: back button + campsite name
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(onClick = onBack) { Text("← Back To Campsites") }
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

            // US 01.13.01: Rating section
            Text("")
            Text("Rate this campsite")

            Row {
                (1..5).forEach { star ->
                    TextButton(onClick = { myRating = star }) {
                        Text(if (star <= myRating) "★" else "☆")
                    }
                }
            }

            Text(
                if (myRating == 0) "Select a rating from 1 to 5"
                else "Your rating: $myRating / 5"
            )

            Button(
                enabled = myRating in 1..5 && !savingRating,
                onClick = {
                    savingRating = true
                    scope.launch {
                        try {
                            reviewRepository.saveRating(campsite.id, entrantId, myRating)
                            currentCampsite =
                                campsiteRepository.getCampsite(campsite.id) ?: currentCampsite
                            message = "Rating saved!"
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            message = e.message ?: "Could not save rating"
                        } finally {
                            savingRating = false
                        }
                    }
                }
            ) {
                Text(if (savingRating) "Saving..." else "Save rating")
            }

            // US 01.13.02: Let entrants write a campsite review
            Text("")
            Text("Write a review")

            OutlinedTextField(
                value = reviewText,
                onValueChange = { reviewText = it },
                label = { Text("Your review") },
                placeholder = { Text("What did you think of this campsite?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )

            Button(
                enabled = reviewText.isNotBlank() && !savingReview,
                onClick = {
                    savingReview = true
                    scope.launch {
                        try {
                            reviewRepository.saveReview(campsite.id, entrantId, reviewText)
                            currentCampsite =
                                campsiteRepository.getCampsite(campsite.id) ?: currentCampsite
                            message = "Review submitted!"
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            message = e.message ?: "Could not save review"
                        } finally {
                            savingReview = false
                        }
                    }
                }
            ) {
                Text(if (savingReview) "Submitting..." else "Submit review")
            }

            if (l != null) lotteryLines(l).forEach { Text(it) }
            message?.let {
                Text("")
                Text(it)
            }
        }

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