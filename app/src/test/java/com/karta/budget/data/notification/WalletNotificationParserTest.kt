package com.karta.budget.data.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WalletNotificationParserTest {

    @Test
    fun parsesBdoSendMoney() {
        val draft = WalletNotificationParser.parse(
            packageName = "ph.com.bdo.retail",
            title = "Change in Send Money",
            body = "Hello! Your Send Money worth PHP 780.00 to Jacob Beecher was successful."
        )
        assertNotNull(draft)
        assertEquals("BDO", draft!!.provider)
        assertEquals(780.0, draft.amount, 0.01)
        assertEquals("Jacob Beecher", draft.merchantName)
    }

    @Test
    fun parsesGcashTransferWithPhoneSuffix() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.globe.gcash.android",
            title = "GCash",
            body = "You have sent PHP 249.00 to Juan Dela Cruz (09171234567)."
        )
        assertNotNull(draft)
        assertEquals("GCash", draft!!.provider)
        assertEquals(249.0, draft.amount, 0.01)
        assertEquals("Juan Dela Cruz", draft.merchantName)
    }

    @Test
    fun parsesMayaPayment() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.paymaya",
            title = "Maya",
            body = "You paid ₱1,250.50 to Jollibee using your Maya Wallet."
        )
        assertNotNull(draft)
        assertEquals("Maya", draft!!.provider)
        assertEquals(1250.50, draft.amount, 0.01)
        assertEquals("Jollibee", draft.merchantName)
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
    fun parsesGotymeAliasAndTruncatedText() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.gotyme.bank.ph",
            title = "GoTyme",
            body = "You transferred Php 450.00 to Mercury Drug was suc..."
        )
        assertNotNull(draft)
        assertEquals("GoTyme", draft!!.provider)
        assertEquals(450.0, draft.amount, 0.01)
        assertEquals("Mercury Drug", draft.merchantName)
    }

    @Test
    fun parsesGotymeDevicePackageId() {
        val draft = WalletNotificationParser.parse(
            packageName = "ph.com.gotyme",
            title = "GoTyme Bank",
            body = "Payment of PHP 350.00 to Uncle John's was successful."
        )
        assertNotNull(draft)
        assertEquals("GoTyme", draft!!.provider)
        assertEquals(350.0, draft.amount, 0.01)
        assertEquals("Uncle John's", draft.merchantName)
    }

    @Test
    fun parsesBpiTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.bpi.ng.app",
            title = "BPI Mobile",
            body = "Fund transfer of PHP 2,500.00 to Maria Santos was successful."
        )
        assertNotNull(draft)
        assertEquals("BPI", draft!!.provider)
        assertEquals(2500.0, draft.amount, 0.01)
        assertEquals("Maria Santos", draft.merchantName)
    }

    @Test
    fun parsesUnionBankTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.unionbankph.online",
            title = "UnionBank Online",
            body = "Transfer successful: You sent PHP 1,000.00 to Pedro Penduko via InstaPay."
        )
        assertNotNull(draft)
        assertEquals("UnionBank", draft!!.provider)
        assertEquals(1000.0, draft.amount, 0.01)
        assertEquals("Pedro Penduko", draft.merchantName)
    }

    @Test
    fun parsesMetrobankTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "ph.com.metrobank.mcc.mbonline",
            title = "Metrobank",
            body = "Your fund transfer of Php 3,200.00 to GrabFood is complete."
        )
        assertNotNull(draft)
        assertEquals("Metrobank", draft!!.provider)
        assertEquals(3200.0, draft.amount, 0.01)
        assertEquals("GrabFood", draft.merchantName)
    }

    @Test
    fun parsesSecurityBankTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.securitybank.mobile",
            title = "Security Bank",
            body = "You have transferred PHP 640.00 to Meralco on Dec 22."
        )
        assertNotNull(draft)
        assertEquals("Security Bank", draft!!.provider)
        assertEquals(640.0, draft.amount, 0.01)
        assertEquals("Meralco", draft.merchantName)
    }

    @Test
    fun parsesRcbcTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.rcbc.pulz",
            title = "RCBC Pulz",
            body = "Transfer complete! PHP 1,500.00 sent to ShopeePay Ref 12345."
        )
        assertNotNull(draft)
        assertEquals("RCBC", draft!!.provider)
        assertEquals(1500.0, draft.amount, 0.01)
        assertEquals("ShopeePay", draft.merchantName)
    }

    @Test
    fun parsesSeaBankTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "ph.seabank.seabank",
            title = "SeaBank",
            body = "You paid ₱320.00 to Starbucks."
        )
        assertNotNull(draft)
        assertEquals("SeaBank", draft!!.provider)
        assertEquals(320.0, draft.amount, 0.01)
        assertEquals("Starbucks", draft.merchantName)
    }

    @Test
    fun parsesCimbTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.cimb.octo.ph",
            title = "CIMB Bank PH",
            body = "Your send money of PHP 950.00 to Ana Reyes was successful."
        )
        assertNotNull(draft)
        assertEquals("CIMB", draft!!.provider)
        assertEquals(950.0, draft.amount, 0.01)
        assertEquals("Ana Reyes", draft.merchantName)
    }

    @Test
    fun parsesLandbankTransfer() {
        val draft = WalletNotificationParser.parse(
            packageName = "com.landbank.mobile",
            title = "LANDBANK Mobile",
            body = "Fund transfer of PHP 1,800.00 toSSS Contribution was successful."
        )
        assertNotNull(draft)
        assertEquals("LANDBANK", draft!!.provider)
        assertEquals(1800.0, draft.amount, 0.01)
    }

    @Test
    fun ignoresOtpIncomingPromosFailedAndUnsupported() {
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.globe.gcash.android",
                title = "GCash OTP",
                body = "Your One-Time PIN is 123456. Never share it."
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "ph.com.bdo.retail",
                title = "Transfer Alert",
                body = "You received PHP 500.00 from Juan."
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.paymaya",
                title = "Maya",
                body = "You earned ₱25.00 cashback reward on your last payment!"
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.bpi.ng.app",
                title = "BPI Mobile",
                body = "Your fund transfer of PHP 500.00 to Juan failed."
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.unknown.bank",
                title = "Bank",
                body = "You paid ₱200.00 to Jollibee."
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.globe.gcash.android",
                title = "GCash",
                body = "You sent PHP 0.00 to Test."
            )
        )
        assertNull(
            WalletNotificationParser.parse(
                packageName = "com.globe.gcash.android",
                title = "GCash",
                body = "You sent money to Test."
            )
        )
    }
}
