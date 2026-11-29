package com.example.spinach

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "can you help with US 1.07.02, specifically, generating the csv file and ensuring it works with the framework set by US 1.05.02?"

/**
 * CancellationConfirmation
 * What the entrant is shown after cancelling a reservation. Plain functions (no Firebase,
 * no Android) so JUnit can test them (see CancellationConfirmationTest).
 * The CSV itself is built by ExportService.toCsv.
 *
 * To cover:
 * - US 01.07.02 As an entrant, I want to receive confirmation of my campsite cancellation
 *   by notification or downloadable CSV.
 */
object CancellationConfirmation {

    /** Title of the confirmation shown to the entrant. */
    const val TITLE = "Reservation cancelled"

    /** The name suggested to the entrant in the file picker. */
    const val FILE_NAME = "cancelled_reservation.csv"

    /**
     * Text of the confirmation shown to the entrant.
     * @param reservation The reservation that was cancelled.
     */
    fun message(reservation: Reservation): String =
        "Your reservation at ${reservation.campsiteName.ifEmpty { "Unnamed campsite" }} for " +
                ReservationQueries.describeDates(reservation.dates) + " is cancelled."

    /**
     * A copy of the reservation as it is after cancelling, so the confirmation and its CSV
     * show CANCELLED. The original is not changed.
     * @param reservation The reservation that was cancelled.
     */
    fun cancelledCopy(reservation: Reservation): Reservation = Reservation(
        id = reservation.id,
        campsiteId = reservation.campsiteId,
        campsiteName = reservation.campsiteName,
        lotteryId = reservation.lotteryId,
        entrantId = reservation.entrantId,
        ownerId = reservation.ownerId,
        dates = reservation.dates.toMutableList(),
        status = ReservationStatus.CANCELLED,
        rulesAcknowledged = reservation.rulesAcknowledged,
        createdAt = reservation.createdAt,
    )
}
