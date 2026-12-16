package com.karta.budget.data.local.converter

import androidx.room.TypeConverter
import com.karta.budget.domain.model.BillingCycle

/**
 * Room [TypeConverter] for persisting [BillingCycle] by enum name.
 */
class BillingCycleConverter {
    @TypeConverter
    fun fromBillingCycle(cycle: BillingCycle?): String? = cycle?.name

    @TypeConverter
    fun toBillingCycle(value: String?): BillingCycle? =
        value?.let { name ->
            BillingCycle.entries.firstOrNull { it.name == name } ?: BillingCycle.MONTHLY
        }
}
