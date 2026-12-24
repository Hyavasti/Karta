package com.karta.budget.domain

import com.karta.budget.domain.model.ExpenseCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenseCategoryClassifierTest {

    @Test
    fun `user history match overrides keyword dictionary`() = runBlocking {
        // "Jollibee" normally maps to FOOD, but user history says OTHER
        val suggested = ExpenseCategoryClassifier.suggestCategory(
            title = "  Jollibee  ",
            lookupHistoryCategory = { ExpenseCategory.OTHER }
        )
        assertEquals(ExpenseCategory.OTHER, suggested)
    }

    @Test
    fun `ph merchants and everyday items map to expected categories`() {
        assertEquals(ExpenseCategory.ENTERTAINMENT, ExpenseCategoryClassifier.suggestFromKeywords("bar"))
        assertEquals(ExpenseCategory.ENTERTAINMENT, ExpenseCategoryClassifier.suggestFromKeywords("cinema"))
        assertEquals(ExpenseCategory.GROCERIES, ExpenseCategoryClassifier.suggestFromKeywords("pork"))
        assertEquals(ExpenseCategory.GROCERIES, ExpenseCategoryClassifier.suggestFromKeywords("liempo"))
        assertEquals(ExpenseCategory.GROCERIES, ExpenseCategoryClassifier.suggestFromKeywords("Mango"))
        assertEquals(ExpenseCategory.HEALTH, ExpenseCategoryClassifier.suggestFromKeywords("barber"))
        assertEquals(ExpenseCategory.TRANSPORT, ExpenseCategoryClassifier.suggestFromKeywords("gas"))
        assertEquals(ExpenseCategory.UTILITIES, ExpenseCategoryClassifier.suggestFromKeywords("Meralco"))
        assertEquals(ExpenseCategory.SUBSCRIPTIONS, ExpenseCategoryClassifier.suggestFromKeywords("Netflix"))
        assertEquals(ExpenseCategory.SHOPPING, ExpenseCategoryClassifier.suggestFromKeywords("Shopee"))
    }

    @Test
    fun `multi-word phrases match before single-word fallbacks`() {
        assertEquals(ExpenseCategory.UTILITIES, ExpenseCategoryClassifier.suggestFromKeywords("water bill"))
        assertEquals(ExpenseCategory.FOOD, ExpenseCategoryClassifier.suggestFromKeywords("grab food"))
        assertEquals(ExpenseCategory.FOOD, ExpenseCategoryClassifier.suggestFromKeywords("milk tea"))
        assertEquals(ExpenseCategory.TRANSPORT, ExpenseCategoryClassifier.suggestFromKeywords("move it"))
    }

    @Test
    fun `whole-word boundary prevents false substring matches`() {
        assertEquals(ExpenseCategory.OTHER, ExpenseCategoryClassifier.suggestFromKeywords("lasagna"))
        assertEquals(ExpenseCategory.OTHER, ExpenseCategoryClassifier.suggestFromKeywords("busy day"))
    }

    @Test
    fun `blank or unknown titles fall back to OTHER`() = runBlocking {
        assertEquals(
            ExpenseCategory.OTHER,
            ExpenseCategoryClassifier.suggestCategory(
                title = "   ",
                lookupHistoryCategory = { ExpenseCategory.FOOD }
            )
        )
        assertEquals(
            ExpenseCategory.OTHER,
            ExpenseCategoryClassifier.suggestCategory(
                title = "Random Unlisted Thing",
                lookupHistoryCategory = { null }
            )
        )
    }
}
