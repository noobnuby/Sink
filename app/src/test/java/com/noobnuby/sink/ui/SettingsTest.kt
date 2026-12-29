package com.noobnuby.sink.ui

import android.app.AlarmManager
import android.provider.Settings
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsTest : MainActivityTestBase() {
    private fun nextAlarm() = shadowOf(app.getSystemService(AlarmManager::class.java))
        .scheduledAlarms.firstOrNull()?.triggerAtMs

    @Test fun turningReminderOffIsSavedAndCancelsAlarm() {
        openSettings()
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).performClick()
        rule.waitForIdle()
        assertFalse(app.reminderSettings.settings.value.enabled)
        assertNull(nextAlarm())
    }

    @Test fun changingReminderTimeIsSavedAndMovesAlarm() {
        openSettings()
        rule.onNodeWithText("알림 시간").performClick()
        rule.onNodeWithContentDescription("8 o'clock").performClick()
        rule.onNodeWithText("확인").performClick()
        rule.waitForIdle()
        assertEquals(20 to 0, app.reminderSettings.settings.value.let { it.hour to it.minute })
        assertEquals(LocalTime.of(20, 0), nextAlarm()?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() })
    }

    @Test fun permissionWarningFollowsSystemStateOnResume() {
        allowNotifications(false)
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        openSettings()
        rule.onNodeWithText("알림 권한이 꺼져 있어요").assertIsDisplayed()
        startedIntents()
        rule.onNodeWithText("시스템 설정 열기").performClick()
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, startedIntents().single().action)

        allowNotifications(true)
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitForNoText("알림 권한이 꺼져 있어요")
    }
}
