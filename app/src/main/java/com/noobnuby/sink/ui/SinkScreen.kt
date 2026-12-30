package com.noobnuby.sink.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SinkScreen(viewModel: MainViewModel) {
    // 설정에 다녀와도 목록의 스크롤 위치를 유지한다.
    val stateHolder = rememberSaveableStateHolder()
    if (viewModel.showingSettings) {
        BackHandler { viewModel.showingSettings = false }
        val reminder by viewModel.reminder.collectAsStateWithLifecycle()
        val theme by viewModel.theme.collectAsStateWithLifecycle()
        SettingsScreen(
            theme = theme,
            onThemeChange = viewModel::updateTheme,
            reminder = reminder,
            notificationsAllowed = viewModel.notificationsAllowed,
            onReminderChange = viewModel::updateReminder,
            onBack = { viewModel.showingSettings = false },
        )
    } else {
        stateHolder.SaveableStateProvider("links") { LinkListScreen(viewModel) }
    }
}
