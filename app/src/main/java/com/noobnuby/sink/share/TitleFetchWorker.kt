package com.noobnuby.sink.share

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.noobnuby.sink.sinkApp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 저장된 링크의 제목과 썸네일을 페이지에서 가져온다. 실패해도 링크와 기존 제목은 그대로 둔다. */
class TitleFetchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val links = applicationContext.sinkApp.links
        // 그 사이 삭제된 링크
        val link = links.find(inputData.getLong(KEY_LINK_ID, 0)) ?: return Result.success()
        return try {
            withContext(Dispatchers.IO) {
                val page = fetchPage(link.url)
                // 이미지에서 실패해도 제목은 남도록 먼저 저장한다.
                page?.title?.let { links.setTitle(link.id, it) }
                page?.imageUrl?.let(::fetchImage)?.let { applicationContext.sinkApp.thumbnails.save(link.id, it) }
            }
            Result.success()
        } catch (e: IOException) {
            Log.w("Sink", "제목이나 썸네일을 가져오지 못함", e)
            if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        private const val KEY_LINK_ID = "link_id"

        fun workName(linkId: Long) = "title-$linkId"

        fun inputFor(linkId: Long): Data = workDataOf(KEY_LINK_ID to linkId)

        fun enqueue(context: Context, linkId: Long) {
            val request = OneTimeWorkRequestBuilder<TitleFetchWorker>()
                .setInputData(inputFor(linkId))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(workName(linkId), ExistingWorkPolicy.REPLACE, request)
        }
    }
}
