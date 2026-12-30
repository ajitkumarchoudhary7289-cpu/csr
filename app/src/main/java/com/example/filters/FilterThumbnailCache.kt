package com.example.filters

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.R
import com.example.data.FaceLandmarkState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and caches real, visually distinct filter preview thumbnails by running
 * the exact BitmapFilterEngine (face warp + shader FX + color grade + AR overlay)
 * on our bundled studio portrait sample drawable.
 *
 * Results are cached both in memory (LruCache) and on disk (cacheDir) for instant scrolling.
 */
object FilterThumbnailCache {

    private val memoryCache = LruCache<String, Bitmap>(80)

    @Volatile
    private var basePortrait: Bitmap? = null

    /**
     * Normalized face landmark coordinates tuned to filter_sample_portrait_1798615872946.jpg
     * (centered smiling portrait) so every warp & AR overlay thumbnail lands accurately.
     */
    private val sampleFace = listOf(
        FaceLandmarkState(
            id = 1,
            boundsLeft = 0.24f,
            boundsTop = 0.16f,
            boundsRight = 0.76f,
            boundsBottom = 0.62f,
            leftEyeX = 0.41f,
            leftEyeY = 0.33f,
            rightEyeX = 0.61f,
            rightEyeY = 0.31f,
            noseX = 0.52f,
            noseY = 0.41f,
            mouthLeftX = 0.41f,
            mouthLeftY = 0.48f,
            mouthRightX = 0.62f,
            mouthRightY = 0.47f,
            mouthBottomX = 0.52f,
            mouthBottomY = 0.52f,
            leftCheekX = 0.36f,
            leftCheekY = 0.43f,
            rightCheekX = 0.66f,
            rightCheekY = 0.41f,
            headEulerAngleZ = -4f,
            headEulerAngleY = 0f,
            smilingProbability = 0.92f,
            leftEyeOpenProbability = 0.98f,
            rightEyeOpenProbability = 0.98f,
        )
    )

    private fun getBasePortrait(context: Context): Bitmap {
        basePortrait?.let { if (!it.isRecycled) return it }
        synchronized(this) {
            basePortrait?.let { if (!it.isRecycled) return it }
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inSampleSize = 4
            }
            val raw = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.filter_sample_portrait_1798615872946,
                opts,
            )
            val scaled = Bitmap.createScaledBitmap(raw, 210, 260, true)
            if (scaled !== raw) raw.recycle()
            basePortrait = scaled
            return scaled
        }
    }

    fun getCached(filterId: String): Bitmap? = memoryCache.get(filterId)

    suspend fun getOrRender(context: Context, filter: SnapFilter): Bitmap =
        withContext(Dispatchers.Default) {
            memoryCache.get(filter.id)?.let { return@withContext it }

            val thumbDir = File(context.cacheDir, "filter_thumbs_v2")
            if (!thumbDir.exists()) thumbDir.mkdirs()
            val diskFile = File(thumbDir, "${filter.id}.jpg")

            if (diskFile.exists() && diskFile.length() > 1000L) {
                runCatching { BitmapFactory.decodeFile(diskFile.absolutePath) }.getOrNull()?.let { loaded ->
                    memoryCache.put(filter.id, loaded)
                    return@withContext loaded
                }
            }

            val base = getBasePortrait(context)
            val rendered = if (filter.id == FilterCatalog.original.id) {
                base.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                BitmapFilterEngine.applyFilterAndOverlays(
                    source = base,
                    filter = filter,
                    intensity = 1f,
                    faces = sampleFace,
                )
            }

            memoryCache.put(filter.id, rendered)
            runCatching {
                FileOutputStream(diskFile).use { out ->
                    rendered.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
            }
            rendered
        }
}
