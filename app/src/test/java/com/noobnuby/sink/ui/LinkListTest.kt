package com.noobnuby.sink.ui

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class LinkListTest : MainActivityTestBase() {
    @Test fun emptyListExplainsHowToSave() {
        waitForText("안 읽은 글이 없어요")
        rule.onNodeWithText("다른 앱에서 공유를 누르고 Sink를 고르면 여기에 저장돼요.").assertIsDisplayed()
    }

    @Test fun showsTitleHostAndCountAndFallsBackToUrl() {
        save("https://www.example.com/a", "SQLite")
        save("https://b.com/x", null)
        waitForText("안 읽음 2")
        rule.onNodeWithText("SQLite").assertIsDisplayed()
        rule.onNodeWithText("example.com · 오늘").assertIsDisplayed()
        rule.onNodeWithText("https://b.com/x").assertIsDisplayed()
    }

    @Test fun markReadThenBack() {
        save("https://a.com", "글")
        waitForText("글")
        rule.onNodeWithContentDescription("읽음으로 표시").performClick()
        waitForText("안 읽은 글이 없어요")
        assertEquals(listOf("https://a.com"), urls(true))

        rule.onNodeWithText("읽음").performClick()
        waitForText("글")
        rule.onNodeWithContentDescription("안 읽음으로 되돌리기").performClick()
        waitForText("읽은 글이 없어요")
        assertEquals(listOf("https://a.com"), urls(false))
    }

    @Test fun tappingOpensLinkWithoutMarkingRead() {
        val url = "https://a.com/1"
        val browser = ComponentName("browser", "browser.Main")
        shadowOf(app.packageManager).run {
            addActivityIfNotPresent(browser)
            addIntentFilterForActivity(
                browser,
                IntentFilter(Intent.ACTION_VIEW).apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    addDataScheme("https")
                },
            )
        }
        save(url, "글")
        waitForText("글")
        rule.onNodeWithText("글").performClick()
        val view = startedIntents().single { it.action == Intent.ACTION_VIEW }
        assertEquals(url, view.dataString)
        assertEquals(listOf(url), urls(false))
    }

    @Test fun noAppToOpenLinkShowsMessage() {
        shadowOf(app as Application).checkActivities(true)
        save("https://a.com", "글")
        waitForText("글")
        rule.onNodeWithText("글").performClick()
        rule.waitForIdle()
        assertEquals("이 링크를 열 수 있는 앱이 없어요", ShadowToast.getTextOfLatestToast())
    }

    @Test fun longPressDeletesAndUndoRestores() {
        val id = save("https://a.com", "글", 5)
        waitForText("글")
        rule.onNodeWithText("글").performTouchInput { longClick() }
        rule.onNodeWithText("삭제").performClick()
        waitForText("삭제했어요")
        assertTrue(urls(false).isEmpty())

        rule.onNodeWithText("실행 취소").performClick()
        waitForText("글")
        assertEquals(5L, runBlocking { app.links.find(id) }?.savedAt)
        waitForNoText("삭제했어요")
    }

    @Test fun newLinkIsVisibleWhenListWasAtTop() {
        repeat(30) { save("https://a.com/$it", "글 $it", it + 1L) }
        waitForText("글 29")
        save("https://new.com", "새 글")
        waitForText("새 글")
        rule.onNodeWithText("새 글").assertIsDisplayed()
    }

    @Test fun veryLongTitleKeepsCheckButtonUsable() {
        save("https://a.com", "아주 긴 제목 ".repeat(200))
        waitForText("안 읽음 1")
        rule.onNodeWithContentDescription("읽음으로 표시").assertIsDisplayed().performClick()
        waitForText("안 읽은 글이 없어요")
    }

    @Test fun movingToReadCanBeUndone() {
        save("https://a.com", "글")
        waitForText("글")
        rule.onNodeWithContentDescription("읽음으로 표시").performClick()
        waitForText("읽음으로 옮겼어요")
        rule.onNodeWithText("실행 취소").performClick()
        waitForText("글")
        assertEquals(listOf("https://a.com"), urls(false))
    }

    @Test fun thumbnailShowsOnlyWhenThereIsOneAndSurvivesUndo() {
        val id = save("https://a.com", "글")
        waitForText("글")
        rule.onNodeWithTag("thumbnail", useUnmergedTree = true).assertDoesNotExist()
        val png = ByteArrayOutputStream().also {
            Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        assertTrue(app.thumbnails.save(id, png))
        rule.waitForIdle()
        rule.onNodeWithTag("thumbnail", useUnmergedTree = true).assertIsDisplayed()

        rule.onNodeWithText("글").performTouchInput { longClick() }
        rule.onNodeWithText("삭제").performClick()
        waitForText("삭제했어요")
        rule.onNodeWithText("실행 취소").performClick()
        waitForText("글")
        rule.onNodeWithTag("thumbnail", useUnmergedTree = true).assertIsDisplayed()
    }
}
