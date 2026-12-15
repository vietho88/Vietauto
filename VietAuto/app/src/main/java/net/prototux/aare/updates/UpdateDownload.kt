package net.prototux.aare.updates

import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/** A bounded download. Partial, oversized or mismatched APKs never become installable files. */
fun copyUpdateApk(input: InputStream, output: OutputStream, expectedSize: Long, expectedHash: String?, progress: (Long) -> Unit) {
    require(expectedSize in 1..GitHubRelease.MAX_APK_BYTES)
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        require(total <= expectedSize && total <= GitHubRelease.MAX_APK_BYTES) { "APK lớn hơn kích thước công bố" }
        output.write(buffer, 0, count)
        digest.update(buffer, 0, count)
        progress(total)
    }
    require(total == expectedSize) { "Tải APK chưa đầy đủ. Hãy thử lại" }
    val actual = digest.digest().joinToString("") { "%02x".format(it) }
    require(expectedHash == null || actual.equals(expectedHash, true)) { "Mã SHA-256 của APK không khớp" }
}
