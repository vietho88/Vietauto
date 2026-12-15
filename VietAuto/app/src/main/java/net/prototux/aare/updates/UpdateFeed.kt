package net.prototux.aare.updates

/** Static public feeds avoid GitHub REST's shared anonymous IP quota. */
internal fun readUpdateFeed(fetch: (String) -> String): GitHubRelease {
    for (address in listOf(GitHubRelease.MANIFEST, GitHubRelease.RELEASE_MANIFEST)) {
        val release = runCatching {
            GitHubRelease.fromCache(fetch(address)).also {
                require(it.sha256 != null) { "Thiếu mã kiểm tra tệp cập nhật" }
            }
        }.getOrNull()
        if (release != null) return release
    }
    error("Chưa đọc được thông tin cập nhật. Kiểm tra kết nối mạng hoặc mở trang tải VietAuto rồi thử lại.")
}
