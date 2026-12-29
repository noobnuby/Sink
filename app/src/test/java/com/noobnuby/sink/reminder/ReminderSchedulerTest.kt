package com.noobnuby.sink.reminder

import android.app.AlarmManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.noobnuby.sink.SinkApp
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ReminderSchedulerTest {
    private val app = ApplicationProvider.getApplicationContext<SinkApp>()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private var now = at("2026-12-30T20:00")
    private val scheduler = ReminderScheduler(app) { now }

    private fun at(local: String) = ZonedDateTime.parse("$local+09:00[Asia/Seoul]")

    private fun assertAlarms(vararg expected: String) = assertEquals(
        expected.map { at(it).toInstant().toEpochMilli() },
        alarms.scheduledAlarms.map { it.triggerAtMs },
    )

    /** SinkApp.onCreate가 실제 시각으로 잡은 예약을 테스트 시각으로 바꾼다. */
    @Before fun setUp() {
        app.reminderSettings.update(ReminderSettings(enabled = false))
        scheduler.reschedule()
        app.reminderSettings.update(ReminderSettings())
    }

    @Test fun repeatedCallsKeepOneWakeupAlarm() {
        scheduler.reschedule()
        scheduler.reschedule()
        assertAlarms("2026-12-30T21:00")
        assertEquals(AlarmManager.RTC_WAKEUP, alarms.scheduledAlarms.single().type)
    }

    @Test fun turningOffCancelsAndOnSchedulesAgain() {
        scheduler.reschedule()
        app.reminderSettings.update(ReminderSettings(enabled = false))
        scheduler.reschedule()
        assertAlarms()
        now = at("2026-12-30T21:05")
        app.reminderSettings.update(ReminderSettings())
        scheduler.reschedule()
        assertAlarms("2026-12-31T21:00")
    }

    @Test fun lateAlarmSurvivesAppStart() {
        scheduler.reschedule()
        now = at("2026-12-30T21:05")
        scheduler.reschedule()
        assertAlarms("2026-12-30T21:00")
    }

    @Test fun startCausedByTheAlarmSchedulesTomorrowOnly() {
        scheduler.reschedule()
        now = at("2026-12-30T21:05")
        alarms.fireAlarm(alarms.scheduledAlarms.single())
        scheduler.reschedule() // SinkApp.onCreate
        scheduler.reschedule() // ReminderReceiver
        assertAlarms("2026-12-31T21:00")
    }

    @Test fun changingTimeReplacesLateAlarm() {
        scheduler.reschedule()
        now = at("2026-12-30T21:05")
        app.reminderSettings.update(ReminderSettings(hour = 22, minute = 30))
        scheduler.reschedule()
        assertAlarms("2026-12-30T22:30")
    }

    @Test fun systemEventsSchedule() {
        assertAlarms()
        RescheduleReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(1, alarms.scheduledAlarms.size)
    }
}
