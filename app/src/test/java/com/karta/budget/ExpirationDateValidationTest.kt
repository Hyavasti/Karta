package com.karta.budget

import com.karta.budget.ui.cards.ExpirationDateVisualTransformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpirationDateValidationTest {

    @Test
    fun `validates MMYY digits with month between 01 and 12`() {
        assertTrue(ExpirationDateVisualTransformation.isValidMmYy("0128"))
        assertTrue(ExpirationDateVisualTransformation.isValidMmYy("1230"))
        assertFalse(ExpirationDateVisualTransformation.isValidMmYy("0028"))
        assertFalse(ExpirationDateVisualTransformation.isValidMmYy("1328"))
        assertFalse(ExpirationDateVisualTransformation.isValidMmYy("123"))
    }

    @Test
    fun `formats four raw digits as MM slash YY`() {
        assertEquals("08/29", ExpirationDateVisualTransformation.formatMmYy("0829"))
    }
}
