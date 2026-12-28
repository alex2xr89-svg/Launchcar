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

    @Volatile
    private var cachedWallpaperPath: String? = null

    @Volatile
    private var cachedWallpaperBitmap: ImageBitmap? = null

    private val wallpaperFile: File by lazy {
        File(context.filesDir, "velo_wallpaper.jpg")
    }

    suspend fun importPhotosFromUris(
        uris: List<Uri>,
        existingPaths: List<String>,
        protectedPaths: Set<String> = emptySet()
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
                if (evicted !in protectedPaths) {
                    runCatching { File(evicted).delete() }
                }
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

    suspend fun deletePhotoFile(
        path: String,
        protectedPaths: Set<String> = emptySet()
    ) = withContext(Dispatchers.IO) {
        if (cachedPath == path) {
            cachedPath = null
            cachedBitmap = null
        }
        if (path !in protectedPaths) {
            runCatching { File(path).delete() }
        }
    }

    suspend fun clearAllPhotos(
        paths: List<String>,
        protectedPaths: Set<String> = emptySet()
    ) = withContext(Dispatchers.IO) {
        cachedPath = null
        cachedBitmap = null
        paths.forEach { path ->
            if (path !in protectedPaths) {
                runCatching { File(path).delete() }
            }
        }
        if (protectedPaths.isEmpty()) {
            photosDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        } else {
            val activeSet = paths.toSet()
            photosDir.listFiles()?.forEach { file ->
                val abs = file.absolutePath
                if (abs !in protectedPaths && abs in activeSet) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    fun pruneMissingFiles(paths: List<String>): List<String> {
        return paths.filter { path ->
            val file = File(path)
            file.exists() && file.isFile && file.length() > 0L
        }.take(MAX_PHOTOS)
    }

    suspend fun encodePhotoForSyncJpegBytes(
        path: String,
        maxEdgePx: Int = SYNC_MAX_EDGE_PX,
        quality: Int = SYNC_JPEG_QUALITY
    ): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return@withContext null
        return@withContext runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while ((srcW / sampleSize) > maxEdgePx * 2 || (srcH / sampleSize) > maxEdgePx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: return@runCatching null
            val longest = maxOf(decoded.width, decoded.height)
            val scaled = if (longest > maxEdgePx) {
                val scale = maxEdgePx.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }
            try {
                java.io.ByteArrayOutputStream(16_384).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 88), out)
                    out.toByteArray()
                }
            } finally {
                if (scaled !== decoded && !scaled.isRecycled) scaled.recycle()
                if (!decoded.isRecycled) decoded.recycle()
            }
        }.getOrNull()
    }

    suspend fun saveSyncedPhotoBytes(
        id: String,
        jpegBytes: ByteArray,
        existingPaths: List<String>,
        clearFirst: Boolean = false,
        protectedPaths: Set<String> = emptySet(),
        ownerTag: String = ""
    ): List<String> = withContext(Dispatchers.IO) {
        if (jpegBytes.isEmpty()) return@withContext pruneMissingFiles(existingPaths)
        photosDir.mkdirs()

        val validCheck = runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, opts)
            opts.outWidth > 0 && opts.outHeight > 0
        }.getOrDefault(false)
        if (!validCheck) return@withContext pruneMissingFiles(existingPaths)

        val current = if (clearFirst) {
            cachedPath = null
            cachedBitmap = null
            if (protectedPaths.isEmpty()) {
                photosDir.listFiles()?.forEach { runCatching { it.delete() } }
            } else {
                existingPaths.forEach { path ->
                    if (path !in protectedPaths) {
                        runCatching { File(path).delete() }
                    }
                }
            }
            mutableListOf()
        } else {
            pruneMissingFiles(existingPaths).toMutableList()
        }

        val safeOwner = ownerTag.replace(Regex("[^a-zA-Z0-9_-]"), "").take(18)
        val safeId = id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)
            .ifBlank { UUID.randomUUID().toString() }
        val fileName = if (safeOwner.isNotEmpty()) {
            "sync_${safeOwner}_${safeId}.jpg"
        } else {
            "sync_${safeId}.jpg"
        }
        val outFile = File(photosDir, fileName)
        val wrote = runCatching {
            FileOutputStream(outFile).use { fos ->
                fos.write(jpegBytes)
                fos.flush()
            }
            outFile.exists() && outFile.length() > 0L
        }.getOrDefault(false)
        if (!wrote) return@withContext current

        // Refresh active cached bitmap if this exact file path was overwritten
        if (cachedPath == outFile.absolutePath) {
            cachedPath = null
            cachedBitmap = null
        }

        val combined = (current.filterNot { it == outFile.absolutePath } + outFile.absolutePath).distinct()
        val overflowCount = (combined.size - MAX_PHOTOS).coerceAtLeast(0)
        if (overflowCount > 0) {
            combined.take(overflowCount).forEach { evicted ->
                if (evicted !in protectedPaths) {
                    runCatching { File(evicted).delete() }
                }
                if (cachedPath == evicted) {
                    cachedPath = null
                    cachedBitmap = null
                }
            }
        }
        combined.takeLast(MAX_PHOTOS)
    }

    suspend fun importWallpaperFromUri(
        uri: Uri,
        previousPath: String = "",
        protectedPaths: Set<String> = emptySet()
    ): String? = withContext(Dispatchers.IO) {
        val targetFile = File(context.filesDir, "velo_wallpaper_${UUID.randomUUID()}.jpg")
        val saved = copyDownscaledJpegToFile(
            uri = uri,
            outFile = targetFile,
            maxEdgePx = WALLPAPER_MAX_EDGE_PX,
            quality = WALLPAPER_JPEG_QUALITY
        )
        if (saved != null) {
            if (previousPath.isNotBlank() && previousPath != saved && previousPath !in protectedPaths) {
                runCatching { File(previousPath).delete() }
            }
            cachedWallpaperPath = null
            cachedWallpaperBitmap = null
        }
        saved
    }

    suspend fun loadWallpaperBitmap(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        if (cachedWallpaperPath == path && cachedWallpaperBitmap != null) {
            return@withContext cachedWallpaperBitmap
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
        cachedWallpaperPath = path
        cachedWallpaperBitmap = imageBitmap
        imageBitmap
    }

    suspend fun clearWallpaper(
        currentPath: String = "",
        protectedPaths: Set<String> = emptySet()
    ) = withContext(Dispatchers.IO) {
        cachedWallpaperPath = null
        cachedWallpaperBitmap = null
        if (currentPath.isNotBlank() && currentPath !in protectedPaths) {
            runCatching { File(currentPath).delete() }
        }
        if (wallpaperFile.absolutePath !in protectedPaths) {
            runCatching { wallpaperFile.delete() }
        }
    }

    fun trimMemory() {
        cachedPath = null
        cachedBitmap = null
        cachedWallpaperPath = null
        cachedWallpaperBitmap = null
    }

    private fun copyDownscaledJpeg(uri: Uri): String? {
        val outFile = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
        return copyDownscaledJpegToFile(uri, outFile, MAX_IMAGE_EDGE_PX, JPEG_QUALITY)
    }

    private fun copyDownscaledJpegToFile(
        uri: Uri,
        outFile: File,
        maxEdgePx: Int,
        quality: Int
    ): String? {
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
            while ((srcW / sampleSize) > maxEdgePx * 2 ||
                (srcH / sampleSize) > maxEdgePx * 2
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
            if (rotationDegrees != 0 || longest > maxEdgePx) {
                val matrix = Matrix()
                if (rotationDegrees != 0) {
                    matrix.postRotate(rotationDegrees.toFloat())
                }
                if (longest > maxEdgePx) {
                    val scale = maxEdgePx.toFloat() / longest.toFloat()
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

            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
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
        const val SYNC_MAX_EDGE_PX = 640
        const val SYNC_JPEG_QUALITY = 72
        const val WALLPAPER_MAX_EDGE_PX = 1280
        const val WALLPAPER_JPEG_QUALITY = 86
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
