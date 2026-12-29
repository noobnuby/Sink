package com.noobnuby.sink.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.noobnuby.sink.R
import com.noobnuby.sink.reminder.ReminderSettings
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    reminder: ReminderSettings,
    notificationsAllowed: Boolean,
    onReminderChange: (ReminderSettings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(BackIcon, stringResource(R.string.ui_back)) }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding)) {
            if (!notificationsAllowed) PermissionCard { openNotificationSettings(context) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(reminder.enabled, role = Role.Switch) {
                        onReminderChange(reminder.copy(enabled = it))
                    }
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_reminder), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.ui_reminder_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = reminder.enabled, onCheckedChange = null)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = reminder.enabled, role = Role.Button) { pickingTime = true }
                    .alpha(if (reminder.enabled) 1f else 0.38f)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.ui_reminder_time),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    timeText(context, reminder.hour, reminder.minute),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    if (pickingTime) {
        TimeDialog(
            reminder,
            onDismiss = { pickingTime = false },
            onConfirm = { hour, minute ->
                pickingTime = false
                onReminderChange(reminder.copy(hour = hour, minute = minute))
            },
        )
    }
}

@Composable
private fun PermissionCard(onOpenSettings: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ui_permission_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.ui_permission_body), style = MaterialTheme.typography.bodyMedium)
            TextButton(onOpenSettings, Modifier.align(Alignment.End)) {
                Text(
                    stringResource(R.string.ui_permission_open),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(reminder: ReminderSettings, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    val state = rememberTimePickerState(reminder.hour, reminder.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_reminder_time)) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { TimePicker(state) }
        },
        confirmButton = {
            TextButton({ onConfirm(state.hour, state.minute) }) { Text(stringResource(R.string.ui_confirm)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_cancel)) } },
    )
}

private fun timeText(context: Context, hour: Int, minute: Int): String {
    val time = Calendar.getInstance().apply {
        // 오늘이 서머타임으로 그 시각을 건너뛰는 날이어도 설정값 그대로 보이게 고정 날짜를 쓴다.
        set(2000, Calendar.JANUARY, 1, hour, minute)
    }.time
    return DateFormat.getTimeFormat(context).format(time)
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }
}
