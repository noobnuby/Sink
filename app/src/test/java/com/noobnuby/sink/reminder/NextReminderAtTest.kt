package com.noobnuby.sink.reminder

import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class NextReminderAtTest {
    private fun check(expected: String, now: String, hour: Int = 21, minute: Int = 0) = assertEquals(
        ZonedDateTime.parse(expected).toInstant(),
        nextReminderAt(ZonedDateTime.parse(now), hour, minute).toInstant(),
    )

    @Test fun laterToday() =
        check("2026-12-30T21:00+09:00[Asia/Seoul]", "2026-12-30T20:59:59+09:00[Asia/Seoul]")

    @Test fun exactlyNowMeansTomorrow() =
        check("2026-12-31T21:00+09:00[Asia/Seoul]", "2026-12-30T21:00+09:00[Asia/Seoul]")

    @Test fun alreadyPassedCrossesYear() =
        check("2027-01-01T21:00+09:00[Asia/Seoul]", "2026-12-31T21:05+09:00[Asia/Seoul]")

    @Test fun keepsLocalTimeAcrossDaylightSavingChange() =
        check("2026-03-08T21:00-04:00[America/New_York]", "2026-03-07T21:00-05:00[America/New_York]")

    @Test fun timeSkippedByDaylightSavingMovesForward() =
        check("2026-03-08T03:30-04:00[America/New_York]", "2026-03-08T01:00-05:00[America/New_York]", 2, 30)

    @Test fun timeRepeatedByDaylightSavingRingsOnce() =
        check("2026-11-02T01:30-05:00[America/New_York]", "2026-11-01T01:30-04:00[America/New_York]", 1, 30)
}
