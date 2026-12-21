package com.karta.budget.data.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WalletNotificationParserTest {

    @Test
    fun parsesGcashOutgoingPayment() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.globe.gcash.android",
            title = "GCash Payment",
            body = "You have paid PHP 249.00 to Jollibee via GCash."
        )
        assertNotNull(draft)
        assertEquals("GCash", draft!!.provider)
        assertEquals(249.0, draft.amount, 0.01)
        assertEquals("Jollibee", draft.merchantName)
    }

    @Test
    fun parsesMayaOutgoingTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.paymaya",
            title = "Maya",
            body = "You sent ₱1,250.50 to Grab PH."
        )
        assertNotNull(draft)
        assertEquals("PayMaya", draft!!.provider)
        assertEquals(1250.50, draft.amount, 0.01)
        assertEquals("Grab PH", draft.merchantName)
    }

    @Test
    fun parsesGotymePayment() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.gotyme.app",
            title = "GoTyme Bank",
            body = "Payment of P899.00 at Robinsons Supermarket was successful."
        )
        assertNotNull(draft)
        assertEquals("GoTyme", draft!!.provider)
        assertEquals(899.0, draft.amount, 0.01)
        assertEquals("Robinsons Supermarket", draft.merchantName)
    }

    @Test
    fun ignoresOtpAndIncomingMoney() {
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.globe.gcash.android",
                title = "GCash OTP",
                body = "Your OTP is 123456. Never share it."
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.paymaya",
                title = "Maya",
                body = "You received ₱500.00 from Juan."
            )
        )
    }

    @Test
    fun ignoresUnsupportedPackage() {
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.whatsapp",
                title = "Friend",
                body = "I paid PHP 500.00 to Starbucks"
            )
        )
    }
}
