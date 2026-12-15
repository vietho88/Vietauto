package net.prototux.aare

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.prototux.aare.service.ProjectionService
import net.prototux.aare.updates.GitHubRelease
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** Checks only the owner's public repo. No account or GitHub token is embedded in the APK. */
object UpdateChecker {
    private const val CHECK_EVERY_MS = 6 * 60 * 60 * 1000L
    data class Update(val version: String, val url: String, val release: GitHubRelease)
    data class CheckResult(val version: String?, val newer: Boolean, val error: String? = null)
    private val _available = MutableStateFlow<Update?>(null)
    val available = _available.asStateFlow()
    private val lock = Any()
    private var checking = false

    private fun begin(): Boolean = synchronized(lock) { if (checking) false else { checking = true; true } }
    private fun finish() = synchronized(lock) { checking = false }

    fun refresh(context: Context, force: Boolean = false) {
        val settings = Settings(context.applicationContext)
        if (!BuildConfig.UPDATE_CHECK || !settings.checkUpdates) { _available.value = null; return }
        _available.value = cached(settings)
        if (ProjectionService.state.value.connected || (!force && !due(System.currentTimeMillis(), settings.updateLastCheckMs)) || !begin()) return
        thread(isDaemon = true, name = "vietauto-update-check") {
            try {
                settings.updateLastCheckMs = System.currentTimeMillis()
                runCatching { fetchLatest() }.getOrNull()?.let { remember(settings, it) }
            } finally { finish() }
        }
    }

    fun checkNow(context: Context, done: (CheckResult) -> Unit) {
        fun deliver(result: CheckResult) { Handler(Looper.getMainLooper()).post { done(result) } }
        if (!BuildConfig.UPDATE_CHECK) { deliver(CheckResult(null, false, "Bản này chưa bật cập nhật")); return }
        if (!begin()) { deliver(CheckResult(null, false, "Đang kiểm tra cập nhật")); return }
        val settings = Settings(context.applicationContext)
        thread(isDaemon = true, name = "vietauto-update-now") {
            val result = try {
                val release = fetchLatest()
                settings.updateLastCheckMs = System.currentTimeMillis()
                settings.updateDismissedVersion = null
                remember(settings, release)
                CheckResult(release.version, isNewer(release.version, BuildConfig.VERSION_NAME))
            } catch (e: Exception) {
                CheckResult(null, false, e.message ?: "Không kiểm tra được cập nhật")
            } finally { finish() }
            deliver(result)
        }
    }

    internal fun due(nowMs: Long, lastCheckMs: Long): Boolean = nowMs - lastCheckMs !in 0 until CHECK_EVERY_MS

    private fun remember(settings: Settings, release: GitHubRelease) {
        settings.updateReleaseJson = release.toJson()
        settings.updateLatestVersion = release.version
        settings.updateLatestUrl = release.pageUrl
        _available.value = cached(settings)
    }

    fun dismiss(context: Context) {
        val settings = Settings(context.applicationContext)
        settings.updateDismissedVersion = settings.updateLatestVersion
        _available.value = null
    }

    private fun cached(settings: Settings): Update? {
        val release = runCatching { GitHubRelease.fromCache(settings.updateReleaseJson ?: return null) }.getOrNull() ?: return null
        if (!isNewer(release.version, BuildConfig.VERSION_NAME) || release.version == settings.updateDismissedVersion) return null
        return Update(release.version, release.pageUrl, release)
    }

    private fun fetchLatest(): GitHubRelease {
        val connection = URL(GitHubRelease.API).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "VietAuto-VF6/${BuildConfig.VERSION_NAME}")
        try {
            when (val code = connection.responseCode) {
                200 -> Unit
                404 -> error("Repo vietho88/Vietauto chưa có Release kèm APK")
                403, 429 -> error("GitHub đang giới hạn lượt truy cập. Hãy thử lại sau")
                else -> error("Không đọc được GitHub Releases (HTTP $code)")
            }
            val bytes = connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(out.size() + count <= 2 * 1024 * 1024) { "Dữ liệu Release quá lớn" }
                    out.write(buffer, 0, count)
                }
                out.toByteArray()
            }
            return GitHubRelease.fromApi(bytes.toString(Charsets.UTF_8))
        } finally { connection.disconnect() }
    }

    internal fun isNewer(latest: String, installed: String): Boolean {
        val a = parts(latest)
        val b = parts(installed)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun parts(v: String): List<Int> = v.trim().removePrefix("v").takeWhile { it.isDigit() || it == '.' }
        .split('.').mapNotNull { it.toIntOrNull() }
}
