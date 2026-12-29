package com.noobnuby.sink.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LinkRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(), SinkDatabase::class.java,
    ).build()
    private val repo = LinkRepository(db)

    @After fun close() = db.close()

    private suspend fun urls(isRead: Boolean) = repo.observe(isRead).first().map { it.url }

    @Test fun newestFirst() = runBlocking {
        repo.save("https://a.com", null, 1)
        repo.save("https://b.com", null, 2)
        assertEquals(listOf("https://b.com", "https://a.com"), urls(false))
    }

    @Test fun savingAgainMovesToTopAsUnreadWithoutDuplicating() = runBlocking {
        val id = repo.save("https://a.com", "제목", 1)
        repo.save("https://b.com", null, 2)
        repo.setRead(id, true)
        assertEquals(id, repo.save("https://a.com", null, 3))
        assertEquals(listOf("https://a.com", "https://b.com"), urls(false))
        assertEquals("제목", repo.find(id)?.title)
    }

    @Test fun readAndBack() = runBlocking {
        val id = repo.save("https://a.com", null, 1)
        repo.setRead(id, true)
        assertEquals(0, repo.unreadCount())
        assertEquals(listOf("https://a.com"), urls(true))
        repo.setRead(id, false)
        assertEquals(1, repo.unreadCount())
    }

    @Test fun undoDeleteRestoresSameLink() = runBlocking {
        val id = repo.save("https://a.com", "제목", 1)
        val link = repo.find(id)!!
        repo.delete(id)
        assertEquals(0, repo.unreadCount())
        repo.restore(link)
        assertEquals(link, repo.find(id))
    }

    @Test fun undoDeleteAfterResavingKeepsTheNewOne() = runBlocking {
        val link = repo.find(repo.save("https://a.com", null, 1))!!
        repo.delete(link.id)
        repo.save("https://a.com", null, 5)
        repo.restore(link)
        assertEquals(listOf(5L), repo.observe(false).first().map { it.savedAt })
    }
}
