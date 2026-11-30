package com.example.spinach.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.CampsiteRepository
import com.example.spinach.CampsiteRulesRepository
import com.example.spinach.EntrantReservationRepository
import com.example.spinach.EntrantReservationRules
import com.example.spinach.Lottery
import com.example.spinach.Reservation
import com.example.spinach.ReservationQueries
import com.example.spinach.ReservationRepository
import com.example.spinach.ui.theme.SpinachTheme
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.spinach.ExportService

/**
 * ConfirmReservationScreen
 * Lets a lottery winner pick a campsite and dates, accept the rules and confirm the reservation.
 * Dates that are already booked (US 02.06.01) cannot be picked. After saving, the screen shows
 * the confirmation.
 *
 * To cover:
 * - US 01.05.01 As an entrant, I want to receive confirmation of my campsite reservation.
 * - US 01.05.02 As an entrant, I want to receive confirmation of my campsite reservation by either notification or CSV.
 *
 * @param entrantId The id of the signed-in entrant (the Firebase uid, like ownerId).
 * @param lottery The lottery the entrant won.
 */
@Composable
fun ConfirmReservationScreen(
    entrantId: String,
    lottery: Lottery,
    modifier: Modifier = Modifier,
    repository: EntrantReservationRepository = remember { EntrantReservationRepository() },
    ownerReservations: ReservationRepository = remember { ReservationRepository() },
    campsiteRepository: CampsiteRepository = remember { CampsiteRepository() },
) {
    val campsiteIds = remember(lottery) { lottery.campsites().filter { it.isNotBlank() } }
    // every day of the booking period
    val days = remember(lottery) {
        if (lottery.bookingEnd < lottery.bookingStart) {
            emptyList<Long>()
        } else {
            (lottery.bookingStart..lottery.bookingEnd step ReservationQueries.DAY_MILLIS).toList()
        }
    }

    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var campsiteId by remember { mutableStateOf(campsiteIds.firstOrNull().orEmpty()) }
    var booked by remember { mutableStateOf<List<Long>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var rulesAcknowledged by remember { mutableStateOf(false) }
    var rulesText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmation by remember { mutableStateOf<String?>(null) }
    var locations by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var confirmed by remember { mutableStateOf<Reservation?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportService.MIME_TYPE)
    ) { uri ->
        val reservation = confirmed
        if (uri != null && reservation != null) {
            val csv = ExportService.toCsv(listOf(reservation)) { id -> locations[id].orEmpty() }
            ExportService.writeTo(context.contentResolver, uri, csv)
                .onSuccess { exportStatus = "Reservation saved as CSV" }
                .onFailure { exportStatus = it.message ?: "Could not save the CSV" }
        }
    }

    // the reservation stores the campsite name, so load the names of the lottery's campsites
    LaunchedEffect(lottery.id) {
        val loaded = campsiteIds.associateWith { id ->
            try {
                campsiteRepository.getCampsite(id)
            } catch (e: Exception) {
                null
            }
        }
        names = loaded.mapValues { it.value?.name.orEmpty() }
        locations = loaded.mapValues { it.value?.location.orEmpty() }
    }

    // US 02.06.01: dates of the chosen campsite that other reservations already took
    DisposableEffect(campsiteId) {
        val registration = ownerReservations.listenForCampsite(
            campsiteId = campsiteId,
            onResult = {
                booked = ReservationQueries.bookedDates(it, campsiteId, ReservationQueries.todayUtcMidnight())
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    // US 02.11.01: the rules the owner wrote for the chosen campsite
    DisposableEffect(campsiteId) {
        rulesText = ""
        val registration = CampsiteRulesRepository().listen(campsiteId) { rulesText = it?.text.orEmpty() }
        onDispose { registration.remove() }
    }

    ConfirmReservationContent(
        campsiteIds = campsiteIds,
        names = names,
        selectedCampsiteId = campsiteId,
        onCampsiteSelected = {
            campsiteId = it
            // the dates picked for another campsite may not be free here
            selected = emptySet()
            // the other campsite has its own rules
            rulesAcknowledged = false
        },
        days = days,
        bookedDates = booked,
        selectedDays = selected,
        onToggleDay = { day -> selected = if (day in selected) selected - day else selected + day },
        rulesText = rulesText,
        rulesAcknowledged = rulesAcknowledged,
        onRulesChange = { rulesAcknowledged = it },
        error = error,
        confirmation = confirmation,
        onConfirm = {
            val reservation = Reservation(
                campsiteId = campsiteId,
                campsiteName = names[campsiteId].orEmpty().ifEmpty { "Unnamed campsite" },
                dates = selected.sorted().toMutableList(),
                rulesAcknowledged = rulesAcknowledged,
            )
            repository.confirm(reservation, lottery, entrantId, System.currentTimeMillis()) { result ->
                result
                    .onSuccess {
                        confirmation = EntrantReservationRules.confirmationMessage(reservation)
                        confirmed = reservation
                        error = null
                    }
                    .onFailure {
                        error = it.message ?: "Could not confirm the reservation"
                        confirmation = null
                    }
            }
        },
        exportStatus = exportStatus,
        onExport = { exportLauncher.launch(ExportService.DEFAULT_FILE_NAME) },
        modifier = modifier,
    )
}


/**
 * The page for picking a campsite and dates, then the confirmation once it is reserved.
 * No Firebase in here, so it can be previewed with sample data.
 */
@Composable
fun ConfirmReservationContent(
    campsiteIds: List<String>,
    names: Map<String, String>,
    selectedCampsiteId: String,
    onCampsiteSelected: (String) -> Unit,
    days: List<Long>,
    bookedDates: List<Long>,
    selectedDays: Set<Long>,
    onToggleDay: (Long) -> Unit,
    rulesText: String,
    rulesAcknowledged: Boolean,
    onRulesChange: (Boolean) -> Unit,
    error: String?,
    confirmation: String?,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    exportStatus: String? = null,
    onExport: () -> Unit = {},
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        item {
            PageTitle("Reserve your campsite", Modifier.padding(16.dp))
        }

        if (confirmation != null) {
            // US 01.05.01: the confirmation
            item {
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = EntrantReservationRules.CONFIRMATION_TITLE,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(text = confirmation, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = onExport, modifier = Modifier.padding(top = 8.dp)) {
                            Text("Download CSV")
                        }
                        if (exportStatus != null) {
                            Text(text = exportStatus, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else {
            // with several campsites in one lottery the winner picks one
            if (campsiteIds.size > 1) {
                item {
                    Text(
                        text = "Campsite",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(campsiteIds) { id ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        RadioButton(
                            selected = id == selectedCampsiteId,
                            onClick = { onCampsiteSelected(id) },
                        )
                        Text(names[id].orEmpty().ifEmpty { "Unnamed campsite" })
                    }
                }
            }

            item {
                Text(
                    text = "Pick your dates",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (days.isEmpty()) {
                item {
                    Text(
                        text = "This lottery has no booking dates.",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(days) { day ->
                val isBooked = day in bookedDates
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Checkbox(
                        checked = day in selectedDays,
                        onCheckedChange = { onToggleDay(day) },
                        enabled = !isBooked,
                    )
                    Text(ReservationQueries.formatDay(day) + if (isBooked) " (booked)" else "")
                }
            }

            // US 02.11.01: the entrant must confirm they read the rules
            item {
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Campsite rules", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = rulesText.ifBlank { "The owner has not added any rules for this campsite." },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Checkbox(checked = rulesAcknowledged, onCheckedChange = onRulesChange)
                    Text("I have read the campsite rules and policies")
                }
            }

            if (error != null) {
                item {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            item {
                Button(
                    onClick = onConfirm,
                    enabled = selectedDays.isNotEmpty() && rulesAcknowledged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Text("Confirm reservation")
                }
            }
        }
    }
}

/** Android Studio preview: confirm reservation, with sample data. */
@Preview(showBackground = true)
@Composable
private fun ConfirmReservationPreview() {
    val day = ReservationQueries.DAY_MILLIS
    val today = ReservationQueries.todayUtcMidnight()
    val days = (0L..4L).map { today + it * day }
    SpinachTheme {
        ConfirmReservationContent(
            campsiteIds = listOf("c1", "c2"),
            names = mapOf("c1" to "Lakeside Site 4", "c2" to "Pine Ridge"),
            selectedCampsiteId = "c1",
            onCampsiteSelected = {},
            days = days,
            bookedDates = listOf(days[1]),
            selectedDays = setOf(days[2], days[3]),
            onToggleDay = {},
            rulesText = "Quiet hours start at 10 pm. Fires only in the fire pit.",
            rulesAcknowledged = true,
            error = null,
            confirmation = null,
            onRulesChange = {},
            onConfirm = {},
        )
    }
}