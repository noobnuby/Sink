package com.noobnuby.sink.ui

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class ThemeStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        prefs.getString("mode", null).let { saved -> ThemeMode.entries.find { it.name == saved } } ?: ThemeMode.SYSTEM,
    )
    val mode: StateFlow<ThemeMode> = state.asStateFlow()

    fun update(value: ThemeMode) {
        prefs.edit { putString("mode", value.name) }
        state.value = value
        // 앱을 켤 때 잠깐 보이는 시작 화면도 고른 테마를 따르게 한다. 시스템이 값을 기억한다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (value) {
                    ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                    ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                },
            )
        }
    }
}
