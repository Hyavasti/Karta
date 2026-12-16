package com.karta.budget

import com.karta.budget.ui.settings.AppCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCurrencyTest {

    @Test
    fun `philippine peso formats with peso symbol and two decimal places`() {
        val formatted = AppCurrency.PHP.format(1250.5)
        assertEquals("₱1,250.50", formatted)
    }

    @Test
    fun `us dollar formats with dollar symbol and two decimal places`() {
        val formatted = AppCurrency.USD.format(1250.5)
        assertEquals("$1,250.50", formatted)
    }

    @Test
    fun `japanese yen formats with yen symbol and zero decimal places`() {
        val formatted = AppCurrency.JPY.format(1250.0)
        assertEquals("¥1,250", formatted)
    }

    @Test
    fun `every supported currency formats with its configured symbol`() {
        AppCurrency.entries.forEach { currency ->
            val formatted = currency.format(99.0)
            assertTrue(
                "Expected '$formatted' to contain '${currency.symbol}' for ${currency.code}",
                formatted.contains(currency.symbol)
            )
        }
    }
}
