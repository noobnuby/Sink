package com.noobnuby.sink.ui

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ThemeTest : MainActivityTestBase() {
    private fun lightStatusBar() = rule.runOnIdle {
        WindowCompat.getInsetsController(rule.activity.window, rule.activity.window.decorView).isAppearanceLightStatusBars
    }

    private fun choose(text: String) {
        rule.onNodeWithText(text).performScrollTo().performClick()
        rule.onNodeWithText(text).assertIsSelected()
    }

    @Test fun choiceIsAppliedAndSaved() {
        openSettings()
        rule.onNodeWithText("기기 설정").assertIsSelected()
        assertEquals(true, lightStatusBar())
        choose("어둡게")
        assertEquals(false, lightStatusBar())
        assertEquals(ThemeMode.DARK, ThemeStore(app).mode.value)
    }

    @Test @Config(qualifiers = "+night") fun lightWinsOverDarkDevice() {
        openSettings()
        assertEquals(false, lightStatusBar())
        choose("밝게")
        assertEquals(true, lightStatusBar())
        choose("기기 설정")
        assertEquals(ThemeMode.SYSTEM, ThemeStore(app).mode.value)
    }
}
