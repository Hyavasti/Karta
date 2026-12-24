package com.karta.budget.data.repository

import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import com.karta.budget.domain.model.AccountTransaction
import com.karta.budget.domain.model.AccountTransactionDirection
import kotlin.math.abs

internal fun buildAccountTransactions(
    accountType: String,
    accountId: String,
    expenses: List<ExpenseEntity>,
    transfers: List<TransferEntity>,
    paidSplits: List<SplitEntity>,
    adjustments: List<WalletAdjustmentEntity>
): List<AccountTransaction> {
    val result = mutableListOf<AccountTransaction>()

    expenses.forEach { expense ->
        result += AccountTransaction(
            key = "exp_${expense.id}",
            title = expense.title,
            subtitle = "Expense",
            amount = expense.amount,
            direction = AccountTransactionDirection.OUTFLOW,
            timestamp = expense.timestamp,
            category = expense.category
        )
    }

    transfers.forEach { transfer ->
        val isIncoming = transfer.toType == accountType && transfer.toId == accountId
        val isOutgoing = transfer.fromType == accountType && transfer.fromId == accountId
        if (isIncoming) {
            val fromLabel = transfer.fromType.lowercase().replaceFirstChar { it.uppercase() }
            val noteSuffix = transfer.note?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            result += AccountTransaction(
                key = "tr_in_${transfer.id}",
                title = "Transfer from $fromLabel$noteSuffix",
                subtitle = "Transfer In",
                amount = transfer.amount,
                direction = AccountTransactionDirection.INFLOW,
                timestamp = transfer.createdAt
            )
        }
        if (isOutgoing) {
            val toLabel = transfer.toType.lowercase().replaceFirstChar { it.uppercase() }
            val noteSuffix = transfer.note?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            result += AccountTransaction(
                key = "tr_out_${transfer.id}",
                title = "Transfer to $toLabel$noteSuffix",
                subtitle = "Transfer Out",
                amount = transfer.amount,
                direction = AccountTransactionDirection.OUTFLOW,
                timestamp = transfer.createdAt
            )
        }
    }

    paidSplits.forEach { split ->
        result += AccountTransaction(
            key = "split_${split.id}",
            title = "Repayment from ${split.personName}",
            subtitle = "Repayment",
            amount = split.owedAmount,
            direction = AccountTransactionDirection.INFLOW,
            timestamp = split.updatedAt
        )
    }

    adjustments.forEach { adj ->
        val isInflow = adj.amountDelta >= 0.0
        val subtitle = when {
            adj.title.startsWith("Partial repayment") -> "Partial Repayment"
            isInflow -> "Top-up"
            else -> "Adjustment"
        }
        result += AccountTransaction(
            key = "adj_${adj.id}",
            title = adj.title,
            subtitle = subtitle,
            amount = abs(adj.amountDelta),
            direction = if (isInflow) AccountTransactionDirection.INFLOW else AccountTransactionDirection.OUTFLOW,
            timestamp = adj.timestamp
        )
    }

    return result.sortedByDescending { it.timestamp }
}
