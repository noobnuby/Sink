package com.noobnuby.sink.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.noobnuby.sink.MainActivity
import com.noobnuby.sink.SinkApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ReminderReceiverTest {
    private val app = ApplicationProvider.getApplicationContext<SinkApp>()
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))

    private fun save(vararg urls: String) = runBlocking { urls.map { app.links.save(it, null) } }

    /** 실제 방송으로 보내고 goAsync의 finish까지 기다린다. */
    private fun ring(): List<Notification> {
        var finished = false
        val onFinished = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                finished = true
            }
        }
        app.sendOrderedBroadcast(Intent(app, ReminderReceiver::class.java), null, onFinished, null, 0, null, null)
        val deadline = System.nanoTime() + 10_000_000_000
        while (!finished && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertTrue("finish()가 불리지 않음", finished)
        return notifications.allNotifications
    }

    @Test fun showsUnreadCountAndOpensUnreadList() {
        save("https://a.com", "https://b.com")
        val notification = ring().single()
        assertEquals("안 읽은 글 2개", notification.extras.getString(Notification.EXTRA_TITLE))
        val intent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(ComponentName(app, MainActivity::class.java), intent.component)
        assertTrue(intent.getBooleanExtra("show_unread", false))
    }

    @Test fun ringingAgainReplacesNotification() {
        save("https://a.com")
        ring()
        assertEquals(1, ring().size)
    }

    @Test fun silentWhenEverythingWasRead() {
        val id = save("https://a.com").single()
        runBlocking { app.links.setRead(id, true) }
        assertEquals(0, ring().size)
    }

    @Test fun silentWhenTurnedOff() {
        save("https://a.com")
        app.reminderSettings.update(ReminderSettings(enabled = false))
        assertEquals(0, ring().size)
    }

    @Test fun silentWithoutPermissionButKeepsNextAlarm() {
        save("https://a.com")
        notifications.setNotificationsEnabled(false)
        assertEquals(0, ring().size)
        assertEquals(1, shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.size)
    }

    @Test fun finishesEvenIfDatabaseCannotOpen() {
        app.getDatabasePath("sink.db").mkdirs()
        assertEquals(0, ring().size)
    }
}
