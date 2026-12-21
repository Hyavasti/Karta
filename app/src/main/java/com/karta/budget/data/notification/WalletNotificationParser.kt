package com.karta.budget.data.notification

import com.karta.budget.domain.validation.InputSanitizers

data class ParsedTransactionDraft(
    val provider: String,
    val amount: Double,
    val merchantName: String?
)

/**
 * 100% on-device regex parser for GCash, Maya, and GoTyme outgoing payment notifications.
 */
object WalletNotificationParser {

    private val PACKAGE_TO_PROVIDER = mapOf(
        "com.globe.gcash.android" to "GCash",
        "com.paymaya" to "PayMaya",
        "com.gotyme.app" to "GoTyme",
        "ph.com.gotyme.app" to "GoTyme",
        "com.gotyme" to "GoTyme"
    )

    private val IGNORE_KEYWORDS = listOf(
        "otp",
        "one-time password",
        "verification code",
        "promo",
        "cashback",
        "win ",
        "discount",
        "voucher",
        "received",
        "you have received",
        "cash in",
        "credited to your",
        "balance is",
        "available balance"
    )

    private val OUTGOING_KEYWORDS = listOf(
        "paid",
        "sent",
        "payment",
        "purchased",
        "transferred",
        "deducted",
        "spent"
    )

    private val AMOUNT_REGEX = Regex("""(?:₱|PHP|Php|P)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)""")
    private val MERCHANT_REGEX = Regex("""(?:to|at)\s+([A-Za-z0-9][A-Za-z0-9 &'._-]{1,40}?)(?:\s+(?:on|via|using|with|ref|reference|for|was|is|has)\b|[.,!]|$)""", RegexOption.IGNORE_CASE)

    fun isSupportedPackage(packageName: String): Boolean =
        PACKAGE_TO_PROVIDER.containsKey(packageName)

    fun parse(
        packageName: String,
        title: String?,
        body: String?
    ): ParsedTransactionDraft? {
        val provider = PACKAGE_TO_PROVIDER[packageName] ?: return null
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
