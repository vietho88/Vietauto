package net.prototux.aare.adb

import android.content.Context
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** All operations block and must be called on a worker thread. */
internal object AdbBridge {
    private val mutable = MutableStateFlow(AdbBridgeState())
    val state = mutable.asStateFlow()

    @Synchronized fun pair(context: Context, port: String, code: String): Boolean {
        require(AdbPairingInput.validPort(port) && AdbPairingInput.validCode(code)) { "Cổng hoặc mã ghép đôi không hợp lệ" }
        mutable.value = mutable.value.pairingStarted()
        return try {
            val ok = AdbClient.get(context).pair("127.0.0.1", port.toInt(), code)
            mutable.value = mutable.value.pairingFinished(ok)
            ok
        } catch (error: Exception) {
            mutable.value = mutable.value.pairingFinished(false)
            throw error
        }
    }

    @Synchronized fun connect(context: Context, port: String): Boolean {
        require(AdbPairingInput.validPort(port)) { "Cổng kết nối không hợp lệ" }
        val client = AdbClient.get(context)
        // Previous pairing is stored by adbd and the client identity; app process may have restarted.
        mutable.value = AdbBridgeState(AdbPhase.PAIRED).connecting()
        return try {
            val ok = client.isConnected || client.connect("127.0.0.1", port.toInt())
            mutable.value = if (ok) mutable.value.connected() else mutable.value.disconnected()
            ok
        } catch (error: Exception) {
            mutable.value = mutable.value.disconnected()
            throw error
        }
    }

    fun isConnected(context: Context): Boolean = mutable.value.phase == AdbPhase.CONNECTED
    private var monitoring = false
    @Synchronized fun start(context: Context) {
        if (monitoring) return
        monitoring = true
        val app = context.applicationContext
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO).launch {
            while (true) {
                kotlinx.coroutines.delay(2000)
                if (mutable.value.phase == AdbPhase.CONNECTED && !AdbClient.connectedNow()) mutable.value = mutable.value.disconnected()
                net.prototux.aare.privileged.Privileged.refresh(app)
            }
        }
    }

    @Synchronized fun disconnect(context: Context) {
        runCatching { AdbClient.get(context).disconnect() }
        mutable.value = mutable.value.disconnected()
    }
}
