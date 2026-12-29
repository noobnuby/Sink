package com.noobnuby.sink.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {
    @Query("SELECT * FROM links WHERE isRead = :isRead ORDER BY savedAt DESC, id DESC")
    fun observe(isRead: Boolean): Flow<List<Link>>

    @Query("SELECT COUNT(*) FROM links WHERE isRead = 0")
    suspend fun countUnread(): Int

    @Query("SELECT id FROM links")
    suspend fun allIds(): List<Long>

    @Query("SELECT * FROM links WHERE id = :id")
    suspend fun find(id: Long): Link?

    @Query("SELECT * FROM links WHERE url = :url")
    suspend fun findByUrl(url: String): Link?

    @Insert
    suspend fun insert(link: Link): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(link: Link): Long

    @Update
    suspend fun update(link: Link)

    @Query("UPDATE links SET isRead = :isRead WHERE id = :id")
    suspend fun setRead(id: Long, isRead: Boolean)

    @Query("UPDATE links SET title = :title WHERE id = :id")
    suspend fun setTitle(id: Long, title: String)

    @Query("DELETE FROM links WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [Link::class], version = 1)
abstract class SinkDatabase : RoomDatabase() {
    abstract fun links(): LinkDao

    companion object {
        fun open(context: Context): SinkDatabase =
            Room.databaseBuilder(context, SinkDatabase::class.java, "sink.db").build()
    }
}
