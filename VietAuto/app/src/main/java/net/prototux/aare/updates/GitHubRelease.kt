package net.prototux.aare.updates

import java.net.URI
import org.json.JSONObject

data class GitHubRelease(
    val version: String,
    val pageUrl: String,
    val notes: String,
    val apkUrl: String,
    val assetName: String,
    val size: Long,
    val sha256: String?,
) {
    fun toJson(): String = JSONObject().put("version", version).put("page", pageUrl).put("notes", notes)
        .put("apk", apkUrl).put("name", assetName).put("size", size).put("sha256", sha256 ?: "").toString()

    companion object {
        const val REPOSITORY = "vietho88/Vietauto"
        const val PAGE = "https://github.com/$REPOSITORY"
        const val API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
        const val MANIFEST = "https://raw.githubusercontent.com/$REPOSITORY/main/update.json"
        const val RELEASE_MANIFEST = "$PAGE/releases/latest/download/update.json"
        const val MAX_APK_BYTES = 250L * 1024 * 1024

        fun validAssetUrl(url: String): Boolean = runCatching {
            val uri = URI(url)
            uri.scheme == "https" && uri.host.equals("github.com", true) && uri.userInfo == null && uri.port == -1 &&
                uri.path.startsWith("/$REPOSITORY/releases/download/", true) &&
                uri.path.split('/').none { it == ".." || it == "." }
        }.getOrDefault(false)

        private fun validated(release: GitHubRelease): GitHubRelease {
            require(release.version.matches(Regex("[0-9]+\\.[0-9]+(?:\\.[0-9]+)?(?:-[A-Za-z0-9.-]+)?"))) { "Mã phiên bản không hợp lệ" }
            require(release.pageUrl.startsWith("$PAGE/releases/tag/", true)) { "Bản phát hành không thuộc kho VietAuto" }
            require(validAssetUrl(release.apkUrl)) { "APK không thuộc trang phát hành VietAuto" }
            require(release.assetName.endsWith(".apk", true) && release.assetName.contains("VietAuto", true)) { "Chưa có APK VietAuto" }
            require(release.size in 1..MAX_APK_BYTES) { "Kích thước APK không hợp lệ" }
            require(release.sha256 == null || release.sha256.matches(Regex("[a-fA-F0-9]{64}"))) { "Mã SHA-256 không hợp lệ" }
            return release
        }

        fun fromApi(json: String): GitHubRelease {
            val obj = JSONObject(json)
            require(!obj.optBoolean("draft") && !obj.optBoolean("prerelease")) { "Chưa có bản phát hành chính thức" }
            val assets = obj.optJSONArray("assets") ?: error("Bản phát hành chưa có APK")
            val matching = (0 until assets.length()).map { assets.getJSONObject(it) }.filter {
                it.optString("name").contains("VietAuto", true) && it.optString("name").endsWith(".apk", true)
            }
            require(matching.size == 1) { "Bản phát hành cần có đúng một APK VietAuto dùng chung" }
            val asset = matching.single()
            val digest = asset.optString("digest").takeIf { it.isNotBlank() }
            require(digest == null || digest.startsWith("sha256:")) { "Loại mã kiểm tra APK không được hỗ trợ" }
            return validated(GitHubRelease(obj.getString("tag_name").removePrefix("v"), obj.getString("html_url"),
                obj.optString("body").take(20_000), asset.getString("browser_download_url"), asset.getString("name"),
                asset.getLong("size"), digest?.removePrefix("sha256:")))
        }

        fun fromCache(json: String): GitHubRelease = JSONObject(json).let { obj -> validated(GitHubRelease(
            obj.getString("version"), obj.getString("page"), obj.optString("notes").take(20_000), obj.getString("apk"),
            obj.getString("name"), obj.getLong("size"), obj.optString("sha256").takeIf { it.isNotBlank() },
        )) }
    }
}

/** Separate from Android's archive parser so the upgrade policy is unit-testable. */
fun acceptsUpdateApk(
    packageName: String, versionCode: Long, signerHashes: Set<String>,
    installedPackage: String, installedVersionCode: Long, installedSigners: Set<String>,
): Boolean = packageName == installedPackage && versionCode > installedVersionCode &&
    signerHashes.isNotEmpty() && signerHashes == installedSigners
