package com.karta.budget.ui.settings

import androidx.compose.runtime.staticCompositionLocalOf
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

enum class AppCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    private val locale: Locale
) {
    PHP(
        code = "PHP",
        symbol = "₱",
        displayName = "Philippine Peso",
        locale = Locale("en", "PH")
    ),
    USD(
        code = "USD",
        symbol = "$",
        displayName = "US Dollar",
        locale = Locale.US
    ),
    EUR(
        code = "EUR",
        symbol = "€",
        displayName = "Euro",
        locale = Locale("en", "IE")
    ),
    GBP(
        code = "GBP",
        symbol = "£",
        displayName = "British Pound",
        locale = Locale.UK
    ),
    JPY(
        code = "JPY",
        symbol = "¥",
        displayName = "Japanese Yen",
        locale = Locale.JAPAN
    ),
    SGD(
        code = "SGD",
        symbol = "S$",
        displayName = "Singapore Dollar",
        locale = Locale("en", "SG")
    ),
    AUD(
        code = "AUD",
        symbol = "A$",
        displayName = "Australian Dollar",
        locale = Locale("en", "AU")
    ),
    CAD(
        code = "CAD",
        symbol = "C$",
        displayName = "Canadian Dollar",
        locale = Locale.CANADA
    );

    fun format(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        val javaCurrency = runCatching { Currency.getInstance(code) }.getOrNull()
        if (javaCurrency != null) {
            formatter.currency = javaCurrency
            val fractionDigits = javaCurrency.defaultFractionDigits.coerceAtLeast(0)
            formatter.minimumFractionDigits = fractionDigits
            formatter.maximumFractionDigits = fractionDigits
        }
        if (formatter is DecimalFormat) {
            val symbols = formatter.decimalFormatSymbols
            symbols.currencySymbol = symbol
            formatter.decimalFormatSymbols = symbols
        }
        return formatter.format(amount)
    }
}

val LocalAppCurrency = staticCompositionLocalOf { AppCurrency.PHP }
