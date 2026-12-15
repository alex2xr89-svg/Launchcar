package com.example.launcher

import android.app.role.RoleManager
import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    // Ultra-compact in-memory icon cache (40 icons @ 64px ≈ 640 KB total)
    private val iconCache = object : LruCache<String, ImageBitmap>(40) {}

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
            .map { info ->
                val activityInfo = info.activityInfo
                val appInfo = activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = info.loadLabel(packageManager)?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: activityInfo.packageName
                AppEntry(
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    label = label,
                    isSystemApp = isSystem
                )
            }
            .distinctBy { it.uniqueKey }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }

    suspend fun loadAppIcon(app: AppEntry, sizePx: Int = 64): ImageBitmap? {
        iconCache.get(app.uniqueKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val component = ComponentName(app.packageName, app.activityName)
                val drawable = packageManager.getActivityIcon(component)
                val bitmap = drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
                iconCache.put(app.uniqueKey, bitmap)
                bitmap
            } catch (_: Exception) {
                try {
                    val drawable = packageManager.getApplicationIcon(app.packageName)
                    val bitmap = drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
                    iconCache.put(app.uniqueKey, bitmap)
                    bitmap
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                iconCache.evictAll()
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                iconCache.trimToSize(12)
            }
        }
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    fun getCachedIconCount(): Int = iconCache.size()

    fun launchApp(app: AppEntry): Boolean {
        return try {
            val componentIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(componentIntent)
            true
        } catch (_: Exception) {
            try {
                val fallback = packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (fallback != null) {
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun launchDialer(): Boolean {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun launchCamera(): Boolean {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun launchDeviceSettings(): Boolean {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun openBluetoothSettings(): Boolean {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun launchNavigation(installedApps: List<AppEntry>): Boolean {
        val navApp = installedApps.firstOrNull { app ->
            val name = app.normalizedLabel
            val pkg = app.packageName.lowercase()
            pkg.contains("maps") || pkg.contains("waze") || pkg.contains("osmand") ||
                name.contains("maps") || name.contains("mapas") || name.contains("waze") || name.contains("navi")
        }
        if (navApp != null && launchApp(navApp)) {
            return true
        }
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(geoIntent) }.isSuccess
    }

    fun launchMusicApp(installedApps: List<AppEntry>): Boolean {
        val musicApp = installedApps.firstOrNull { app ->
            val name = app.normalizedLabel
            val pkg = app.packageName.lowercase()
            pkg.contains("spotify") || pkg.contains("music") || pkg.contains("radio") ||
                name.contains("spotify") || name.contains("musica") || name.contains("radio") || name.contains("yt music")
        }
        if (musicApp != null && launchApp(musicApp)) {
            return true
        }
        val musicIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(musicIntent) }.isSuccess
    }

    fun dispatchMediaKey(keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val eventTime = SystemClock.uptimeMillis()
        val down = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
        val up = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
        audioManager.dispatchMediaKeyEvent(down)
        audioManager.dispatchMediaKeyEvent(up)
    }

    fun adjustMusicVolume(direction: Int): CarAudioSnapshot {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CarAudioSnapshot()
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        return getAudioSnapshot()
    }

    fun toggleMusicMute(): CarAudioSnapshot {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CarAudioSnapshot()
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_TOGGLE_MUTE,
            0
        )
        return getAudioSnapshot()
    }

    fun getAudioSnapshot(): CarAudioSnapshot {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CarAudioSnapshot()
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val percent = ((current * 100f) / max).toInt().coerceIn(0, 100)
        val isMuted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || current == 0
        return CarAudioSnapshot(
            volumePercent = percent,
            isMuted = isMuted,
            isMusicActive = audioManager.isMusicActive
        )
    }

    fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun suggestDefaultPins(apps: List<AppEntry>): List<String> {
        val preferredKeywords = listOf(
            "maps", "mapas", "waze",
            "spotify", "music", "musica", "radio",
            "youtube", "chrome", "browser",
            "phone", "telefono", "dialer",
            "settings", "ajustes"
        )
        val picked = mutableListOf<String>()
        for (keyword in preferredKeywords) {
            val match = apps.firstOrNull { app ->
                app.normalizedLabel.contains(keyword) && !picked.contains(app.packageName)
            }
            if (match != null) {
                picked.add(match.packageName)
            }
            if (picked.size >= 6) break
        }
        if (picked.size < 6) {
            for (app in apps) {
                if (!picked.contains(app.packageName)) {
                    picked.add(app.packageName)
                }
                if (picked.size >= 6) break
            }
        }
        return picked
    }
}

data class CarAudioSnapshot(
    val volumePercent: Int = 50,
    val isMuted: Boolean = false,
    val isMusicActive: Boolean = false
)
