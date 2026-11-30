package com.example.spinach

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

//this code was partly produced by claude with the promt, "what would the best approach be for this" nov 29 2026

/**
 * Tests US 01.12.01: scanning a promotional QR code opens the matching campsite, and an
 * unrecognized code or a removed campsite gives an error. Uses a fake campsite lookup
 * instead of Firestore.
 */
class ScanQrCodeTest {

    /** The only campsite in the fake database. */
    private val lake = Campsite(id = "abc123", name = "Lake")

    /** Fake database holding one campsite. */
    private val lookup: suspend (String) -> Campsite? = { id -> if (id == lake.id) lake else null }

    /**
     * Scanning a campsite code finds that campsite.
     * Criterion 1: decodes the code and finds the matching campsite.
     */
    @Test
    fun scanningACampsiteCodeFindsThatCampsite() = runBlocking {
        val result = QRCodeService.resolve(QRCodeService.payloadFor("abc123"), lookup)
        assertSame(lake, (result as ScanResult.Found).campsite)
        assertNull(ScanResult.errorMessage(result))
    }

    /**
     * Scanning another app's code is rejected.
     * Criterion 2: an unrecognized code shows an error.
     */
    @Test
    fun scanningAnotherAppsCodeIsRejected() = runBlocking {
        val result = QRCodeService.resolve("https://example.com", lookup)
        assertEquals(ScanResult.NotACampsiteCode, result)
        assertNotNull(ScanResult.errorMessage(result))
    }

    /**
     * Scanning a removed campsite is rejected.
     * Criterion 2: a code for a removed campsite shows an error.
     */
    @Test
    fun scanningARemovedCampsiteIsRejected() = runBlocking {
        val result = QRCodeService.resolve(QRCodeService.payloadFor("deleted1"), lookup)
        assertEquals(ScanResult.CampsiteRemoved, result)
        assertEquals("This campsite is no longer available.", ScanResult.errorMessage(result))
    }

    /** Unrecognized code does not touch the database. */
    @Test
    fun unrecognizedCodeDoesNotTouchTheDatabase() = runBlocking {
        var lookups = 0
        QRCodeService.resolve("hello") { lookups++; null }
        assertEquals(0, lookups)
    }

    /** Surrounding spaces are ignored. */
    @Test
    fun surroundingSpacesAreIgnored() = runBlocking {
        val result = QRCodeService.resolve("  " + QRCodeService.payloadFor("abc123") + "\n", lookup)
        assertSame(lake, (result as ScanResult.Found).campsite)
    }
}
