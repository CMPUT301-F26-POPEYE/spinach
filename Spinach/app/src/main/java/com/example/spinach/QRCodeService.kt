package com.example.spinach

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter

//this code was partly produced by claude with the promt, "how would i go about adding these" nov 23 2026

/**
 * QRCodeService
 * Generates and reads the promotional QR code for a campsite.
 *
 * Every QR code holds the text `spinach://campsite/<campsiteId>`, where the ID is the
 * campsite's Firestore document ID. Firestore document IDs are unique within a collection,
 * so no two campsites share a QR code, and scanning one gives back the ID of the campsite
 * it was made for.
 *
 * The code is generated in [CampsiteRepository.registerCampsite] and stored in
 * [Campsite.qrCode].
 *
 * To cover:
 * - US 02.02.01 As a campsite owner, I want the system to generate a unique QR code that
 *   links to the campsite details.
 * - US 01.12.01 As an entrant, I want to view campsite details by scanning the promotional
 *   QR code. [resolve] turns a scanned code into the matching campsite.
 */
object QRCodeService {
    /** What every Spinach campsite code starts with, before the campsite's id. */
    private const val PREFIX = "spinach://campsite/"

    /**
     * Builds the text stored in [Campsite.qrCode] and drawn into the QR image.
     *
     * @param campsiteId The campsite's Firestore document ID.
     * @return The QR code text, `spinach://campsite/<campsiteId>`.
     * @throws IllegalArgumentException if [campsiteId] is blank.
     */
    fun payloadFor(campsiteId: String): String {
        require(campsiteId.isNotBlank()) { "campsite must have an ID" }
        return PREFIX + campsiteId
    }

    /**
     * Turns scanned QR code text back into a campsite ID.
     *
     * @param payload The text read from a QR code.
     * @return The campsite ID, or null if the text is not one of this app's campsite codes.
     */
    fun campsiteIdFrom(payload: String): String? =
        payload.trim()
            .takeIf { it.startsWith(PREFIX) }
            ?.removePrefix(PREFIX)
            ?.takeIf { it.isNotBlank() && '/' !in it }

    /**
     * Encodes text as a QR code grid. Uses only the ZXing library, not Android, so it can
     * be unit tested on the JVM.
     *
     * @param payload The text to encode, usually from [payloadFor].
     * @param size The width and height of the grid in pixels.
     * @return The QR code as a grid where `true` is a black square.
     */
    fun encode(payload: String, size: Int = 512): BitMatrix =
        QRCodeWriter().encode(
            payload,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.MARGIN to 1),
        )

    /**
     * Converts a QR code grid from [encode] into an Android [Bitmap] that can be displayed.
     *
     * @param matrix The QR code grid.
     * @return A black and white bitmap of the QR code.
     */
    fun toBitmap(matrix: BitMatrix): Bitmap {
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height) { i ->
            if (matrix[i % width, i / width]) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    /**
     * Turns scanned QR code text into the campsite it was made for (US 01.12.01).
     *
     * The campsite is loaded through [findCampsite], so tests can pass a fake lookup instead
     * of Firestore. In the app, pass `CampsiteRepository()::getCampsite`.
     *
     * @param scanned The text read from the QR code.
     * @param findCampsite Loads a campsite by ID, returning null if it doesn't exist.
     * @return [ScanResult.Found] with the campsite, [ScanResult.NotACampsiteCode] if the code
     *   isn't one of this app's campsite codes, or [ScanResult.CampsiteRemoved] if the
     *   campsite no longer exists.
     * @throws Exception if loading the campsite fails, for example with no network.
     */
    suspend fun resolve(scanned: String, findCampsite: suspend (String) -> Campsite?): ScanResult {
        val id = campsiteIdFrom(scanned) ?: return ScanResult.NotACampsiteCode
        val campsite = findCampsite(id) ?: return ScanResult.CampsiteRemoved
        return ScanResult.Found(campsite)
    }
}

/**
 * The outcome of scanning a QR code with [QRCodeService.resolve] (US 01.12.01).
 */
sealed interface ScanResult {
    /** The code belongs to [campsite], so its details can be shown. */
    data class Found(val campsite: Campsite) : ScanResult

    /** The code isn't a Spinach campsite code, for example a website link. */
    data object NotACampsiteCode : ScanResult

    /** The code is a Spinach campsite code, but that campsite has been removed. */
    data object CampsiteRemoved : ScanResult

    companion object {
        /**
         * The error message to show for a result, or null when the campsite was found.
         *
         * @param result The scan result.
         * @return A message for the entrant, or null for [Found].
         */
        fun errorMessage(result: ScanResult): String? = when (result) {
            is Found -> null
            NotACampsiteCode -> "This QR code isn't a Spinach campsite code."
            CampsiteRemoved -> "This campsite is no longer available."
        }
    }
}
