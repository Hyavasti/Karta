package com.karta.budget.data.local.converter

import androidx.room.TypeConverter
import com.karta.budget.domain.model.ExpenseCategory

/**
 * Room [TypeConverter] for persisting [ExpenseCategory] by enum name.
 */
class ExpenseCategoryConverter {
    @TypeConverter
    fun fromCategory(category: ExpenseCategory?): String? = category?.name

    @TypeConverter
    fun toCategory(value: String?): ExpenseCategory? =
        value?.let { name ->
            ExpenseCategory.entries.firstOrNull { it.name == name } ?: ExpenseCategory.OTHER
        }
}
