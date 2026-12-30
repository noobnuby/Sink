package com.noobnuby.sink

import android.app.Application
import android.content.Context
import com.noobnuby.sink.data.LinkRepository
import com.noobnuby.sink.data.SinkDatabase
import com.noobnuby.sink.data.ThumbnailStore
import com.noobnuby.sink.reminder.ReminderScheduler
import com.noobnuby.sink.reminder.ReminderSettingsStore
import com.noobnuby.sink.ui.ThemeStore

class SinkApp : Application() {
    val links by lazy { LinkRepository(SinkDatabase.open(this)) }
    val thumbnails by lazy { ThumbnailStore(this) }
    val reminderSettings by lazy { ReminderSettingsStore(this) }
    val theme by lazy { ThemeStore(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler(this).reschedule()
    }
}

val Context.sinkApp: SinkApp get() = applicationContext as SinkApp
