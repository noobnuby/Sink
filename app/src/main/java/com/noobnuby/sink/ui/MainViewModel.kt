package com.noobnuby.sink.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noobnuby.sink.data.Link
import com.noobnuby.sink.reminder.ReminderScheduler
import com.noobnuby.sink.reminder.ReminderSettings
import com.noobnuby.sink.share.backfillThumbnails
import com.noobnuby.sink.sinkApp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 화면 아래 안내에서 되돌릴 수 있는 마지막 동작. [link]는 바꾸기 전 상태다. */
sealed interface Undoable {
    val link: Link

    data class Deleted(override val link: Link) : Undoable
    data class Moved(override val link: Link) : Undoable
}

class MainViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repository = app.sinkApp.links
    private val thumbnailStore = app.sinkApp.thumbnails
    private val settingsStore = app.sinkApp.reminderSettings

    /** 아직 읽어오지 못했으면 null. */
    val unread = links(isRead = false)
    val read = links(isRead = true)
    val thumbnails: StateFlow<Map<Long, Long>> = thumbnailStore.versions
    val reminder: StateFlow<ReminderSettings> = settingsStore.settings
    val theme: StateFlow<ThemeMode> = app.sinkApp.theme.mode

    var showingRead by mutableStateOf(false)
    var showingSettings by mutableStateOf(false)

    var undoable by mutableStateOf<Undoable?>(null)
        private set
    var notificationsAllowed by mutableStateOf(true)
        private set
    var today: LocalDate by mutableStateOf(LocalDate.now())
        private set

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // 삭제 안내가 끝나기 전에 앱이 꺼져 남은 이미지를 치운다.
            val saved = thumbnailStore.versions.value.keys
            (saved - repository.allIds().toSet()).forEach(thumbnailStore::delete)
            backfillThumbnails(app)
        }
    }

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

    fun loadThumbnail(id: Long): Bitmap? = thumbnailStore.load(id)

    fun toggleRead(link: Link) {
        viewModelScope.launch {
            repository.setRead(link.id, !link.isRead)
            undoable = Undoable.Moved(link)
        }
    }

    fun delete(link: Link) {
        viewModelScope.launch {
            // 화면에 그린 뒤 제목이 바뀌었을 수 있어 지우기 직전 값을 보관한다.
            val latest = repository.find(link.id) ?: return@launch
            repository.delete(latest.id)
            undoable = Undoable.Deleted(latest)
        }
    }

    fun undo(action: Undoable) {
        if (undoable == action) undoable = null
        viewModelScope.launch {
            when (action) {
                is Undoable.Deleted -> repository.restore(action.link)
                is Undoable.Moved -> repository.setRead(action.link.id, action.link.isRead)
            }
        }
    }

    /** 안내가 사라져 더는 되돌릴 수 없다. */
    fun forget(action: Undoable) {
        if (undoable == action) undoable = null
        if (action is Undoable.Deleted) {
            viewModelScope.launch(Dispatchers.IO) { thumbnailStore.delete(action.link.id) }
        }
    }

    fun updateTheme(value: ThemeMode) = app.sinkApp.theme.update(value)

    fun updateReminder(value: ReminderSettings) {
        settingsStore.update(value)
        ReminderScheduler(app).reschedule()
    }
}
