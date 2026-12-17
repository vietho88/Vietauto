package net.prototux.aare.adb

import android.content.Context
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** All operations block and must be called on a worker thread. */
internal object AdbBridge {
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private var checks: kotlinx.coroutines.Job? = null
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
            if (ok) {
                pause(context, false)
                verify(context.applicationContext)
            }
            ok
        } catch (error: Exception) {
            mutable.value = mutable.value.disconnected()
            throw error
        }
    }

    fun isConnected(context: Context): Boolean = mutable.value.phase == AdbPhase.CONNECTED
    // After a Wi-Fi change the library can report connected even though openStream fails.
    // Only invalidate the exact client that failed. A delayed failure cannot close its successor.
    @Synchronized fun transportLost(context: Context, client: AdbClient) {
        if (!isConnected(context) || !AdbClient.discard(client)) return
        checks?.cancel()
        mutable.value = mutable.value.disconnected()
        val app = context.applicationContext
        scope.launch { net.prototux.aare.privileged.Privileged.refresh(app) }
    }

    @Synchronized fun verify(context: Context) {
        if (!isConnected(context)) return
        checks?.cancel()
        mutable.value = AdbBridgeState(AdbPhase.CONNECTED)
        val app = context.applicationContext
        checks = scope.launch {
            for (helper in AdbHelper.entries) {
                if (!isActive) break
                val ok = runCatching { checkHelper(app, helper) }.getOrDefault(false)
                synchronized(AdbBridge) {
                    if (isActive && isConnected(app)) mutable.value = mutable.value.helperResult(helper, ok)
                }
            }
        }
    }
    private var monitoring = false
    @Synchronized fun start(context: Context) {
        if (monitoring) return
        monitoring = true
        val app = context.applicationContext
        scope.launch {
            var retry = CarReconnect()
            var wasConnected = false
            while (true) {
                kotlinx.coroutines.delay(2000)
                val car = net.prototux.aare.service.ProjectionService.state.value.connected
                if (car && !wasConnected && isConnected(app)) {
                    // Probe with a short-lived binding, without touching a pane or its launch state.
                    scope.launch { runCatching { checkHelper(app, AdbHelper.LAUNCHER) } }
                }
                wasConnected = car
                retry = retry.tick(car, isConnected(app) && AdbClient.connectedNow())
                if (retry.shouldTry) resume(app)
                if (isConnected(app) && !AdbClient.connectedNow()) synchronized(AdbBridge) {
                    if (isConnected(app) && !AdbClient.connectedNow()) {
                        checks?.cancel()
                        AdbClient.discard()
                        mutable.value = mutable.value.disconnected()
                        if (car) retry = CarReconnect()
                        net.prototux.aare.privileged.Privileged.refresh(app)
                    }
                }
            }
        }
    }

    private fun pause(context: Context, value: Boolean) {
        context.getSharedPreferences("adb_resume", Context.MODE_PRIVATE)
            .edit().putBoolean("paused", value).apply()
    }

    fun resume(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        val app = context.applicationContext
        val folder = java.io.File(app.noBackupFilesDir, "adb_identity")
        val saved = folder.resolve("key.der").isFile && folder.resolve("cert.der").isFile
        val paused = app.getSharedPreferences("adb_resume", Context.MODE_PRIVATE).getBoolean("paused", false)
        val wireless = runCatching {
            android.provider.Settings.Global.getInt(app.contentResolver, "adb_wifi_enabled", 0) == 1
        }.getOrDefault(false)
        if (saved) mutable.compareAndSet(AdbBridgeState(), AdbBridgeState(AdbPhase.PAIRED))
        if (mutable.value.canResume(saved, paused, wireless, AdbPairingService.running))
            runCatching { AdbPairingService.begin(app, connectOnly = true, automatic = true) }
    }

    @Synchronized fun prepareReconnect(context: Context) {
        checks?.cancel()
        AdbClient.discard()
        mutable.value = mutable.value.disconnected()
        pause(context, false)
        net.prototux.aare.privileged.Privileged.refresh(context.applicationContext)
    }

    @Synchronized fun disconnect(context: Context) {
        pause(context, true)
        context.stopService(android.content.Intent(context, AdbPairingService::class.java))
        checks?.cancel()
        AdbClient.discard()
        mutable.value = mutable.value.disconnected()
        net.prototux.aare.privileged.Privileged.refresh(context)
    }
}
