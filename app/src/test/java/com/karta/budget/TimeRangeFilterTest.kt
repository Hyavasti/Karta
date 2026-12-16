package com.karta.budget

import com.karta.budget.domain.model.TimeRangeFilter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeRangeFilterTest {

    private val utcZone = ZoneOffset.UTC

    // 2026-12-14T15:45:30Z
    private val fixedNowMillis = LocalDateTime.of(2026, 12, 14, 15, 45, 30)
        .toInstant(utcZone)
        .toEpochMilli()

    @Test
    fun `today filter starts at midnight of current day`() {
        val expected = LocalDate.of(2026, 12, 14)
            .atStartOfDay(utcZone)
            .toInstant()
            .toEpochMilli()

        val actual = TimeRangeFilter.TODAY.startTimestampMillis(
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `last 3 days filter starts two days prior at midnight`() {
        val expected = LocalDate.of(2026, 12, 12)
            .atStartOfDay(utcZone)
            .toInstant()
            .toEpochMilli()

        val actual = TimeRangeFilter.LAST_3_DAYS.startTimestampMillis(
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `last 7 days filter starts six days prior at midnight`() {
        val expected = LocalDate.of(2026, 12, 8)
            .atStartOfDay(utcZone)
            .toInstant()
            .toEpochMilli()

        val actual = TimeRangeFilter.LAST_7_DAYS.startTimestampMillis(
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `last 30 days filter crosses month boundary accurately`() {
        val expected = LocalDate.of(2026, 11, 15)
            .atStartOfDay(utcZone)
            .toInstant()
            .toEpochMilli()

        val actual = TimeRangeFilter.LAST_30_DAYS.startTimestampMillis(
            nowMillis = fixedNowMillis,
            zoneId = utcZone
        )

        assertEquals(expected, actual)
    }
}
