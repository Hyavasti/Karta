package com.karta.budget.data.notification

import com.karta.budget.domain.validation.InputSanitizers

data class ParsedTransactionDraft(
    val provider: String,
    val amount: Double,
    val merchantName: String?
)

/**
 * 100% on-device regex parser for outgoing payment and transfer notifications
 * across supported Philippine banks and e-wallets.
 */
object WalletNotificationParser {

    private val IGNORE_KEYWORDS = listOf(
        "received",
        "credited",
        "otp",
        "one-time pin",
        "one-time password",
        "verification code",
        "cashback",
        "promo",
        "reward",
        "balance",
        "failed",
        "unsuccessful",
        "reversed",
        "refund",
        "cash in"
    )

    private val OUTGOING_KEYWORDS = listOf(
        "sent",
        "paid",
        "transferred",
        "send money",
        "payment",
        "transfer complete",
        "transfer successful",
        "fund transfer"
    )

    private val AMOUNT_REGEX = Regex(
        """(?:PHP|Php|₱|P)\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val MERCHANT_REGEX = Regex(
        """(?:to|at)\s+([A-Za-z0-9][A-Za-z0-9 &'._-]{1,40}?)(?:\s+(?:via|using|on|was|ref|reference|for|is|has)\b|\s*\(|[.,!]|$)""",
        RegexOption.IGNORE_CASE
    )

    fun isSupportedPackage(packageName: String): Boolean =
        WalletProviderRegistry.isSupportedPackage(packageName)

    fun parse(
        packageName: String,
        title: String?,
        body: String?
    ): ParsedTransactionDraft? {
        val provider = WalletProviderRegistry.resolveProvider(packageName) ?: return null
        val combined = listOfNotNull(title?.trim(), body?.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        if (combined.isBlank()) return null

        val lower = combined.lowercase()
        if (IGNORE_KEYWORDS.any { lower.contains(it) }) return null
        if (OUTGOING_KEYWORDS.none { lower.contains(it) }) return null

        val amountMatch = AMOUNT_REGEX.find(combined) ?: return null
        val rawNumber = amountMatch.groupValues[1].replace(",", "")
        val parsedAmount = rawNumber.toDoubleOrNull() ?: return null
        if (parsedAmount < 1.0 || parsedAmount > InputSanitizers.MAX_MONEY_AMOUNT) return null

        val merchant = MERCHANT_REGEX.find(combined)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("your", ignoreCase = true) }
            ?.let { InputSanitizers.sanitizeExpenseTitle(it) }
            ?.takeIf { it.isNotBlank() }

        return ParsedTransactionDraft(
            provider = provider,
            amount = parsedAmount,
            merchantName = merchant
        )
    }
}
