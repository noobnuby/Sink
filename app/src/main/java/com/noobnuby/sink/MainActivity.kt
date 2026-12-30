package com.noobnuby.sink

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.noobnuby.sink.ui.MainViewModel
import com.noobnuby.sink.ui.SinkScreen
import com.noobnuby.sink.ui.SinkTheme

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<MainViewModel> {
        viewModelFactory { initializer { MainViewModel(application) } }
    }

    // 결과는 onResume에서 다시 읽으므로 여기서 따로 처리하지 않는다.
    private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            showUnreadIfRequested(intent)
            requestNotificationPermissionOnce()
        }
        setContent {
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            SinkTheme(theme) { SinkScreen(viewModel) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        showUnreadIfRequested(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun showUnreadIfRequested(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_SHOW_UNREAD, false)) viewModel.showUnread()
    }

    private fun requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ASKED, false) ||
            checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        prefs.edit { putBoolean(KEY_ASKED, true) }
        permissionRequest.launch(permission)
    }

    companion object {
        /** 알림을 눌러 열 때 넣는 boolean extra. */
        const val EXTRA_SHOW_UNREAD = "show_unread"
        private const val KEY_ASKED = "asked_notification_permission"
    }
}
