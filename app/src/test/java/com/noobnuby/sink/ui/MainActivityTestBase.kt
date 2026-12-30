package com.noobnuby.sink.ui

import android.app.Application
import android.app.NotificationManager
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.noobnuby.sink.MainActivity
import com.noobnuby.sink.sinkApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.robolectric.Shadows.shadowOf

abstract class MainActivityTestBase {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    protected val app get() = rule.activity.sinkApp

    protected fun save(url: String, title: String?, at: Long = System.currentTimeMillis()) =
        runBlocking { app.links.save(url, title, at) }

    protected fun urls(isRead: Boolean) = runBlocking { app.links.observe(isRead).first().map { it.url } }

    protected fun waitForText(text: String) =
        rule.waitUntil(5_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    protected fun waitForNoText(text: String) =
        rule.waitUntil(5_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    protected fun openSettings() {
        rule.onNodeWithContentDescription("설정").performClick()
        waitForText("매일 알림")
    }

    protected fun allowNotifications(allowed: Boolean) =
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(allowed)

    protected fun startedIntents() = generateSequence { shadowOf(app as Application).nextStartedActivity }.toList()
}
