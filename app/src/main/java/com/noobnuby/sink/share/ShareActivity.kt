package com.noobnuby.sink.share

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import com.noobnuby.sink.R
import com.noobnuby.sink.sinkApp
import kotlinx.coroutines.runBlocking

/** 화면 없이 공유된 링크를 저장한다. Theme.NoDisplay라서 onCreate 안에서 반드시 finish()해야 한다. */
class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val message = try {
            saveSharedLink()
        } catch (e: Exception) {
            Log.e("Sink", "저장 실패", e)
            R.string.share_failed
        }
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun saveSharedLink(): Int {
        val url = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.let { extractUrl(it.toString()) }
            ?: return R.string.share_no_link
        val subject = intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.let { cleanTitle(it.toString()) }
        // 짧은 로컬 쓰기다. 끝나기 전에 화면을 닫으면 프로세스가 죽어 링크를 잃을 수 있어 기다린다.
        val id = runBlocking { sinkApp.links.save(url, subject) }
        try {
            TitleFetchWorker.enqueue(applicationContext, id)
        } catch (e: Exception) {
            // 링크는 이미 저장됐다. 제목만 못 가져온다.
            Log.w("Sink", "제목 가져오기 예약 실패", e)
        }
        return R.string.share_saved
    }
}
