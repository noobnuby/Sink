package com.noobnuby.sink.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "links", indices = [Index("url", unique = true)])
data class Link(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    /** 공유한 앱이 준 제목이나 페이지에서 가져온 제목. 없으면 화면에 url을 보여준다. */
    val title: String?,
    val savedAt: Long,
    val isRead: Boolean = false,
)
