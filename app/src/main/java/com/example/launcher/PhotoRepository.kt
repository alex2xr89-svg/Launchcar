package com.example.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PhotoGalleryUiState(
    val photoPaths: List<String> = emptyList(),
    val activeIndex: Int = 0,
    val intervalSeconds: Int = PhotoRepository.DEFAULT_INTERVAL_SECONDS,
    val isPaused: Boolean = false,
    val activeBitmap: ImageBitmap? = null,
    val isImporting: Boolean = false
)

class PhotoRepository(private val context: Context) {

    private val photosDir: File by lazy {
        File(context.filesDir, "velo_photos").apply { mkdirs() }
    }

    @Volatile
    private var cachedPath: String? = null

    @Volatile
    private var cachedBitmap: ImageBitmap? = null

    suspend fun importPhotosFromUris(
        uris: List<Uri>,
        existingPaths: List<String>
    ): List<String> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext pruneMissingFiles(existingPaths)

        photosDir.mkdirs()
        val currentValid = pruneMissingFiles(existingPaths).toMutableList()
        val newlyImported = mutableListOf<String>()

        for (uri in uris.take(MAX_PHOTOS)) {
            val savedPath = copyDownscaledJpeg(uri)
            if (savedPath != null) {
                newlyImported.add(savedPath)
            }
        }

        if (newlyImported.isEmpty()) return@withContext currentValid

        val combined = (currentValid + newlyImported).distinct()
        val overflowCount = (combined.size - MAX_PHOTOS).coerceAtLeast(0)
        if (overflowCount > 0) {
            combined.take(overflowCount).forEach { evicted ->
                runCatching { File(evicted).delete() }
                if (cachedPath == evicted) {
                    cachedPath = null
                    cachedBitmap = null
                }
            }
        }
        combined.takeLast(MAX_PHOTOS)
    }

    suspend fun loadActivePhotoBitmap(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        if (cachedPath == path && cachedBitmap != null) {
            return@withContext cachedBitmap
        }
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            return@withContext null
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
            inMutable = false
        }
        val bitmap = runCatching {
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull() ?: return@withContext null

        val imageBitmap = bitmap.asImageBitmap()
        cachedPath = path
        cachedBitmap = imageBitmap
        imageBitmap
    }

    suspend fun deletePhotoFile(path: String) = withContext(Dispatchers.IO) {
        if (cachedPath == path) {
            cachedPath = null
            cachedBitmap = null
        }
        runCatching { File(path).delete() }
    }

    suspend fun clearAllPhotos(paths: List<String>) = withContext(Dispatchers.IO) {
        cachedPath = null
        cachedBitmap = null
        paths.forEach { path ->
            runCatching { File(path).delete() }
        }
        photosDir.listFiles()?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    fun pruneMissingFiles(paths: List<String>): List<String> {
        return paths.filter { path ->
            val file = File(path)
            file.exists() && file.isFile && file.length() > 0L
        }.take(MAX_PHOTOS)
    }

    fun trimMemory() {
        cachedPath = null
        cachedBitmap = null
    }

    private fun copyDownscaledJpeg(uri: Uri): String? {
        val resolver = context.contentResolver
        return try {
            val boundsOpts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_IMAGE_EDGE_PX * 2 ||
                (srcH / sampleSize) > MAX_IMAGE_EDGE_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            var bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
                readExifRotationDegrees(stream)
            } ?: 0

            val longest = maxOf(bitmap.width, bitmap.height)
            if (rotationDegrees != 0 || longest > MAX_IMAGE_EDGE_PX) {
                val matrix = Matrix()
                if (rotationDegrees != 0) {
                    matrix.postRotate(rotationDegrees.toFloat())
                }
                if (longest > MAX_IMAGE_EDGE_PX) {
                    val scale = MAX_IMAGE_EDGE_PX.toFloat() / longest.toFloat()
                    matrix.postScale(scale, scale)
                }
                val transformed = Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    bitmap.width,
                    bitmap.height,
                    matrix,
                    true
                )
                if (transformed !== bitmap) {
                    bitmap.recycle()
                    bitmap = transformed
                }
            }

            val outFile = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            bitmap.recycle()
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotationDegrees(inputStream: java.io.InputStream): Int {
        return runCatching {
            when (
                ExifInterface(inputStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    companion object {
        const val MAX_PHOTOS = 15
        const val MAX_IMAGE_EDGE_PX = 960
        const val JPEG_QUALITY = 82
        const val MIN_INTERVAL_SECONDS = 3
        const val MAX_INTERVAL_SECONDS = 3600
        const val DEFAULT_INTERVAL_SECONDS = 10

        val PRESET_INTERVALS_SECONDS = listOf(5, 10, 30, 60, 300)

        fun clampIntervalSeconds(seconds: Int): Int {
            return seconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)
        }

        fun formatIntervalLabel(seconds: Int): String {
            val s = clampIntervalSeconds(seconds)
            return when {
                s < 60 -> "${s}s"
                s % 60 == 0 -> "${s / 60}m"
                else -> "${s / 60}m ${s % 60}s"
            }
        }

        fun nextPhotoIndex(currentIndex: Int, totalCount: Int): Int {
            if (totalCount <= 0) return 0
            val safeCurrent = currentIndex.coerceIn(0, totalCount - 1)
            return (safeCurrent + 1) % totalCount
        }

        fun parseStoredPhotoList(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            return raw.split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_PHOTOS)
        }

        fun serializePhotoList(paths: List<String>): String {
            return paths
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_PHOTOS)
                .joinToString("|")
        }
    }
}
