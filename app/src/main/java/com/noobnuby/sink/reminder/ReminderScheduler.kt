package com.noobnuby.sink.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import com.noobnuby.sink.sinkApp
import java.time.ZonedDateTime

/** [now]보다 뒤에 처음 오는 [hour]:[minute]. 서머타임으로 없는 시각이면 건너뛴 만큼 뒤로 민다. */
fun nextReminderAt(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
    fun on(daysLater: Long) =
        now.toLocalDate().plusDays(daysLater).atTime(hour, minute).atZone(now.zone)
    return on(0).takeIf { it.isAfter(now) } ?: on(1)
}

class ReminderScheduler(
    private val context: Context,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("reminder_schedule", Context.MODE_PRIVATE)

    /** 저장된 설정대로 다음 알림을 예약한다. 꺼져 있으면 예약을 취소한다. 여러 번 불러도 안전하다. */
    fun reschedule() {
        val settings = context.sinkApp.reminderSettings.settings.value
        // FLAG_ONE_SHOT이라 알람이 울리는 순간 사라진다. 남아 있으면 아직 울리지 않은 것이다.
        val waiting = alarmIntent(PendingIntent.FLAG_NO_CREATE)
        if (!settings.enabled) {
            waiting?.let {
                alarmManager.cancel(it)
                it.cancel()
            }
            return
        }

        val now = now()
        val time = "${settings.hour}:${settings.minute}"
        val scheduledAt = prefs.getLong("at", Long.MAX_VALUE)
        // 시각이 지났는데 아직 안 울린 알람을 내일로 옮기면 오늘 알림이 사라지므로 그 시각 그대로 둔다.
        val isLate = waiting != null && prefs.getString("time", null) == time &&
            scheduledAt <= now.toInstant().toEpochMilli()
        val at = if (isLate) {
            scheduledAt
        } else {
            nextReminderAt(now, settings.hour, settings.minute).toInstant().toEpochMilli()
        }
        // 기록이 알람보다 뒤처지면 다음 실행 때 늦은 알람으로 착각하므로 먼저 확실히 쓴다.
        if (at != scheduledAt || prefs.getString("time", null) != time) {
            prefs.edit(commit = true) {
                putLong("at", at)
                putString("time", time)
            }
        }
        val alarm = alarmIntent(0)!!
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
        }
    }

    private fun alarmIntent(flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE or flags,
    )
}
