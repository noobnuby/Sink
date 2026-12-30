package com.noobnuby.sink.ui

import android.Manifest
import android.content.Intent
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.noobnuby.sink.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class NavigationTest : MainActivityTestBase() {
    @Test fun reminderIntentReturnsToUnreadFromSettings() {
        rule.onNodeWithText("읽음").performClick()
        openSettings()
        rule.runOnUiThread {
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(
                rule.activity,
                Intent().putExtra(MainActivity.EXTRA_SHOW_UNREAD, true),
            )
        }
        waitForText("안 읽은 글이 없어요")
        rule.onNode(hasText("안 읽음") and isSelectable()).assertIsSelected()
    }

    @Test fun backFromSettingsReturnsToList() {
        openSettings()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitForText("안 읽은 글이 없어요")
        assertFalse(rule.activity.isFinishing)
    }

    @Test fun asksForNotificationPermissionOnlyOnFirstLaunch() {
        val first = shadowOf(rule.activity).lastRequestedPermission
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), first.requestedPermissions.toList())
        val second = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNull(shadowOf(second.get()).lastRequestedPermission)
        second.destroy()
    }
}
