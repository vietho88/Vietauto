package net.prototux.aare.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.prototux.aare.service.ProjectionService
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object AppUpdateInstaller {
    data class State(val downloading: Boolean = false, val bytes: Long = 0, val total: Long = 0,
        val ready: File? = null, val release: GitHubRelease? = null, val error: String? = null)
    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var download: Job? = null

    @Synchronized
    fun start(context: Context, release: GitHubRelease) {
        if (download?.isActive == true) return
        if (ProjectionService.state.value.connected) {
            _state.value = State(error = "Ngắt kết nối xe trước khi cập nhật ứng dụng")
            return
        }
        val app = context.applicationContext
        _state.value = State(downloading = true, total = release.size, release = release)
        download = scope.launch {
            val folder = File(app.cacheDir, "updates").apply { mkdirs() }
            val partial = File(folder, "vietauto-update.part")
            val target = File(folder, "vietauto-update.apk")
            var connection: HttpURLConnection? = null
            try {
                require(GitHubRelease.validAssetUrl(release.apkUrl)) { "Nguồn APK không đúng repo đã cấu hình" }
                val activeConnection = openDownload(URL(release.apkUrl))
                connection = activeConnection
                partial.outputStream().use { output -> activeConnection.inputStream.use { input ->
                    var lastReported = 0L
                    copyUpdateApk(input, output, release.size, release.sha256) { bytes ->
                        ensureActive()
                        if (bytes - lastReported >= 128 * 1024 || bytes == release.size) {
                            lastReported = bytes
                            _state.value = State(true, bytes, release.size, release = release)
                        }
                    }
                } }
                verify(app, partial, release)
                require(!target.exists() || target.delete()) { "Không thay được tệp cập nhật cũ" }
                require(partial.renameTo(target)) { "Không lưu được APK cập nhật" }
                _state.value = State(bytes = release.size, total = release.size, ready = target, release = release)
            } catch (e: Exception) {
                partial.delete()
                _state.value = State(error = e.message ?: "Không tải được APK", release = release)
            } finally { connection?.disconnect() }
        }
    }

    private fun openDownload(first: URL): HttpURLConnection {
        var url = first
        repeat(6) {
            val host = url.host.lowercase()
            require(url.protocol == "https" && url.userInfo == null && (host == "github.com" || host.endsWith(".githubusercontent.com"))) {
                "Đường dẫn tải không thuộc máy chủ GitHub"
            }
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "VietAuto-VF6")
            val code = c.responseCode
            if (code == 200) return c
            val location = c.getHeaderField("Location")
            c.disconnect()
            require(code in listOf(301, 302, 303, 307, 308) && location != null) { "Không tải được APK (HTTP $code)" }
            url = URL(url, location)
        }
        error("GitHub chuyển hướng tải quá nhiều lần")
    }

    @Suppress("DEPRECATION")
    private fun signerHashes(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return signatures.orEmpty().mapTo(HashSet()) { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun verify(context: Context, file: File, release: GitHubRelease) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val apk = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: error("Tệp tải về không phải APK hợp lệ")
        val installed = pm.getPackageInfo(context.packageName, flags)
        require(acceptsUpdateApk(apk.packageName, versionCode(apk), signerHashes(apk), context.packageName,
            versionCode(installed), signerHashes(installed))) { "APK phải đúng VietAuto, có phiên bản cao hơn và cùng khóa ký" }
        require(apk.versionName?.removePrefix("v")?.substringBefore('-') == release.version.substringBefore('-')) {
            "Phiên bản APK không trùng với GitHub Release"
        }
    }

    fun install(context: Context) {
        val current = _state.value
        val file = current.ready ?: return
        val release = current.release ?: return
        try {
            check(!ProjectionService.state.value.connected) { "Ngắt kết nối xe trước khi cài cập nhật" }
            if (Build.VERSION.SDK_INT >= 26) check(context.packageManager.canRequestPackageInstalls()) {
                "Cho phép VietAuto cài ứng dụng rồi nhấn Cài bản cập nhật"
            }
            verify(context, file, release)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) { _state.value = current.copy(error = e.message ?: "Không mở được trình cài đặt") }
    }
}
