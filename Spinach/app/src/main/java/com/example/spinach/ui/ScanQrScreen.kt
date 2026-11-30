package com.example.spinach.ui

import com.example.spinach.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.spinach.Campsite
import com.example.spinach.CampsiteDetailsScreen
import com.example.spinach.CampsiteRepository
import com.example.spinach.QRCodeService
import com.example.spinach.ScanResult
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

//this code was partly produced by claude with the promt, "what would the best approach be for this" nov 29 2026

/**
 * ScanQrScreen
 * Lets an entrant scan a campsite's promotional QR code and opens that campsite's details.
 *
 * The camera screen comes from Google's code scanner (Google Play services), so the app needs
 * no camera permission and no camera code of its own. The scanned text is checked by
 * [QRCodeService.resolve]: a matching campsite opens in [CampsiteDetailsScreen], the same
 * page Search uses, where the entrant can also join its lottery. Going back returns to the
 * scan screen. An unrecognized code or a removed campsite shows an error message instead.
 *
 * The entrant is identified inside [CampsiteDetailsScreen], so nothing extra is needed to
 * scan (US 01.09.01).
 *
 * To cover:
 * - US 01.12.01 As an entrant, I want to view campsite details by scanning the promotional
 *   QR code.
 *
 * @param modifier Modifier for the screen's column.
 */
@Composable
fun ScanQrScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { CampsiteRepository() }
    var campsite by remember { mutableStateOf<Campsite?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    // Looks up the scanned text and either opens the campsite or shows why it can't.
    fun handleScan(text: String) {
        busy = true
        message = "Loading campsite..."
        scope.launch {
            try {
                val result = QRCodeService.resolve(text) { id -> repository.getCampsite(id) }
                message = ScanResult.errorMessage(result) ?: ""
                if (result is ScanResult.Found) campsite = result.campsite
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Could not load the campsite"
            }
            busy = false
        }
    }

    // Opens Google's scanner, limited to QR codes.
    fun startScan() {
        message = ""
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode ->
                val text = barcode.rawValue
                if (text == null) {
                    message = ScanResult.errorMessage(ScanResult.NotACampsiteCode) ?: ""
                } else {
                    handleScan(text)
                }
            }
            .addOnCanceledListener { message = "Scan cancelled" }
            .addOnFailureListener { message = it.message ?: "Could not open the scanner" }
    }

    val current = campsite
    if (current != null) {
        // Full page, the same as Search
        CampsiteDetailsScreen(
            campsite = current,
            onBack = { campsite = null },
            modifier = modifier,
            backLabel = "← Back To Scan",
        )
        return
    }

    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PageTitle("Scan a QR code")
        EmptyState(
            AppIcon.Drawable(R.drawable.ic_qr),
            "Scan a campsite's promotional QR code to see its details.",
        )
        Button(onClick = ::startScan, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Scan")
        }
        if (message.isNotEmpty()) Text(message)
    }
}
