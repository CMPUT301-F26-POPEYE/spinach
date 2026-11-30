package com.example.spinach.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.FilledTonalButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.CampsiteRepository
import com.example.spinach.EntrantReservationRepository
import com.example.spinach.CancellationConfirmation
import com.example.spinach.EntrantMessageRepository
import com.example.spinach.ExportService
import com.example.spinach.Reservation
import com.example.spinach.ReservationQueries
import com.example.spinach.ReservationStatus
import com.example.spinach.ui.theme.SpinachTheme



/**
 * Displays the entrant's active and past reservations.
 * Loads reservations from Firebase and allows active reservartions to be cancelled.
 *
 * Covers:
 * - US 01.06.01: View active reservations.
 * - US 01.06.02: View past reservations.
 * - US 01.07.01: Cancel a reservation.
 * - US 01.07.02: Confirmation of the cancellation, which can be downloaded as a CSV.
 * - US 01.14.01: Message the campsite owner about one of the entrant's reservations.
 *
 * @param entrantId The ID of the signed-in entrant.
 * @param modifier Modifier used for the screen layout.
 * @param repository Repository used to load and cancel reservations.
 * @param campsiteRepository Used to look up the campsite's location for the CSV.
 * @param messageRepository Used to send a message to the campsite owner.
 */
@Composable
fun EntrantReservationsScreen(
    entrantId: String,
    modifier: Modifier = Modifier,
    repository: EntrantReservationRepository = remember { EntrantReservationRepository() },
    campsiteRepository: CampsiteRepository = remember { CampsiteRepository() },
    messageRepository: EntrantMessageRepository = remember { EntrantMessageRepository() },
) {
    var reservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    // This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "can you help with US 1.07.02?"
    // US 01.07.02: the reservation that was just cancelled, shown as a confirmation
    var cancelled by remember { mutableStateOf<Reservation?>(null) }
    var cancelledLocation by remember { mutableStateOf("") }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportService.MIME_TYPE)
    ) { uri ->
        val reservation = cancelled
        if (uri != null && reservation != null) {
            val csv = ExportService.toCsv(listOf(reservation)) { cancelledLocation }
            ExportService.writeTo(context.contentResolver, uri, csv)
                .onSuccess { exportStatus = "Cancellation saved as CSV" }
                .onFailure { exportStatus = it.message ?: "Could not save the CSV" }
        }
    }

    // the reservation doesn't store the location, so load it for the CSV
    LaunchedEffect(cancelled?.campsiteId) {
        val campsiteId = cancelled?.campsiteId.orEmpty()
        cancelledLocation = ""
        if (campsiteId.isNotBlank()) {
            cancelledLocation = try {
                campsiteRepository.getCampsite(campsiteId)?.location.orEmpty()
            } catch (e: Exception) {
                ""
            }
        }
    }

    DisposableEffect(entrantId) {
        val registration = repository.listenForEntrant(
            entrantId = entrantId,
            onResult = {
                reservations = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    EntrantReservationsContent(
        reservations = reservations,
        message = message,
        error = error,
        today = ReservationQueries.todayUtcMidnight(),
        onCancel = { reservation ->
            repository.cancel(reservation, entrantId, ReservationQueries.todayUtcMidnight()) { result ->
                result
                    .onSuccess {
                        cancelled = CancellationConfirmation.cancelledCopy(reservation)
                        exportStatus = null
                        message = null
                        error = null
                    }
                    .onFailure {
                        error = it.message ?: "Could not cancel the reservation"
                        message = null
                    }
            }
        },
        // This code was produced partly by Claude Sonnet 5.5, 29/11/2026 over the prompt
        // "help me proof-read this and help with changes"
        // US 01.14.01: send the message, then tell the dialog how it went
        onSendMessage = { reservation, text, done ->
            messageRepository.send(reservation, entrantId, text) { result ->
                result.onSuccess {
                    message = "Message sent to the owner"
                    error = null
                }
                done(result)
            }
        },
        cancelled = cancelled,
        exportStatus = exportStatus,
        onExport = { exportLauncher.launch(CancellationConfirmation.FILE_NAME) },
        onDismissCancelled = {
            cancelled = null
            exportStatus = null
        },
        modifier = modifier,
    )
}

/**
 * Displays active and past reservations in separate sections.
 * Past reservations are filtered to exclude cancelled and rejected bookings.
 *
 * @param reservations List of reservations loaded for the entrant.
 * @param message Success message to display, if any.
 * @param error Error message to display, if any.
 * @param today Current day used to separate active and past reservations.
 * @param onCancel Called when the entrant chooses to cancel a reservation.
 * @param modifier Modifier used for the scren layout.
 * @param onSendMessage Called with a reservation, the message text and a callback for the result (US 01.14.01).
 * @param cancelled The reservation that was just cancelled, to confirm (US 01.07.02).
 * @param exportStatus Result of saving the cancellation as a CSV, if any.
 * @param onExport Called when the entrant chooses to download the cancellation as a CSV.
 * @param onDismissCancelled Called when the entrant closes the cancellation confirmation.
 */
@Composable
fun EntrantReservationsContent(
    reservations: List<Reservation>,
    message: String?,
    error: String?,
    today: Long,
    onCancel: (Reservation) -> Unit,
    modifier: Modifier = Modifier,
    onSendMessage: (Reservation, String, (Result<String>) -> Unit) -> Unit = { _, _, _ -> },
    cancelled: Reservation? = null,
    exportStatus: String? = null,
    onExport: () -> Unit = {},
    onDismissCancelled: () -> Unit = {},
) {
    val active = remember(reservations, today) { ReservationQueries.active(reservations, today) }

    //past reservations
    val past = remember(reservations, today) {
        ReservationQueries.past(reservations, today)
    }
    // the reservation the entrant tapped Cancel on, while we ask them to confirm
    var toCancel by remember { mutableStateOf<Reservation?>(null) }
    // US 01.14.01: the reservation the entrant tapped Message owner on
    var toMessage by remember { mutableStateOf<Reservation?>(null) }

    LazyColumn(modifier = modifier.fillMaxWidth()) {
        if (error != null) {
            item {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        if (message != null) {
            item {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        if (cancelled != null) {
            // US 01.07.02: the cancellation confirmation
            item {
                CancellationCard(cancelled, exportStatus, onExport, onDismissCancelled)
            }
        }

        item {
            PageTitle("My reservations (${active.size})", Modifier.padding(16.dp))
        }
        if (active.isEmpty()) {
            item {
                EmptyState(AppIcon.Vector(Icons.Filled.DateRange), "You have no active reservations.")
            }
        } else {
            items(active) { reservation ->
                MyReservationCard(
                    reservation,
                    onCancel = { toCancel = reservation },
                    onMessage = { toMessage = reservation },
                )
            }
        }


        item {//US 01.06.02show entrants past reservations
            Text(text = "Past reservations (${past.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp),
            )
        }

        if (past.isEmpty()) {//show message if no past resrervations
            item {
                EmptyState(AppIcon.Vector(Icons.Filled.DateRange), "You have no past reservations.")
            }
        } else {//display each past res using card
            items(past) { reservation -> PastReservationCard(reservation)
            }
        }
    }


    toCancel?.let { reservation ->
        AlertDialog(
            onDismissRequest = { toCancel = null },
            title = { Text("Cancel reservation?") },
            text = {
                Text("Cancel your stay at ${reservation.campsiteName.ifEmpty { "Unnamed campsite" }}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancel(reservation)
                        toCancel = null
                    },
                ) {
                    Text("Cancel reservation")
                }
            },
            dismissButton = {
                TextButton(onClick = { toCancel = null }) {
                    Text("Keep it")
                }
            },
        )
    }

    toMessage?.let { reservation ->
        MessageOwnerDialog(
            reservation = reservation,
            onSend = { text, done -> onSendMessage(reservation, text, done) },
            onDismiss = { toMessage = null },
        )
    }
}

/**
 * A popup where the entrant writes a message to the campsite owner (US 01.14.01).
 * It closes when the message is sent and shows the error when it is not, for example an empty message.
 *
 * @param reservation The reservation the message is about.
 * @param onSend Called with the text and a callback that receives the result of sending it.
 * @param onDismiss Called when the popup should close.
 */
@Composable
private fun MessageOwnerDialog(
    reservation: Reservation,
    onSend: (String, (Result<String>) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Message the owner") },
        text = {
            Column {
                Text(reservation.campsiteName.ifEmpty { "Unnamed campsite" })
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        error = null
                    },
                    label = { Text("Message") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
                if (error != null) {
                    Text(text = error.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !sending,
                onClick = {
                    sending = true
                    onSend(text) { result ->
                        sending = false
                        result
                            .onSuccess { onDismiss() }
                            .onFailure { error = it.message ?: "Could not send the message" }
                    }
                },
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Confirms a cancellation and lets the entrant download it as a CSV (US 01.07.02).
 *
 * @param reservation The reservation that was cancelled.
 * @param exportStatus Result of saving the CSV, if any.
 * @param onExport Called when the entrant chooses to download the CSV.
 * @param onDismiss Called when the entrant closes the confirmation.
 */
@Composable
private fun CancellationCard(
    reservation: Reservation,
    exportStatus: String?,
    onExport: () -> Unit,
    onDismiss: () -> Unit,
) {
    SpinachCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = CancellationConfirmation.TITLE,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = CancellationConfirmation.message(reservation),
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Button(onClick = onExport) {
                    Text("Download CSV")
                }
                TextButton(onClick = onDismiss, modifier = Modifier.padding(start = 8.dp)) {
                    Text("Done")
                }
            }
            if (exportStatus != null) {
                Text(text = exportStatus, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** One of the entrant's reservations, with buttons to message the owner and cancel it. */
@Composable
private fun MyReservationCard(reservation: Reservation, onCancel: () -> Unit, onMessage: () -> Unit) {
    SpinachCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = reservation.campsiteName.ifEmpty { "Unnamed campsite" },
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = ReservationQueries.describeDates(reservation.dates),
                style = MaterialTheme.typography.bodyMedium,
            )
            Pill("Confirmed", tone = PillTone.GREEN, modifier = Modifier.padding(top = 8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                FilledTonalButton(onClick = onMessage) {
                    Text("Message owner")
                }
                TextButton(onClick = onCancel) {
                    Text("Cancel reservation")
                }
            }
        }
    }
}

/**
 * Displays a past reservation with its campsite name and reserved dates.
 * Past reservations are read-only and cannot be cancelled.
 *
 * @param reservation The past reservation to display.
 */
//This function was generated with help of CHATGPT, OpenAI, "CMPUT 301 past reservations implimentation", November 18, 2026
@Composable
private fun PastReservationCard(reservation: Reservation) {

    SpinachCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Text(//show campsite name
                text = reservation.campsiteName.ifEmpty { "Unnamed campsite"
                }, style = MaterialTheme.typography.titleSmall,
            )

            Text(//show dates reserved
                text = ReservationQueries.describeDates(reservation.dates), style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Android Studio preview: entrant reservations, with sample data. */
@Preview(showBackground = true)
@Composable
private fun EntrantReservationsPreview() {
    val today = ReservationQueries.todayUtcMidnight()
    val day = ReservationQueries.DAY_MILLIS
    val sample = listOf(
        Reservation(
            campsiteName = "Lakeside Site 4",
            dates = mutableListOf(today + 3 * day, today + 4 * day, today + 5 * day),
        ),
        Reservation(campsiteName = "Pine Ridge", dates = mutableListOf(today + 10 * day)),
    )
    SpinachTheme {


        EntrantReservationsContent(
            reservations = sample,
            message = null,
            error = null,
            today = today,
            onCancel = {},
        )
    }
}

/** Android Studio preview: entrant reservations cancelled, with sample data. */
@Preview(showBackground = true)
@Composable
private fun EntrantReservationsCancelledPreview() {
    val today = ReservationQueries.todayUtcMidnight()
    val day = ReservationQueries.DAY_MILLIS
    SpinachTheme {
        EntrantReservationsContent(
            reservations = emptyList(),
            message = null,
            error = null,
            today = today,
            onCancel = {},
            cancelled = Reservation(
                campsiteName = "Lakeside Site 4",
                dates = mutableListOf(today + 3 * day, today + 4 * day),
                status = ReservationStatus.CANCELLED,
            ),
        )
    }
}
