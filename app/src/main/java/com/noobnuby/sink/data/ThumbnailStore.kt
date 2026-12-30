package com.noobnuby.sink.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.os.Build
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 링크 id별로 카드에 맞게 줄인 대표 이미지를 파일로 보관한다. 없어져도 링크에는 영향이 없다. */
class ThumbnailStore(context: Context) {
    private val dir = File(context.filesDir, "thumbnails")
    private val state = MutableStateFlow(
        dir.listFiles().orEmpty()
            .mapNotNull { file -> file.name.toLongOrNull()?.let { it to file.lastModified() } }
            .toMap(),
    )

    /** 이미지가 있는 링크 id와, 이미지가 바뀌면 달라지는 값. */
    val versions: StateFlow<Map<Long, Long>> = state.asStateFlow()

    /** 쓸 수 없는 이미지면 false. */
    fun save(id: Long, image: ByteArray): Boolean {
        val thumbnail = shrink(image) ?: return false
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("썸네일 폴더를 만들지 못함")
        // 쓰다가 멈춰도 깨진 이미지가 남지 않게 다 쓴 뒤 이름을 바꾼다.
        val temporary = File(dir, "$id.tmp")
        temporary.outputStream().use { thumbnail.compress(FORMAT, 85, it) }
        if (!temporary.renameTo(file(id))) throw IOException("썸네일을 저장하지 못함")
        state.update { it + (id to System.nanoTime()) }
        return true
    }

    fun load(id: Long): Bitmap? = BitmapFactory.decodeFile(file(id).path)

    fun delete(id: Long) {
        file(id).delete()
        state.update { it - id }
    }

    private fun file(id: Long) = File(dir, "$id")

    private fun shrink(image: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(image, 0, image.size, options)
        val width = options.outWidth
        val height = options.outHeight
        // 해석할 수 없거나 1x1 같은 추적용 이미지
        if (minOf(width, height) < MIN_SIDE) return null
        // 아주 길쭉한 이미지는 카드에서 어차피 잘리므로 가운데만 남긴다.
        val croppedWidth = minOf(width.toFloat(), height * MAX_RATIO)
        val croppedHeight = minOf(height.toFloat(), width / MIN_RATIO)
        val scale = minOf(1f, MAX_SIDE / maxOf(croppedWidth, croppedHeight))
        options.inJustDecodeBounds = false
        options.inSampleSize = Integer.highestOneBit((1 / scale).toInt())
        val bitmap = BitmapFactory.decodeByteArray(image, 0, image.size, options) ?: return null
        return ThumbnailUtils.extractThumbnail(bitmap, (croppedWidth * scale).toInt(), (croppedHeight * scale).toInt())
    }

    private companion object {
        const val MAX_SIDE = 1080
        const val MIN_RATIO = 0.75f
        const val MAX_RATIO = 2f
        const val MIN_SIDE = 32

        @Suppress("DEPRECATION")
        val FORMAT =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
    }
}
