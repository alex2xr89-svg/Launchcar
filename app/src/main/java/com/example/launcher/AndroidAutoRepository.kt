package com.example.launcher

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

enum class AndroidAutoLaunchMode(val key: String) {
    FULLSCREEN("fullscreen"),
    SPLIT_SCREEN("split_screen");

    companion object {
        fun fromKey(key: String?): AndroidAutoLaunchMode =
            entries.firstOrNull { it.key == key } ?: FULLSCREEN
    }
}

data class AndroidAutoReceiverInfo(
    val packageName: String,
    val label: String,
    val isKnownReceiver: Boolean,
    val isInstalled: Boolean
)

data class AndroidAutoUiState(
    val preferredPackage: String = "",
    val launchMode: AndroidAutoLaunchMode = AndroidAutoLaunchMode.FULLSCREEN,
    val detectedReceivers: List<AndroidAutoReceiverInfo> = emptyList(),
    val activeReceiver: AndroidAutoReceiverInfo? = null
)

object AndroidAutoRepository {

    val KNOWN_RECEIVER_PACKAGES: List<Pair<String, String>> = listOf(
        "gb.xxy.hr" to "Headunit Reloaded",
        "gb.xxy.trial" to "Headunit Reloaded Trial",
        "com.zjinnova.zlink" to "ZLink",
        "com.zjinnova.zlink5" to "ZLink5",
        "com.zlink.zlink" to "ZLink",
        "com.tlink.tlink" to "TLink",
        "com.carletter.carletter" to "CarLetter",
        "cn.manstep.phonemirrorBox" to "AutoKit",
        "com.paplink" to "Carlinkit",
        "com.syu.carlink" to "CarLink",
        "com.suding.speedplay" to "SpeedPlay",
        "com.carbit.carlink" to "CarbitLink",
        "com.google.android.projection.gearhead" to "Android Auto"
    )

    private val RECEIVER_KEYWORDS = listOf(
        "zlink", "tlink", "carlink", "autokit", "headunit", "carplay",
        "android auto", "carletter", "speedplay", "carbit", "phonemirror"
    )

    fun resolveReceivers(
        installedApps: List<AppEntry>,
        preferredPackage: String
    ): Pair<List<AndroidAutoReceiverInfo>, AndroidAutoReceiverInfo?> {
        val appByPkg = installedApps.associateBy { it.packageName }
        val candidates = LinkedHashMap<String, AndroidAutoReceiverInfo>()

        for ((pkg, fallbackLabel) in KNOWN_RECEIVER_PACKAGES) {
            val installed = appByPkg[pkg]
            if (installed != null) {
                candidates[pkg] = AndroidAutoReceiverInfo(
                    packageName = pkg,
                    label = installed.label,
                    isKnownReceiver = true,
                    isInstalled = true
                )
            }
        }

        for (app in installedApps) {
            if (candidates.containsKey(app.packageName)) continue
            val normLabel = app.normalizedLabel
            val lowerPkg = app.packageName.lowercase()
            if (RECEIVER_KEYWORDS.any { kw -> normLabel.contains(kw) || lowerPkg.contains(kw) }) {
                candidates[app.packageName] = AndroidAutoReceiverInfo(
                    packageName = app.packageName,
                    label = app.label,
                    isKnownReceiver = true,
                    isInstalled = true
                )
            }
        }

        val trimmedPref = preferredPackage.trim()
        val preferredEntry = if (trimmedPref.isNotEmpty()) {
            candidates[trimmedPref] ?: appByPkg[trimmedPref]?.let { app ->
                AndroidAutoReceiverInfo(
                    packageName = app.packageName,
                    label = app.label,
                    isKnownReceiver = false,
                    isInstalled = true
                )
            }
        } else {
            null
        }

        if (preferredEntry != null && !candidates.containsKey(preferredEntry.packageName)) {
            candidates[preferredEntry.packageName] = preferredEntry
        }

        val detectedList = candidates.values.toList()
        val active = preferredEntry ?: detectedList.firstOrNull()
        return detectedList to active
    }

    fun launchReceiver(
        context: Context,
        installedApps: List<AppEntry>,
        targetPackage: String,
        launchMode: AndroidAutoLaunchMode
    ): Boolean {
        val pm = context.packageManager
        val matchedApp = installedApps.firstOrNull { it.packageName == targetPackage }
        val baseIntent = if (matchedApp != null) {
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(matchedApp.packageName, matchedApp.activityName)
            }
        } else {
            pm.getLaunchIntentForPackage(targetPackage)
        } ?: return false

        baseIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        )
        if (launchMode == AndroidAutoLaunchMode.SPLIT_SCREEN &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
        ) {
            baseIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            val splitSuccess = runCatching {
                val opts = ActivityOptions.makeBasic()
                context.startActivity(baseIntent, opts.toBundle())
            }.isSuccess
            if (splitSuccess) return true
        }

        // Standard fullscreen launch fallback
        val fallbackIntent = pm.getLaunchIntentForPackage(targetPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: baseIntent
        return runCatching {
            context.startActivity(fallbackIntent)
        }.isSuccess
    }

    fun isPackageLaunchable(pm: PackageManager, packageName: String): Boolean {
        return runCatching { pm.getLaunchIntentForPackage(packageName) != null }.getOrDefault(false)
    }
}
