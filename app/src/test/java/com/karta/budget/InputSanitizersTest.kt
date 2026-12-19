package com.karta.budget

import com.karta.budget.domain.validation.InputSanitizers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InputSanitizersTest {

    @Test
    fun `sanitizeDecimalAmount disallows leading dot and limits to 2 decimals`() {
        assertEquals("", InputSanitizers.sanitizeDecimalAmount("."))
        assertEquals("5", InputSanitizers.sanitizeDecimalAmount(".5"))
        assertEquals("12.34", InputSanitizers.sanitizeDecimalAmount("12.3456"))
        assertEquals("12.34", InputSanitizers.sanitizeDecimalAmount("12.3.4"))
    }

    @Test
    fun `sanitizeDecimalAmount rejects values above 100 billion`() {
        assertEquals("100000000000", InputSanitizers.sanitizeDecimalAmount("100000000000"))
        assertEquals("100000000000", InputSanitizers.sanitizeDecimalAmount("1000000000009"))
    }

    @Test
    fun `validateDecimalAmount requires at least 1`() {
        assertNotNull(InputSanitizers.validateDecimalAmount("0"))
        assertNotNull(InputSanitizers.validateDecimalAmount("0.99"))
        assertNull(InputSanitizers.validateDecimalAmount("1"))
        assertNull(InputSanitizers.validateDecimalAmount("1.50"))
    }

    @Test
    fun `sanitizeWholeAmount strips decimals and leading zeros`() {
        assertEquals("1500", InputSanitizers.sanitizeWholeAmount("001500.75"))
        assertEquals("", InputSanitizers.sanitizeWholeAmount("000"))
    }

    @Test
    fun `sanitizeLettersOnly strips numbers emojis and special chars`() {
        assertEquals("Side Hustle", InputSanitizers.sanitizeLettersOnly("123 Side  Hustle!💸", 30))
        assertEquals("Abc", InputSanitizers.sanitizeLettersOnly("Abcdef", 3))
    }

    @Test
    fun `sanitizeCustomDays clamps to 1 to 365 without leading zero`() {
        assertEquals("", InputSanitizers.sanitizeCustomDays("0"))
        assertEquals("365", InputSanitizers.sanitizeCustomDays("0365"))
        assertEquals("365", InputSanitizers.sanitizeCustomDays("365"))
        assertEquals("36", InputSanitizers.sanitizeCustomDays("366"))
    }

    @Test
    fun `sanitizeExpiryDigits restricts month to 01 through 12`() {
        assertEquals("0", InputSanitizers.sanitizeExpiryDigits("00"))
        assertEquals("1", InputSanitizers.sanitizeExpiryDigits("13"))
        assertEquals("1231", InputSanitizers.sanitizeExpiryDigits("1231"))
        assertEquals("0529", InputSanitizers.sanitizeExpiryDigits("529"))
    }
}
