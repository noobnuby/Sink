package com.noobnuby.sink.share

import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import com.noobnuby.sink.SinkApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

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
}
