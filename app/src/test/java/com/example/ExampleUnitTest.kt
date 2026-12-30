package com.example

import com.example.util.GymChiefFormatters
import com.example.util.GymChiefIntents
import com.example.util.GymChiefUpiQr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun support_contact_info_matches_requested_values() {
        assertEquals("916366675503", GymChiefIntents.SUPPORT_WHATSAPP_E164)
        assertEquals("+91 63666 75503", GymChiefIntents.SUPPORT_PHONE_DISPLAY)
        assertEquals("shivarajbiradar656@gmail.com", GymChiefIntents.SUPPORT_EMAIL)
        assertFalse(GymChiefIntents.SUPPORT_PHONE_DISPLAY.contains("99003"))
        assertFalse(GymChiefIntents.SUPPORT_EMAIL.contains("reliesproduction"))
    }

    @Test
    fun currency_formatting_and_privacy_mask_work() {
        assertEquals("₹0", GymChiefFormatters.currency(0.0))
        assertEquals("₹12,500", GymChiefFormatters.currency(12500.0))
        assertEquals("₹••••", GymChiefFormatters.currency(12500.0, hidden = true))
    }

    @Test
    fun receipt_number_and_member_code_formatting() {
        assertEquals("S-2026-00001", GymChiefFormatters.formatReceiptNumber("S", 2026, 1))
        assertEquals("GC-042", GymChiefFormatters.formatMemberCode("GC-", 42L, 3))
        assertEquals("42", GymChiefFormatters.formatMemberCode("", 42L, 1))
    }

    @Test
    fun upi_qr_payload_contains_amount_when_enabled() {
        val noAmt = GymChiefUpiQr.buildUpiPayload("sindagi@okaxis", "Sindagi")
        assertTrue(noAmt.contains("pa=sindagi@okaxis"))
        assertFalse(noAmt.contains("&am="))

        val withAmt = GymChiefUpiQr.buildUpiPayload("sindagi@okaxis", "Sindagi", 1500.0)
        assertTrue(withAmt.contains("&am=1500.00"))
    }
}
