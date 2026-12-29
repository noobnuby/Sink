package com.noobnuby.sink.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noobnuby.sink.data.Link
import com.noobnuby.sink.reminder.ReminderScheduler
import com.noobnuby.sink.reminder.ReminderSettings
import com.noobnuby.sink.sinkApp
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repository = app.sinkApp.links
    private val settingsStore = app.sinkApp.reminderSettings

    /** 아직 읽어오지 못했으면 null. */
    val unread = links(isRead = false)
    val read = links(isRead = true)
    val reminder: StateFlow<ReminderSettings> = settingsStore.settings

    var showingRead by mutableStateOf(false)
    var showingSettings by mutableStateOf(false)

    /** 방금 삭제해서 실행 취소할 수 있는 링크. */
    var deleted by mutableStateOf<Link?>(null)
        private set
    var notificationsAllowed by mutableStateOf(true)
        private set
    var today: LocalDate by mutableStateOf(LocalDate.now())
        private set

    private fun links(isRead: Boolean): StateFlow<List<Link>?> =
        repository.observe(isRead).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 앱 밖에서 바뀔 수 있는 값을 다시 읽는다. */
    fun refresh() {
        notificationsAllowed = NotificationManagerCompat.from(app).areNotificationsEnabled()
        today = LocalDate.now()
    }

    fun showUnread() {
        showingSettings = false
        showingRead = false
    }

    fun setRead(link: Link, isRead: Boolean) {
        viewModelScope.launch { repository.setRead(link.id, isRead) }
    }

    fun delete(link: Link) {
        viewModelScope.launch {
            // 화면에 그린 뒤 제목이 바뀌었을 수 있어 지우기 직전 값을 보관한다.
            val latest = repository.find(link.id) ?: return@launch
            repository.delete(latest.id)
            deleted = latest
        }
    }

    fun undoDelete(link: Link) {
        forgetDeleted(link)
        viewModelScope.launch { repository.restore(link) }
    }

    fun forgetDeleted(link: Link) {
        if (deleted == link) deleted = null
    }

    fun updateReminder(value: ReminderSettings) {
        settingsStore.update(value)
        ReminderScheduler(app).reschedule()
    }
}
