package com.karta.budget.domain.validation

object InputSanitizers {

    const val MAX_MONEY_AMOUNT: Double = 100_000_000_000.0
    const val MAX_WHOLE_MONEY_AMOUNT: Long = 100_000_000_000L
    const val MIN_CUSTOM_DAYS: Int = 1
    const val MAX_CUSTOM_DAYS: Int = 365
    const val MAX_CARD_NAME_LENGTH: Int = 24
    const val MAX_SOURCE_LENGTH: Int = 30
    const val MAX_SERVICE_NAME_LENGTH: Int = 30
    const val MAX_EXPENSE_TITLE_LENGTH: Int = 30
    const val MAX_USERNAME_LENGTH: Int = 20

    fun sanitizeDecimalAmount(
        input: String,
        maxValue: Double = MAX_MONEY_AMOUNT
    ): String {
        val cleaned = input.replace("₱", "")
            .replace("$", "")
            .replace("PHP", "", ignoreCase = true)
            .replace(",", "")
            .replace(" ", "")
        val builder = StringBuilder()
        var hasDecimal = false
        var decimalDigits = 0

        for (ch in cleaned) {
            when {
                ch.isDigit() -> {
                    // Disallow 0 as the first digit
                    if (builder.isEmpty() && ch == '0') continue
                    if (hasDecimal && decimalDigits >= 2) continue
                    val candidate = builder.toString() + ch
                    val parsed = candidate.toDoubleOrNull()
                    if (parsed != null && parsed > maxValue) continue
                    builder.append(ch)
                    if (hasDecimal) decimalDigits++
                }

                ch == '.' && !hasDecimal -> {
                    // Disallow leading decimal point
                    if (builder.isEmpty()) continue
                    hasDecimal = true
                    builder.append(ch)
                }
            }
        }
        return builder.toString()
    }

    fun validateDecimalAmount(
        input: String,
        maxValue: Double = MAX_MONEY_AMOUNT,
        emptyMessage: String = "Enter an amount"
    ): String? {
        if (input.isBlank()) return emptyMessage
        val parsed = input.toDoubleOrNull() ?: return "Enter a valid amount"
        if (parsed < 1.0) return "Amount must be at least 1"
        if (parsed > maxValue) return "Amount cannot exceed 100,000,000,000"
        return null
    }

    fun sanitizeWholeAmount(
        input: String,
        maxValue: Long = MAX_WHOLE_MONEY_AMOUNT
    ): String {
        val digits = input.substringBefore('.').filter { it.isDigit() }.trimStart('0')
        if (digits.isEmpty()) return ""
        val builder = StringBuilder()
        for (ch in digits) {
            val candidate = builder.toString() + ch
            val parsed = candidate.toLongOrNull() ?: break
            if (parsed > maxValue) break
            builder.append(ch)
        }
        return builder.toString()
    }

    fun validateWholeAmount(
        input: String,
        maxValue: Long = MAX_WHOLE_MONEY_AMOUNT,
        emptyMessage: String = "Enter an amount"
    ): String? {
        if (input.isBlank()) return emptyMessage
        val parsed = input.toLongOrNull() ?: return "Enter a valid whole number"
        if (parsed < 1L) return "Amount must be at least 1"
        if (parsed > maxValue) return "Amount cannot exceed 100,000,000,000"
        return null
    }

    fun sanitizeLettersOnly(input: String, maxLength: Int): String {
        val builder = StringBuilder()
        var lastWasSpace = false

        for (ch in input) {
            when {
                ch in 'A'..'Z' || ch in 'a'..'z' -> {
                    builder.append(ch)
                    lastWasSpace = false
                }

                ch == ' ' && builder.isNotEmpty() && !lastWasSpace -> {
                    builder.append(' ')
                    lastWasSpace = true
                }
            }
            if (builder.length >= maxLength) break
        }
        return builder.toString().take(maxLength)
    }

    fun sanitizeCardName(input: String, maxLength: Int = MAX_CARD_NAME_LENGTH): String {
        val builder = StringBuilder()
        var lastWasSpace = false
        for (ch in input) {
            if (ch.isISOControl()) continue
            if (ch == ' ') {
                if (builder.isNotEmpty() && !lastWasSpace) {
                    builder.append(' ')
                    lastWasSpace = true
                }
            } else {
                builder.append(ch)
                lastWasSpace = false
            }
            if (builder.length >= maxLength) break
        }
        return builder.toString().take(maxLength)
    }

    fun sanitizeCustomDays(input: String): String {
        val digits = input.filter { it.isDigit() }.trimStart('0')
        if (digits.isEmpty()) return ""
        val builder = StringBuilder()
        for (ch in digits) {
            val candidate = (builder.toString() + ch).toIntOrNull() ?: break
            if (candidate > MAX_CUSTOM_DAYS) break
            builder.append(ch)
        }
        return builder.toString()
    }

    fun sanitizeExpenseTitle(input: String, maxLength: Int = MAX_EXPENSE_TITLE_LENGTH): String {
        return sanitizeCardName(input = input, maxLength = maxLength)
    }

    fun sanitizeUsername(input: String, maxLength: Int = MAX_USERNAME_LENGTH): String {
        return input.filter { !it.isWhitespace() && !it.isISOControl() }.take(maxLength)
    }

    fun sanitizeDisplayName(input: String, maxLength: Int = MAX_USERNAME_LENGTH): String {
        return sanitizeCardName(input = input, maxLength = maxLength)
    }

    fun sanitizeDayOfMonth(input: String): String {
        val digits = input.filter { it.isDigit() }.trimStart('0')
        if (digits.isEmpty()) return ""
        val builder = StringBuilder()
        for (ch in digits) {
            val candidate = (builder.toString() + ch).toIntOrNull() ?: break
            if (candidate > 31) break
            builder.append(ch)
        }
        return builder.toString()
    }

    fun validateOptionalDayOfMonth(input: String): String? {
        if (input.isBlank()) return null
        val parsed = input.toIntOrNull() ?: return "Enter a day from 1 to 31"
        if (parsed !in 1..31) return "Enter a day from 1 to 31"
        return null
    }

    fun sanitizeExpiryDigits(input: String): String {
        val builder = StringBuilder()
        for (ch in input) {
            if (!ch.isDigit()) continue
            when (builder.length) {
                0 -> {
                    if (ch == '0' || ch == '1') {
                        builder.append(ch)
                    } else {
                        // Auto-pad 2..9 to 02..09 so month is always 01..12
                        builder.append('0').append(ch)
                    }
                }

                1 -> {
                    val first = builder[0]
                    val validSecond = if (first == '0') ch in '1'..'9' else ch in '0'..'2'
                    if (validSecond) builder.append(ch)
                }

                2, 3 -> builder.append(ch)
                else -> break
            }
        }
        return builder.toString()
    }
}
