package com.noobnuby.sink.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 재시작, 앱 업데이트, 시각/시간대 변경 뒤에 다시 예약한다. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler(context).reschedule()
    }
}
