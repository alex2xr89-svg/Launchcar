package com.example.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String = "",
    val publishedAt: String = ""
)

sealed class AppUpdateCheckState {
    data object Idle : AppUpdateCheckState()
    data object Checking : AppUpdateCheckState()
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateCheckState()
    data class UpdateAvailable(
        val info: AppUpdateInfo,
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateCheckState()
    data class Error(val message: String) : AppUpdateCheckState()
}

object AppUpdateRepository {

    const val DEFAULT_GITHUB_REPO = "alex2xr89/Launchcar"
    const val APK_ASSET_NAME = "Velo-debug.apk"
    const val VERSION_JSON_ASSET_NAME = "version.json"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000
    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun normalizeRepoSlug(raw: String?): String {
        val cleaned = raw.orEmpty()
            .trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
        return if (REPO_SLUG_REGEX.matches(cleaned)) cleaned else DEFAULT_GITHUB_REPO
    }

    fun versionJsonUrl(repoSlug: String): String {
        val slug = normalizeRepoSlug(repoSlug)
        return "https://github.com/$slug/releases/latest/download/$VERSION_JSON_ASSET_NAME"
    }

    fun releasesPageUrl(repoSlug: String): String {
        val slug = normalizeRepoSlug(repoSlug)
        return "https://github.com/$slug/releases/latest"
    }

    fun fallbackApkUrl(repoSlug: String): String {
        val slug = normalizeRepoSlug(repoSlug)
        return "https://github.com/$slug/releases/latest/download/$APK_ASSET_NAME"
    }

    fun releaseApiUrl(repoSlug: String): String {
        val slug = normalizeRepoSlug(repoSlug)
        return "https://api.github.com/repos/$slug/releases/latest"
    }

    suspend fun checkForUpdate(
        repoSlug: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateCheckState = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(repoSlug)
        val urlString = versionJsonUrl(slug)
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "VeloLauncher/$currentVersionName")
            }
            val statusCode = connection.responseCode
            if (statusCode == HttpURLConnection.HTTP_NOT_FOUND) {
                val apiInfo = fetchLatestReleaseFromApi(slug, currentVersionName)
                    ?: return@withContext AppUpdateCheckState.Error(
                        "Aún no hay un Release con version.json en GitHub ($slug). Publica una versión (tag v*) o ejecuta el workflow de GitHub Actions en main."
                    )
                return@withContext if (isNewerVersion(apiInfo, currentVersionCode, currentVersionName)) {
                    AppUpdateCheckState.UpdateAvailable(
                        info = apiInfo,
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode
                    )
                } else {
                    AppUpdateCheckState.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode
                    )
                }
            }
            if (statusCode !in 200..299) {
                return@withContext AppUpdateCheckState.Error(
                    "GitHub respondió con código HTTP $statusCode."
                )
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val info = parseVersionJson(body, slug)
                ?: return@withContext AppUpdateCheckState.Error(
                    "El archivo version.json no tiene un formato válido."
                )
            if (isNewerVersion(info, currentVersionCode, currentVersionName)) {
                AppUpdateCheckState.UpdateAvailable(
                    info = info,
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode
                )
            } else {
                AppUpdateCheckState.UpToDate(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode
                )
            }
        } catch (_: UnknownHostException) {
            AppUpdateCheckState.Error(
                "Sin conexión a internet o sin DNS para alcanzar GitHub. Conecta el dispositivo a Wi-Fi o datos compartidos e intenta de nuevo."
            )
        } catch (_: SocketTimeoutException) {
            AppUpdateCheckState.Error(
                "Tiempo de espera agotado al conectar con GitHub. Revisa la señal de internet e intenta de nuevo."
            )
        } catch (_: ConnectException) {
            AppUpdateCheckState.Error(
                "No se pudo conectar con GitHub. Verifica tu conexión a internet."
            )
        } catch (e: Exception) {
            AppUpdateCheckState.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "No se pudo conectar con GitHub Releases."
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchLatestReleaseFromApi(
        slug: String,
        currentVersionName: String
    ): AppUpdateInfo? {
        var apiConn: HttpURLConnection? = null
        return try {
            apiConn = (URL(releaseApiUrl(slug)).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "VeloLauncher/$currentVersionName")
            }
            if (apiConn.responseCode !in 200..299) return null
            val body = apiConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseGitHubReleaseApiJson(body, slug)
        } catch (_: Exception) {
            null
        } finally {
            apiConn?.disconnect()
        }
    }

    fun parseGitHubReleaseApiJson(raw: String, repoSlug: String = DEFAULT_GITHUB_REPO): AppUpdateInfo? = runCatching {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return null
        val json = JSONObject(trimmed)
        val tagName = json.optString("tag_name", "").trim()
        val assets = json.optJSONArray("assets")
        var apkUrl = ""
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (name.equals(APK_ASSET_NAME, ignoreCase = true) && downloadUrl.isNotBlank()) {
                    apkUrl = downloadUrl
                    break
                }
                if (apkUrl.isBlank() && name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                    apkUrl = downloadUrl
                }
            }
        }
        if (apkUrl.isBlank()) return null
        val notes = json.optString("body", "").trim()
        val publishedAt = json.optString("published_at", "").trim()
        val cleanVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { "1.0" }
        AppUpdateInfo(
            versionCode = 0,
            versionName = cleanVersion,
            downloadUrl = apkUrl,
            releaseNotes = notes,
            publishedAt = publishedAt
        )
    }.getOrNull()

    fun parseVersionJson(raw: String, repoSlug: String = DEFAULT_GITHUB_REPO): AppUpdateInfo? = runCatching {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return null
        val json = JSONObject(trimmed)
        val versionCode = json.optInt("versionCode", -1)
        val versionName = json.optString("versionName", "").trim()
        if (versionCode <= 0 && versionName.isBlank()) return null
        val url = json.optString("apkUrl", "")
            .ifBlank { json.optString("downloadUrl", "") }
            .trim()
            .ifBlank { fallbackApkUrl(repoSlug) }
        val notes = json.optString("notes", "")
            .ifBlank { json.optString("releaseNotes", "") }
            .trim()
        val publishedAt = json.optString("publishedAt", "").trim()
        AppUpdateInfo(
            versionCode = versionCode.coerceAtLeast(0),
            versionName = versionName.ifBlank { versionCode.toString() },
            downloadUrl = url,
            releaseNotes = notes,
            publishedAt = publishedAt
        )
    }.getOrNull()

    fun isNewerVersion(
        remote: AppUpdateInfo,
        currentVersionCode: Int,
        currentVersionName: String
    ): Boolean {
        if (remote.versionCode > 0 && currentVersionCode > 0 && remote.versionCode != currentVersionCode) {
            return remote.versionCode > currentVersionCode
        }
        return compareSemVer(remote.versionName, currentVersionName) > 0
    }

    internal fun compareSemVer(remote: String, local: String): Int {
        val rParts = remote.removePrefix("v").removePrefix("V")
            .split('.', '-', '_')
            .mapNotNull { it.toIntOrNull() }
        val lParts = local.removePrefix("v").removePrefix("V")
            .split('.', '-', '_')
            .mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    /**
     * Opens the APK or GitHub Releases page in the system browser/downloader
     * without requesting restricted REQUEST_INSTALL_PACKAGES permission.
     */
    fun openExternalUrl(context: Context, url: String): Boolean {
        val safeUrl = url.trim()
        if (!safeUrl.startsWith("https://") && !safeUrl.startsWith("http://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
