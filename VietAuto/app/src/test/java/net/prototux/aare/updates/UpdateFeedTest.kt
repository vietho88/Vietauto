package net.prototux.aare.updates

import org.junit.Assert.*
import org.junit.Test

class UpdateFeedTest {
    private val release = GitHubRelease("0.3.0", "${GitHubRelease.PAGE}/releases/tag/v0.3.0",
        "Sửa cập nhật và Việt hóa", "${GitHubRelease.PAGE}/releases/download/v0.3.0/VietAuto-VF6-0.3.0.apk",
        "VietAuto-VF6-0.3.0.apk", 100, "a".repeat(64))

    @Test fun staticFeedSucceedsWithoutCallingRestOrBackup() {
        val visited = mutableListOf<String>()
        assertEquals(release, readUpdateFeed { visited += it; release.toJson() })
        assertEquals(listOf(GitHubRelease.MANIFEST), visited)
        assertFalse(visited.any { it.contains("api.github.com") })
    }

    @Test fun networkFailureFallsBackToReleaseAttachment() {
        val visited = mutableListOf<String>()
        assertEquals(release, readUpdateFeed {
            visited += it
            if (it == GitHubRelease.MANIFEST) throw java.io.IOException("offline")
            release.toJson()
        })
        assertEquals(listOf(GitHubRelease.MANIFEST, GitHubRelease.RELEASE_MANIFEST), visited)
    }

    @Test fun malformedOrUnverifiedPrimaryFallsBack() {
        for (bad in listOf("<html>not json</html>", release.copy(sha256 = null).toJson(),
            release.copy(apkUrl = "https://evil.example/update.apk").toJson(), release.copy(size = 0).toJson())) {
            assertEquals(release, readUpdateFeed { if (it == GitHubRelease.MANIFEST) bad else release.toJson() })
        }
    }

    @Test fun twoFailuresGiveVietnameseActionableError() {
        val error = assertThrows(IllegalStateException::class.java) { readUpdateFeed { throw java.io.IOException("HTTP 403") } }
        assertTrue(error.message!!.contains("Kiểm tra kết nối mạng"))
        assertFalse(error.message!!.contains("HTTP 403"))
    }
}
