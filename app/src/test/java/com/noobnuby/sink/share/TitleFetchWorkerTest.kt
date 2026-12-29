package com.noobnuby.sink.share

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import com.noobnuby.sink.SinkApp
import com.noobnuby.sink.data.ThumbnailStore
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowBitmapFactory

@RunWith(RobolectricTestRunner::class)
class TitleFetchWorkerTest {
    private val app = ApplicationProvider.getApplicationContext<SinkApp>()

    private suspend fun run(id: Long, attempt: Int = 0) =
        TestListenableWorkerBuilder<TitleFetchWorker>(app, TitleFetchWorker.inputFor(id), runAttemptCount = attempt)
            .build().doWork()

    @Test fun replacesSharedTitleWithPageTitle() = runBlocking {
        TestServer { Reply("<title>페이지</title>") }.use {
            val id = app.links.save(it.url, "임시")
            assertEquals(Result.success(), run(id))
            assertEquals("페이지", app.links.find(id)?.title)
        }
    }

    @Test fun keepsSharedTitleWhenPageHasNone() = runBlocking {
        TestServer { Reply("본문") }.use {
            val id = app.links.save(it.url, "임시")
            assertEquals(Result.success(), run(id))
            assertEquals("임시", app.links.find(id)?.title)
        }
    }

    @Test fun deletedLinkEndsQuietlyWithoutNetwork() = runBlocking {
        TestServer { Reply("<title>X</title>") }.use {
            val id = app.links.save(it.url, null)
            app.links.delete(id)
            assertEquals(Result.success(), run(id))
            assertTrue(it.requests.isEmpty())
        }
    }

    @Test fun retriesTemporaryErrorsOnlyLimitedTimes() = runBlocking {
        TestServer { Reply(status = 503) }.use {
            val id = app.links.save(it.url, "임시")
            assertEquals(Result.retry(), run(id))
            assertEquals(Result.retry(), run(id, TitleFetchWorker.MAX_ATTEMPTS - 2))
            assertEquals(Result.failure(), run(id, TitleFetchWorker.MAX_ATTEMPTS - 1))
            assertEquals("임시", app.links.find(id)?.title)
        }
    }

    private fun png(side: Int) = ByteArrayOutputStream().also {
        Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }.toByteArray()

    private fun pageWithImage(image: Reply) = TestServer { path ->
        if (path == "/i.png") image else Reply("<title>페이지</title><meta property='og:image' content='/i.png'>")
    }

    @Test fun savesThumbnail() = runBlocking {
        pageWithImage(Reply(type = "image/png", body = png(400))).use {
            val id = app.links.save(it.url, null)
            assertEquals(Result.success(), run(id))
            assertEquals(224, app.thumbnails.load(id)?.width)
            assertTrue(id in ThumbnailStore(app).versions.value)
        }
    }

    @Test fun brokenOrTinyImageKeepsTitleOnly() = runBlocking {
        // 기본값은 깨진 이미지도 가짜 비트맵으로 돌려준다.
        ShadowBitmapFactory.setAllowInvalidImageData(false)
        for (body in listOf(ByteArray(50), png(1))) {
            pageWithImage(Reply(type = "image/png", body = body)).use {
                val id = app.links.save(it.url, null)
                assertEquals(Result.success(), run(id))
                assertEquals("페이지", app.links.find(id)?.title)
                assertFalse(id in app.thumbnails.versions.value)
            }
        }
    }

    @Test fun imageErrorRetriesButTitleIsAlreadySaved() = runBlocking {
        pageWithImage(Reply(status = 503)).use {
            val id = app.links.save(it.url, null)
            assertEquals(Result.retry(), run(id))
            assertEquals("페이지", app.links.find(id)?.title)
        }
    }

    @Test fun backfillRunsOnceAfterUpdateOnly() = runBlocking {
        val id = app.links.save("https://a.com", null)
        val info = shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName)
        info.firstInstallTime = 1
        info.lastUpdateTime = 2
        val queued = mutableListOf<Long>()
        repeat(2) { backfillThumbnails(app) { link -> queued += link } }
        assertEquals(listOf(id), queued)
    }

    @Test fun freshInstallDoesNotBackfill() = runBlocking {
        app.links.save("https://a.com", null)
        backfillThumbnails(app) { error("예약하면 안 됨") }
    }
}
