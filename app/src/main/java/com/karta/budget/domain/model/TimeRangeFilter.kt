package com.karta.budget.domain.model

import java.time.Instant
import java.time.ZoneId

/**
 * Time-window filters for expense totals, category breakdowns, and feeds.
 */
enum class TimeRangeFilter(val label: String, private val inclusiveDays: Long) {
    TODAY("Today", 1L),
    LAST_3_DAYS("Last 3 Days", 3L),
    LAST_7_DAYS("Last 7 Days", 7L),
    LAST_30_DAYS("Last 30 Days", 30L);

    /**
     * Returns the inclusive start epoch-millis (00:00:00 of the earliest included day).
     */
    fun startTimestampMillis(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startDate = today.minusDays(inclusiveDays - 1L)
        return startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }
}
