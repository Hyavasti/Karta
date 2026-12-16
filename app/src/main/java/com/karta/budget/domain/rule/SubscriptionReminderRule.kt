package com.karta.budget.domain.rule

import com.karta.budget.domain.model.BillingCycle
import java.time.Instant
import java.time.ZoneId

/**
 * Pure scheduling and due-window rules for subscription renewal reminders.
 */
object SubscriptionReminderRule {

    const val MILLIS_PER_DAY: Long = 86_400_000L

    fun reminderTriggerTimestamp(
        nextBillingTimestamp: Long,
        reminderDaysBefore: Int
    ): Long {
        val safeDays = reminderDaysBefore.coerceAtLeast(0)
        return nextBillingTimestamp - (safeDays * MILLIS_PER_DAY)
    }

    fun isDueForReminder(
        nextBillingTimestamp: Long,
        reminderDaysBefore: Int,
        nowMillis: Long
    ): Boolean {
        val triggerAt = reminderTriggerTimestamp(nextBillingTimestamp, reminderDaysBefore)
        return nowMillis in triggerAt..nextBillingTimestamp
    }

    fun computeNextBillingTimestamp(
        fromTimestamp: Long,
        cycle: BillingCycle,
        customIntervalDays: Int? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val startDate = Instant.ofEpochMilli(fromTimestamp).atZone(zoneId).toLocalDate()
        val nextDate = when (cycle) {
            BillingCycle.WEEKLY -> startDate.plusWeeks(1)
            BillingCycle.MONTHLY -> startDate.plusMonths(1)
            BillingCycle.QUARTERLY -> startDate.plusMonths(3)
            BillingCycle.YEARLY -> startDate.plusYears(1)
            BillingCycle.CUSTOM -> startDate.plusDays((customIntervalDays ?: 30).coerceAtLeast(1).toLong())
        }
        return nextDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }
}
