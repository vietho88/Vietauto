package net.prototux.aare.adb

import android.content.Context
import net.prototux.aare.DriveMode
import kotlinx.coroutines.flow.combine
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import net.prototux.aare.debugcontrol.DebugAutomation
import net.prototux.aare.debugcontrol.DebugPreferences
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.service.ProjectionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** All operations block and must be called on a worker thread. */
internal object AdbBridge {
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private var checks: kotlinx.coroutines.Job? = null
    private val mutable = MutableStateFlow(AdbBridgeState())
    val state = mutable.asStateFlow()
    private val selected = MutableStateFlow(DriveMode.FULL)
    val mode = selected.asStateFlow()
    val disabled get() = selected.value == DriveMode.LITE

    fun select(context: Context, next: DriveMode) {
        val app = context.applicationContext
        app.getSharedPreferences("adb_resume", 0).edit().putString("mode", next.name).apply()
        selected.value = next
        if (disabled) DebugAutomation.preferencesChanged(app)
        if (disabled) app.stopService(android.content.Intent(app, AdbPairingService::class.java))
        scope.launch {
            synchronized(AdbBridge) {
                if (disabled) {
                    checks?.cancel()
                    AdbClient.discard()
                    mutable.value = mutable.value.disconnected()
                    Privileged.refresh(app)
                } else resume(app)
            }
        }
    }

    @Synchronized fun pair(context: Context, port: String, code: String): Boolean {
        if (disabled) return false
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

    @Synchronized fun connect(context: Context, port: String, allowed: () -> Boolean = { true }): Boolean {
        if (disabled || !allowed()) return false
        require(AdbPairingInput.validPort(port)) { "Cổng kết nối không hợp lệ" }
        val client = AdbClient.get(context)
        // Previous pairing is stored by adbd and the client identity; app process may have restarted.
        mutable.value = AdbBridgeState(AdbPhase.PAIRED).connecting()
        return try {
            val ok = (client.isConnected || client.connect("127.0.0.1", port.toInt())) && !disabled && allowed()
            if (!ok) AdbClient.discard(client)
            mutable.value = if (ok) mutable.value.connected() else mutable.value.disconnected()
            if (ok) {
                pause(context, false)
                verify(context.applicationContext)
            }
            ok
        } catch (error: Exception) {
            AdbClient.discard(client)
            mutable.value = mutable.value.disconnected()
            throw error
        }
    }

    fun isConnected(context: Context): Boolean = !disabled && mutable.value.phase == AdbPhase.CONNECTED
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
    private val smartMessage = MutableStateFlow("")
    val smartStatus = smartMessage.asStateFlow()
    private var monitoring = false
    private var lastRestartAt: Long? = null

    @Synchronized fun start(context: Context) {
        if (monitoring) return
        monitoring = true
        selected.value = DriveMode.restore(context.getSharedPreferences("adb_resume", 0).getString("mode", null))
        val app = context.applicationContext
        scope.launch {
            while (isActive) {
                delay(2000)
                if (isConnected(app) && !AdbClient.connectedNow()) synchronized(AdbBridge) {
                    if (isConnected(app) && !AdbClient.connectedNow()) {
                        checks?.cancel()
                        AdbClient.discard()
                        mutable.value = mutable.value.disconnected()
                        Privileged.refresh(app)
                    }
                }
            }
        }
        scope.launch {
            combine(ProjectionService.state, mode) { session, m ->
                session.connected && m != DriveMode.LITE
            }.distinctUntilChanged().collectLatest { car ->
                if (!car || android.os.Build.VERSION.SDK_INT < 30) return@collectLatest
                try {
                    maintainSession(app)
                } finally {
                    smartMessage.value = ""
                }
            }
        }
    }

    internal fun paused(app: Context) =
        disabled || app.getSharedPreferences("adb_resume", Context.MODE_PRIVATE).getBoolean("paused", false)

    internal fun pause(context: Context, value: Boolean) {
        context.getSharedPreferences("adb_resume", Context.MODE_PRIVATE)
            .edit().putBoolean("paused", value).apply()
    }

    // The projection service already runs in the foreground. Avoid asking Android to start
    // another service in the background. collectLatest cancels discovery when the car leaves.
    private suspend fun maintainSession(app: Context) {
        var retry = CarReconnect()
        val prefs = DebugPreferences(app)
        val job = currentCoroutineContext().job
        fun active() = job.isActive && ProjectionService.state.value.connected &&
            !AdbPairingService.running && !paused(app)
        // Transfer pre-car discovery to this session. Leave user-started pairing alone.
        withContext(Dispatchers.Main.immediate) {
            if (AdbPairingService.automaticDiscovery && mutable.value.phase != AdbPhase.CONNECTING)
                app.stopService(android.content.Intent(app, AdbPairingService::class.java))
        }
        if (isConnected(app)) {
            smartMessage.value = "Đang kiểm tra cầu nối ADB…"
            // A transport left over from the home Wi-Fi can still appear to be connected.
            // The short-lived helper calls transportLost only on a genuine stream failure.
            runCatching { checkHelper(app, AdbHelper.LAUNCHER) }
        }
        while (job.isActive && ProjectionService.state.value.connected) {
            val phase = mutable.value.phase
            smartMessage.value = when {
                paused(app) -> "Đã tạm dừng tự kết nối ADB."
                phase == AdbPhase.CONNECTED -> {
                    retry = retry.online()
                    "Đã kết nối cầu nối ADB."
                }
                phase == AdbPhase.PAIRING || phase == AdbPhase.CONNECTING || AdbPairingService.running ->
                    "Đang chờ kết nối ADB…"
                !canDiscover(app, false) -> if (mutable.value.phase == AdbPhase.UNPAIRED)
                    "Cần ghép đôi ADB lần đầu." else "Đang chờ bật gỡ lỗi Wi-Fi."
                android.os.Build.VERSION.SDK_INT >= 37 && app.checkSelfPermission(android.Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED -> "Cần cấp quyền mạng cục bộ để tìm cổng ADB."
                retry.exhausted -> "Chưa nối được ADB. Kiểm tra Wi-Fi và chọn Kết nối lại ADB."
                else -> {
                    smartMessage.value = "Đang tìm cổng ADB bằng khóa đã lưu (${retry.failures + 1}/${CarReconnect.MAX_ATTEMPTS})…"
                    val connected = try {
                        discover(app, ::active)
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        // Discovery itself failed, e.g. local network permission, not an adbd failure.
                        retry = retry.failed()
                        smartMessage.value = "Không tìm được dịch vụ ADB. Kiểm tra quyền mạng cục bộ."
                        delay(retry.retryDelayMs)
                        continue
                    }
                    if (connected) {
                        Privileged.refresh(app)
                        continue
                    }
                    if (!active() || !canDiscover(app, false)) continue
                    retry = retry.failed()
                    fun permitted() = active() && retry.mayRestart(prefs.recoverWireless, mutable.value.phase,
                        AdbPairingService.running) && DebugAutomation.hasPermission(app) && canDiscover(app, false) &&
                        lastRestartAt?.let { android.os.SystemClock.elapsedRealtime() - it >= 90_000L } != false
                    if (permitted()) {
                        smartMessage.value = "Đang khởi động lại gỡ lỗi Wi-Fi…"
                        try {
                            DebugAutomation.restartWireless(app) { permitted() }
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            prefs.lastError = "Không thể khởi động lại gỡ lỗi Wi-Fi. Kiểm tra quyền và mạng trên điện thoại."
                            DebugAutomation.refresh(app)
                        } finally {
                            retry = retry.copy(restarted = true)
                            lastRestartAt = android.os.SystemClock.elapsedRealtime()
                        }
                    }
                    smartMessage.value = "Đang chờ thử lại kết nối ADB…"
                    delay(retry.retryDelayMs)
                    continue
                }
            }
            delay(2000)
        }
    }

    private suspend fun discover(app: Context, active: () -> Boolean): Boolean {
        val port = MutableStateFlow(-1)
        val mdns = withContext(Dispatchers.Main.immediate) {
            AdbMdns(app, AdbMdns.SERVICE_TYPE_TLS_CONNECT) { _, value -> port.value = value }
        }
        return try {
            withContext(Dispatchers.Main.immediate) { mdns.start() }
            val advertised = withTimeoutOrNull(10_000L) { port.first { it in 1..65535 } } ?: return false
            runCatching {
                connect(app, advertised.toString()) {
                    active() && port.value == advertised &&
                        (mutable.value.phase == AdbPhase.PAIRED || mutable.value.phase == AdbPhase.CONNECTING)
                }
            }.getOrDefault(false)
        } finally {
            withContext(NonCancellable + Dispatchers.Main.immediate) { runCatching { mdns.stop() } }
        }
    }

    private fun canDiscover(app: Context, busy: Boolean): Boolean {
        if (disabled) return false
        if (android.os.Build.VERSION.SDK_INT < 30) return false
        val folder = java.io.File(app.noBackupFilesDir, "adb_identity")
        val saved = folder.resolve("key.der").isFile && folder.resolve("cert.der").isFile
        val wireless = runCatching {
            android.provider.Settings.Global.getInt(app.contentResolver, "adb_wifi_enabled", 0) == 1
        }.getOrDefault(false)
        if (saved) mutable.compareAndSet(AdbBridgeState(), AdbBridgeState(AdbPhase.PAIRED))
        return mutable.value.canResume(saved, paused(app), wireless, busy)
    }

    fun resume(context: Context) {
        val app = context.applicationContext
        if (!ProjectionService.state.value.connected && canDiscover(app, AdbPairingService.running))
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
