package net.prototux.aare.adb

import android.content.Context
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.AdbStream
import net.prototux.aare.aap.cert.SelfSignedCertificate
import org.conscrypt.Conscrypt
import java.io.File
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.concurrent.TimeUnit

/** ADB identity is private to this installation and is never stored in settings backup. */
internal class AdbClient private constructor(context: Context) : AbsAdbConnectionManager() {
    private val key: PrivateKey
    private val cert: Certificate

    init {
        require(Build.VERSION.SDK_INT >= 30) { "Cần Android 11 trở lên" }
        setApi(Build.VERSION.SDK_INT)
        setTimeout(12, TimeUnit.SECONDS)
        val folder = File(context.noBackupFilesDir, "adb_identity").apply { mkdirs() }
        val keyFile = File(folder, "key.der")
        val certFile = File(folder, "cert.der")
        if (keyFile.isFile && certFile.isFile) {
            key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
            cert = certFile.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }
        } else {
            check(!keyFile.exists() && !certFile.exists()) { "Thông tin ghép đôi không đầy đủ" }
            val identity = SelfSignedCertificate.generate("VietAuto ADB")
            key = identity.keyPair.private
            cert = identity.certificate
            keyFile.writeBytes(key.encoded)
            certFile.writeBytes(cert.encoded)
        }
    }
    override fun getPrivateKey(): PrivateKey = key
    override fun getCertificate(): Certificate = cert
    override fun getDeviceName(): String = "VietAuto"

    companion object {
        @Volatile private var client: AdbClient? = null
        @Synchronized fun discard(expected: AdbClient? = client): Boolean {
            if (client !== expected) return false
            client = null
            runCatching { expected?.disconnect() }
            return true
        }
        fun connectedNow(): Boolean = client?.isConnected == true
        @Synchronized fun get(context: Context): AdbClient = client ?: run {
            if (Security.getProvider("Conscrypt") == null) Security.insertProviderAt(Conscrypt.newProvider(), 1)
            AdbClient(context.applicationContext).also { client = it }
        }
    }
}
