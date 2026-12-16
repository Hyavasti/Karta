package com.karta.budget

import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.rule.SubscriptionReminderRule
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionReminderRuleTest {

    private val utcZone = ZoneOffset.UTC

    private val dec14Midnight = LocalDate.of(2026, 12, 14)
        .atStartOfDay(utcZone)
        .toInstant()
        .toEpochMilli()

    @Test
    fun `reminder is not due before lead time window opens`() {
        val dec18Midnight = dec14Midnight + (4 * SubscriptionReminderRule.MILLIS_PER_DAY)

        val due = SubscriptionReminderRule.isDueForReminder(
            nextBillingTimestamp = dec18Midnight,
            reminderDaysBefore = 3,
            nowMillis = dec14Midnight
        )

        assertFalse(due)
    }

    @Test
    fun `reminder is due at exact lead time boundary and up to billing timestamp`() {
        val dec17Midnight = dec14Midnight + (3 * SubscriptionReminderRule.MILLIS_PER_DAY)

        assertTrue(
            SubscriptionReminderRule.isDueForReminder(
                nextBillingTimestamp = dec17Midnight,
                reminderDaysBefore = 3,
                nowMillis = dec14Midnight
            )
        )
        assertTrue(
            SubscriptionReminderRule.isDueForReminder(
                nextBillingTimestamp = dec17Midnight,
                reminderDaysBefore = 3,
                nowMillis = dec17Midnight
            )
        )
    }

    @Test
    fun `reminder is not due after billing timestamp has passed`() {
        val dec17Midnight = dec14Midnight + (3 * SubscriptionReminderRule.MILLIS_PER_DAY)
        val dec18Midnight = dec17Midnight + SubscriptionReminderRule.MILLIS_PER_DAY

        val due = SubscriptionReminderRule.isDueForReminder(
            nextBillingTimestamp = dec17Midnight,
            reminderDaysBefore = 3,
            nowMillis = dec18Midnight
        )

        assertFalse(due)
    }

    @Test
    fun `computeNextBillingTimestamp advances accurately for every billing cycle`() {
        val weekly = SubscriptionReminderRule.computeNextBillingTimestamp(
            fromTimestamp = dec14Midnight,
            cycle = BillingCycle.WEEKLY,
            zoneId = utcZone
        )
        val monthly = SubscriptionReminderRule.computeNextBillingTimestamp(
            fromTimestamp = dec14Midnight,
            cycle = BillingCycle.MONTHLY,
            zoneId = utcZone
        )
        val quarterly = SubscriptionReminderRule.computeNextBillingTimestamp(
            fromTimestamp = dec14Midnight,
            cycle = BillingCycle.QUARTERLY,
            zoneId = utcZone
        )
        val yearly = SubscriptionReminderRule.computeNextBillingTimestamp(
            fromTimestamp = dec14Midnight,
            cycle = BillingCycle.YEARLY,
            zoneId = utcZone
        )
        val custom = SubscriptionReminderRule.computeNextBillingTimestamp(
            fromTimestamp = dec14Midnight,
            cycle = BillingCycle.CUSTOM,
            customIntervalDays = 10,
            zoneId = utcZone
        )

        assertEquals(LocalDate.of(2026, 12, 21).atStartOfDay(utcZone).toInstant().toEpochMilli(), weekly)
        assertEquals(LocalDate.of(2027, 1, 14).atStartOfDay(utcZone).toInstant().toEpochMilli(), monthly)
        assertEquals(LocalDate.of(2027, 3, 14).atStartOfDay(utcZone).toInstant().toEpochMilli(), quarterly)
        assertEquals(LocalDate.of(2027, 12, 14).atStartOfDay(utcZone).toInstant().toEpochMilli(), yearly)
        assertEquals(LocalDate.of(2026, 12, 24).atStartOfDay(utcZone).toInstant().toEpochMilli(), custom)
    }
}
