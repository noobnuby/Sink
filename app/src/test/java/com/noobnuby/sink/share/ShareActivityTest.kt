package com.noobnuby.sink.share

import android.annotation.SuppressLint
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.impl.WorkManagerImpl
import androidx.work.testing.WorkManagerTestInitHelper
import com.noobnuby.sink.SinkApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class ShareActivityTest {
    private val app = ApplicationProvider.getApplicationContext<SinkApp>()

    @Before fun setUp() = WorkManagerTestInitHelper.initializeTestWorkManager(app)

    /** onCreate만 부른다. 저장은 그 안에서 끝나야 한다. */
    private fun share(text: CharSequence?, subject: String? = null): String? {
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
        text?.let { intent.putExtra(Intent.EXTRA_TEXT, it) }
        subject?.let { intent.putExtra(Intent.EXTRA_SUBJECT, it) }
        val activity = Robolectric.buildActivity(ShareActivity::class.java, intent).create().get()
        assertTrue(activity.isFinishing)
        return ShadowToast.getTextOfLatestToast()
    }

    private fun saved() = runBlocking { app.links.observe(false).first() }

    @Test fun savesLinkWithSubjectAsTitle() {
        assertEquals("저장됨", share("좋은 글 https://a.com/1", " 임시\n제목 "))
        assertEquals(listOf("https://a.com/1" to "임시 제목"), saved().map { it.url to it.title })
    }

    @Test fun savesWithoutSubject() {
        assertEquals("저장됨", share(android.text.SpannableString("https://a.com"), " "))
        assertEquals(listOf<String?>(null), saved().map { it.title })
    }

    @Test fun textWithoutLinkIsNotSaved() {
        assertEquals("링크가 없어요", share("그냥 글"))
        assertEquals("링크가 없어요", share(null))
        assertTrue(saved().isEmpty())
    }

    @Test fun failedSaveSaysSo() {
        app.getDatabasePath("sink.db").mkdirs()
        assertEquals("저장하지 못했어요", share("https://a.com"))
    }

    @Test fun schedulesTitleFetchWhenOnline() {
        share("https://a.com")
        val work = WorkManager.getInstance(app)
            .getWorkInfosForUniqueWork(TitleFetchWorker.workName(saved().single().id)).get().single()
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }

    @SuppressLint("RestrictedApi")
    @Test fun schedulingFailureStillCountsAsSaved() {
        WorkManagerImpl.setDelegate(null)
        assertEquals("저장됨", share("https://a.com"))
        assertEquals(1, saved().size)
    }
}
