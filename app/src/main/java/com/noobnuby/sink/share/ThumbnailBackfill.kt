package com.noobnuby.sink.share

import android.content.Context
import androidx.core.content.edit
import com.noobnuby.sink.sinkApp

private const val KEY_DONE = "backfilled_large"

/** 썸네일이 없거나 작던 0.2 이하에서 업데이트했으면 저장돼 있던 링크의 큰 이미지를 한 번만 예약한다. */
suspend fun backfillThumbnails(
    context: Context,
    enqueue: (Long) -> Unit = { TitleFetchWorker.enqueue(context, it) },
) {
    val prefs = context.getSharedPreferences("thumbnails", Context.MODE_PRIVATE)
    if (prefs.getBoolean(KEY_DONE, false)) return
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    if (info.lastUpdateTime > info.firstInstallTime) context.sinkApp.links.allIds().forEach(enqueue)
    prefs.edit { putBoolean(KEY_DONE, true) }
}
