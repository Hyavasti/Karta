package com.karta.budget.domain

import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import com.karta.budget.data.repository.buildAccountTransactions
import com.karta.budget.domain.model.AccountTransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitRepaymentCalculatorTest {

    @Test
    fun `partial payment reduces remaining balance and keeps split pending`() {
        val result = SplitRepaymentCalculator.evaluateRepayment(
            paidAmount = 250.0,
            remainingBalance = 600.0
        )
        assertFalse(result.isFullyPaid)
        assertEquals(250.0, result.appliedAmount, 0.001)
        assertEquals(350.0, result.newRemainingBalance, 0.001)
    }

    @Test
    fun `partial amount equal to remaining balance settles as fully paid`() {
        val result = SplitRepaymentCalculator.evaluateRepayment(
            paidAmount = 600.0,
            remainingBalance = 600.0
        )
        assertTrue(result.isFullyPaid)
        assertEquals(600.0, result.appliedAmount, 0.001)
        assertEquals(0.0, result.newRemainingBalance, 0.001)
    }

    @Test
    fun `invalid partial amounts are rejected`() {
        assertNotNull(SplitRepaymentCalculator.validatePartialAmount("", 600.0))
        assertNotNull(SplitRepaymentCalculator.validatePartialAmount("0", 600.0))
        assertNotNull(SplitRepaymentCalculator.validatePartialAmount("-50", 600.0))
        assertNotNull(SplitRepaymentCalculator.validatePartialAmount("650", 600.0))
        assertNull(SplitRepaymentCalculator.validatePartialAmount("250", 600.0))
        assertNull(SplitRepaymentCalculator.validatePartialAmount("600", 600.0))
    }

    @Test
    fun `repayments log inflow entries in account transaction history`() {
        val fullSplit = SplitEntity(
            id = "s1",
            expenseId = 1L,
            personName = "Kobs",
            owedAmount = 600.0,
            isPaid = true,
            paidToType = TransferEntity.TYPE_EWALLET,
            paidToId = "gcash-1",
            updatedAt = 2000L
        )
        val partialAdjustment = WalletAdjustmentEntity(
            id = "a1",
            accountType = TransferEntity.TYPE_EWALLET,
            accountId = "gcash-1",
            amountDelta = 250.0,
            title = "Partial repayment from Migs",
            timestamp = 3000L
        )

        val txs = buildAccountTransactions(
            accountType = TransferEntity.TYPE_EWALLET,
            accountId = "gcash-1",
            expenses = emptyList(),
            transfers = emptyList(),
            paidSplits = listOf(fullSplit),
            adjustments = listOf(partialAdjustment)
        )

        assertEquals(2, txs.size)
        assertEquals(AccountTransactionDirection.INFLOW, txs[0].direction)
        assertEquals("Partial Repayment", txs[0].subtitle)
        assertEquals(250.0, txs[0].amount, 0.001)
        assertEquals(AccountTransactionDirection.INFLOW, txs[1].direction)
        assertEquals("Repayment", txs[1].subtitle)
        assertEquals(600.0, txs[1].amount, 0.001)
    }
}
