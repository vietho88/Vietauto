package net.prototux.aare.updates

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

class GitHubReleaseTest {
    private fun release() = JSONObject().put("tag_name", "v0.3.0")
        .put("html_url", "${GitHubRelease.PAGE}/releases/tag/v0.3.0").put("body", "New features")
        .put("assets", JSONArray().put(JSONObject().put("name", "VietAuto-VF6-0.3.0.apk")
            .put("browser_download_url", "${GitHubRelease.PAGE}/releases/download/v0.3.0/VietAuto-VF6-0.3.0.apk")
            .put("size", 100).put("digest", "sha256:" + "a".repeat(64))))

    @Test fun parsesAnOwnersReleaseAndRestoresItFromCache() {
        val parsed = GitHubRelease.fromApi(release().toString())
        assertEquals("0.3.0", parsed.version)
        assertEquals(parsed, GitHubRelease.fromCache(parsed.toJson()))
    }

    @Test fun foreignRepositoriesAndDisguisedHostsAreRejected() {
        assertFalse(GitHubRelease.validAssetUrl("https://github.com/other/app/releases/download/v1/VietAuto.apk"))
        assertFalse(GitHubRelease.validAssetUrl("https://github.com.evil.test/vietho88/Vietauto/releases/download/v1/a.apk"))
        assertFalse(GitHubRelease.validAssetUrl("http://github.com/vietho88/Vietauto/releases/download/v1/a.apk"))
        assertFalse(GitHubRelease.validAssetUrl("https://github.com/vietho88/Vietauto/releases/download/../x.apk"))
        assertFalse(GitHubRelease.validAssetUrl("https://github.com/vietho88/Vietauto/releases/download/%2e%2e%2fx.apk"))
    }

    @Test fun draftAndAmbiguousApkAssetsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { GitHubRelease.fromApi(release().put("draft", true).toString()) }
        val duplicate = release()
        duplicate.getJSONArray("assets").put(duplicate.getJSONArray("assets").getJSONObject(0))
        assertThrows(IllegalArgumentException::class.java) { GitHubRelease.fromApi(duplicate.toString()) }
    }

    @Test fun installerRejectsWrongPackagesKeysAndDowngrades() {
        assertTrue(acceptsUpdateApk("app", 3, setOf("key"), "app", 2, setOf("key")))
        assertFalse(acceptsUpdateApk("other", 3, setOf("key"), "app", 2, setOf("key")))
        assertFalse(acceptsUpdateApk("app", 3, setOf("other"), "app", 2, setOf("key")))
        assertFalse(acceptsUpdateApk("app", 2, setOf("key"), "app", 2, setOf("key")))
        assertFalse(acceptsUpdateApk("app", 3, emptySet(), "app", 2, emptySet()))
    }

    @Test fun downloadChecksLengthHashAndProgress() {
        val bytes = "apk bytes".toByteArray()
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val output = ByteArrayOutputStream()
        var reported = 0L
        copyUpdateApk(ByteArrayInputStream(bytes), output, bytes.size.toLong(), hash) { reported = it }
        assertArrayEquals(bytes, output.toByteArray())
        assertEquals(bytes.size.toLong(), reported)
        assertThrows(IllegalArgumentException::class.java) { copyUpdateApk(ByteArrayInputStream(bytes), ByteArrayOutputStream(), bytes.size + 1L, hash) {} }
        assertThrows(IllegalArgumentException::class.java) { copyUpdateApk(ByteArrayInputStream(bytes), ByteArrayOutputStream(), bytes.size - 1L, hash) {} }
        assertThrows(IllegalArgumentException::class.java) { copyUpdateApk(ByteArrayInputStream(bytes), ByteArrayOutputStream(), bytes.size.toLong(), "0".repeat(64)) {} }
    }
}
