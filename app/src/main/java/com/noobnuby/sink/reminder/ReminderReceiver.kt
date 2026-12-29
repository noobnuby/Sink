package com.noobnuby.sink.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.noobnuby.sink.MainActivity
import com.noobnuby.sink.R
import com.noobnuby.sink.sinkApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 아래에서 실패해도 내일 알림은 남도록 먼저 예약한다.
        ReminderScheduler(context).reschedule()

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                notifyUnread(context)
            } catch (e: Exception) {
                Log.e("Sink", "알림을 보내지 못함", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun notifyUnread(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!context.sinkApp.reminderSettings.settings.value.enabled || !manager.areNotificationsEnabled()) return
        val count = context.sinkApp.links.unreadCount()
        if (count == 0) return

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openUnread = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .putExtra("show_unread", true) // MainActivity.EXTRA_SHOW_UNREAD
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            1,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.reminder_unread, count))
                .setContentIntent(openUnread)
                .setAutoCancel(true)
                .build(),
        )
    }

    private companion object {
        const val CHANNEL = "reminder"
    }
}
