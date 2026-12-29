package com.noobnuby.sink.reminder

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReminderSettings(val enabled: Boolean = true, val hour: Int = 21, val minute: Int = 0)

/** 값만 저장한다. 바꾼 뒤에는 호출한 쪽에서 [ReminderScheduler.reschedule]을 부른다. */
class ReminderSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        ReminderSettings().let {
            ReminderSettings(
                prefs.getBoolean("enabled", it.enabled),
                prefs.getInt("hour", it.hour),
                prefs.getInt("minute", it.minute),
            )
        },
    )
    val settings: StateFlow<ReminderSettings> = state.asStateFlow()

    fun update(value: ReminderSettings) {
        prefs.edit {
            putBoolean("enabled", value.enabled)
            putInt("hour", value.hour)
            putInt("minute", value.minute)
        }
        state.value = value
    }
}
