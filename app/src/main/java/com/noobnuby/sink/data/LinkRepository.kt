package com.noobnuby.sink.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class LinkRepository(private val db: SinkDatabase) {
    private val dao = db.links()

    /** 최근에 저장한 순서. */
    fun observe(isRead: Boolean): Flow<List<Link>> = dao.observe(isRead)

    suspend fun unreadCount(): Int = dao.countUnread()

    suspend fun allIds(): List<Long> = dao.allIds()

    suspend fun find(id: Long): Link? = dao.find(id)

    /** 저장이 끝난 뒤 링크 id를 돌려준다. 이미 있는 주소면 안 읽음으로 바꿔 맨 위로 올린다. */
    suspend fun save(url: String, sharedTitle: String?, now: Long = System.currentTimeMillis()): Long =
        db.withTransaction {
            val existing = dao.findByUrl(url)
            if (existing == null) {
                dao.insert(Link(url = url, title = sharedTitle, savedAt = now))
            } else {
                dao.update(existing.copy(title = existing.title ?: sharedTitle, savedAt = now, isRead = false))
                existing.id
            }
        }

    suspend fun setRead(id: Long, isRead: Boolean) = dao.setRead(id, isRead)

    suspend fun setTitle(id: Long, title: String) = dao.setTitle(id, title)

    suspend fun delete(id: Long) = dao.delete(id)

    /** 삭제 실행 취소. 그 사이 같은 주소가 다시 저장됐으면 새로 저장된 쪽을 유지한다. */
    suspend fun restore(link: Link) {
        dao.insertIfAbsent(link)
    }
}
