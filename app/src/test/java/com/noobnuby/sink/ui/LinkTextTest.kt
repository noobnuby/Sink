package com.noobnuby.sink.ui

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LinkTextTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private val today = LocalDate.of(2026, 12, 30)

    private fun text(saved: LocalDate, hour: Int = 12) = savedDateText(
        ApplicationProvider.getApplicationContext<Context>().resources,
        saved.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
        today,
        zone,
    )

    @Test fun savedDates() {
        assertEquals("오늘", text(today, 0))
        assertEquals("어제", text(today.minusDays(1), 23))
        assertEquals("3일 전", text(today.minusDays(3)))
        assertEquals("6일 전", text(today.minusDays(6)))
        assertEquals("12월 23일", text(today.minusDays(7)))
        assertEquals("2025년 12월 30일", text(today.minusYears(1)))
        assertEquals("오늘", text(today.plusDays(2)))
    }

    @Test fun hosts() {
        assertEquals("example.com", hostOf("https://www.example.com:8080/a?b=c"))
        assertEquals("brunch.co.kr", hostOf("http://brunch.co.kr"))
        assertEquals("https:///x", hostOf("https:///x"))
    }
}
