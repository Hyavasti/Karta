package com.karta.budget.ui.cards

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Formats 4 numeric digits (MMYY) as MM/YY without shifting cursor positions.
 */
class ExpirationDateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.take(4)
        val formatted = buildString {
            for (i in raw.indices) {
                if (i == 2) append('/')
                append(raw[i])
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return when {
                    offset <= 1 -> offset
                    offset <= 4 -> offset + 1
                    else -> formatted.length
                }.coerceAtMost(formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return when {
                    offset <= 2 -> offset
                    offset <= 5 -> offset - 1
                    else -> raw.length
                }.coerceAtMost(raw.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }

    companion object {
        fun isValidMmYy(rawDigits: String): Boolean {
            if (rawDigits.length != 4 || !rawDigits.all { it.isDigit() }) return false
            val month = rawDigits.substring(0, 2).toIntOrNull() ?: return false
            return month in 1..12
        }

        fun formatMmYy(rawDigits: String): String {
            if (rawDigits.length != 4) return rawDigits
            return "${rawDigits.substring(0, 2)}/${rawDigits.substring(2, 4)}"
        }
    }
}
