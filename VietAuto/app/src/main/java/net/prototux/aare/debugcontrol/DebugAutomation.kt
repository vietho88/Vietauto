package net.prototux.aare.debugcontrol

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.hardware.usb.UsbManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings as AndroidSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock
import net.prototux.aare.launch.AppLauncher
import net.prototux.aare.service.ProjectionService

object DebugAutomation {
    data class State(val permission: Boolean = false, val usbAdb: Boolean = false, val wifiAdb: Boolean = false,
        val developerOptions: Boolean = false, val deadline: Long = 0, val error: String? = null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private var started = false
    private var policy = DebugExitPolicy()
    private var countdown: Job? = null
    private val changes = kotlinx.coroutines.sync.Mutex()

    fun hasPermission(context: Context): Boolean = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun start(context: Context) {
        if (started || android.os.Process.myUid() != context.applicationInfo.uid) return
        started = true
        val app = context.applicationContext
        policy = DebugExitPolicy(deadline = DebugPreferences(app).deadlineElapsed)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { refresh(app) }
        }
        listOf(AndroidSettings.Global.ADB_ENABLED, "adb_wifi_enabled", AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED).forEach {
            app.contentResolver.registerContentObserver(AndroidSettings.Global.getUriFor(it), false, observer)
        }
        refresh(app)
        scope.launch {
            ProjectionService.state.map { it.connected }.distinctUntilChanged().collect { connected ->
                updateConnection(app, connected)
                if (connected && DebugPreferences(app).recoverWireless) {
                    withContext(Dispatchers.IO) { net.prototux.aare.adb.AdbBridge.onCarConnected(app) }
                }
            }
        }
    }

    fun refresh(context: Context) {
        val p = DebugPreferences(context)
        fun read(key: String) = runCatching { AndroidSettings.Global.getInt(context.contentResolver, key, 0) == 1 }.getOrDefault(false)
        _state.value = State(hasPermission(context), read(AndroidSettings.Global.ADB_ENABLED), read("adb_wifi_enabled"),
            read(AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED), p.deadlineElapsed, p.lastError)
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(context, 304,
        Intent(context, DebugExitReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private suspend fun updateConnection(context: Context, connected: Boolean) = changes.withLock {
        val prefs = DebugPreferences(context)
        val restore = policy.shouldRestore(connected, prefs.restoreOnCar && prefs.offAfterExit)
        updateConnectionLocked(context, connected)
        if (restore && ProjectionService.state.value.connected) {
            prefs.lastError = runCatching {
                write(context, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
                write(context, AndroidSettings.Global.ADB_ENABLED, 1)
                write(context, "adb_wifi_enabled", 1)
                if (!prefs.recoverWireless && !net.prototux.aare.adb.AdbBridge.isConnected(context))
                    net.prototux.aare.adb.AdbBridge.resume(context)
            }.exceptionOrNull()?.let { "Chưa khôi phục đủ. Kiểm tra Wi-Fi và kết nối lại ADB ở Trang chủ. ${it.message}" }
            refresh(context)
        }
    }

    private fun updateConnectionLocked(context: Context, connected: Boolean) {
        val p = DebugPreferences(context)
        val next = policy.update(connected, p.offAfterExit, SystemClock.elapsedRealtime(), p.delaySeconds * 1000L)
        policy = next
        p.deadlineElapsed = next.deadline
        countdown?.cancel()
        val alarms = context.getSystemService(AlarmManager::class.java)
        alarms.cancel(alarmIntent(context))
        if (next.deadline > 0) {
            // An in-process countdown is precise while the app is alive; an inexact idle alarm
            // backs it up if Android kills the process. No exact-alarm access is requested.
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, next.deadline, alarmIntent(context))
            countdown = scope.launch {
                delay((next.deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                turnOffIfDue(context)
            }
        }
        refresh(context)
    }

    fun preferencesChanged(context: Context) {
        val app = context.applicationContext
        scope.launch { changes.withLock {
            // Serialize cancellation/reconnection with an expiring timer's settings writes.
            val p = DebugPreferences(app)
            if (policy.deadline > 0 && p.offAfterExit) policy = DebugExitPolicy(true)
            updateConnectionLocked(app, ProjectionService.state.value.connected)
        } }
    }

    suspend fun grant(context: Context): Boolean = withContext(Dispatchers.IO) {
        val ok = AppLauncher.command(context.applicationContext) { it.grantDebugAutomationPermission() }
        if (!ok || !hasPermission(context)) DebugPreferences(context).lastError = "Chưa cấp được quyền. Kết nối ADB ở Trang chủ rồi thử lại."
        else DebugPreferences(context).lastError = null
        refresh(context)
        ok && hasPermission(context)
    }

    private fun write(context: Context, key: String, value: Int) {
        check(hasPermission(context)) { "Chưa có quyền WRITE_SECURE_SETTINGS" }
        check(AndroidSettings.Global.putInt(context.contentResolver, key, value)) { "Hệ thống từ chối thay đổi $key" }
    }

    // The optional guard runs under the same lock as disconnect and manual changes.
    suspend fun restartWireless(context: Context, guard: () -> Boolean = { true }) = changes.withLock {
        check(guard())
        val app = context.applicationContext
        val key = "adb_wifi_enabled"
        check(hasPermission(app))
        check(AndroidSettings.Global.getInt(app.contentResolver, key, 0) == 1)
        app.stopService(Intent(app, net.prototux.aare.adb.AdbPairingService::class.java))
        try {
            write(app, key, 0)
            delay(1200)
        } finally {
            // Leaving the settings screen during the delay must not leave debugging off.
            write(app, key, 1)
            refresh(app)
        }
        delay(900)
    }

    suspend fun setHidden(context: Context, hidden: Boolean) {
        changes.lock()
        val p = DebugPreferences(context)
        try {
            val beforeDev = AndroidSettings.Global.getInt(context.contentResolver, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0)
            val beforeUsb = AndroidSettings.Global.getInt(context.contentResolver, AndroidSettings.Global.ADB_ENABLED, 0)
            val beforeWifi = AndroidSettings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0)
            if (hidden && !p.hideDeveloperOptions) p.developerBeforeHide = beforeDev
            write(context, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, if (hidden) 0 else p.developerBeforeHide)
            if (hidden) {
                delay(500)
                val usb = AndroidSettings.Global.getInt(context.contentResolver, AndroidSettings.Global.ADB_ENABLED, 0)
                val wifi = AndroidSettings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0)
                if (usb != beforeUsb || wifi != beforeWifi) {
                    write(context, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, beforeDev)
                    write(context, AndroidSettings.Global.ADB_ENABLED, beforeUsb)
                    write(context, "adb_wifi_enabled", beforeWifi)
                    error("One UI đã thay đổi ADB khi ẩn mục nhà phát triển. Đã khôi phục trạng thái trước đó; tính năng ẩn không được bật.")
                }
            }
            p.hideDeveloperOptions = hidden
            p.lastError = null
        } catch (e: Exception) { p.lastError = e.message }
        finally { changes.unlock(); refresh(context) }
    }

    suspend fun turnOffNow(context: Context, expectedDeadline: Long? = null) {
        if (ProjectionService.state.value.connected) {
            if (expectedDeadline == null) { DebugPreferences(context).lastError = "Đang kết nối xe; chưa tắt gỡ lỗi"; refresh(context) }
            return
        }
        changes.lock()
        val p = DebugPreferences(context)
        // An alarm may already be queued when the user cancels or changes its delay. It must
        // not disable ADB, or clear a newer countdown, after waiting for another operation.
        if (expectedDeadline != null && (p.deadlineElapsed != expectedDeadline ||
                !DebugExitPolicy(deadline = p.deadlineElapsed).due(SystemClock.elapsedRealtime(), ProjectionService.state.value.connected, p.offAfterExit))) {
            changes.unlock()
            return
        }
        try {
            check(!ProjectionService.state.value.connected) { "Đang kết nối xe; chưa tắt gỡ lỗi" }
            val accessoryAttached = runCatching {
                context.getSystemService(UsbManager::class.java).accessoryList?.any {
                    net.prototux.aare.transport.UsbAccessoryTransport.isAndroidAuto(it)
                } == true
            }.getOrDefault(false)
            check(!accessoryAttached) { "Cổng Android Auto vẫn đang kết nối; hãy rút cáp trước khi tắt gỡ lỗi" }
            // WRITE_SECURE_SETTINGS remains available even if disabling ADB stops Shizuku.
            write(context, "adb_wifi_enabled", 0)
            write(context, AndroidSettings.Global.ADB_ENABLED, 0)
            write(context, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0)
            p.lastError = null
        } catch (e: Exception) { p.lastError = e.message }
        finally {
            p.deadlineElapsed = 0
            policy = DebugExitPolicy(false)
            context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
            changes.unlock()
            refresh(context)
        }
    }

    suspend fun turnOffIfDue(context: Context) {
        val p = DebugPreferences(context)
        val deadline = p.deadlineElapsed
        if (DebugExitPolicy(deadline = deadline).due(SystemClock.elapsedRealtime(), ProjectionService.state.value.connected, p.offAfterExit)) {
            turnOffNow(context, expectedDeadline = deadline)
        }
    }

    suspend fun enableUsbAdb(context: Context) {
        changes.lock()
        val p = DebugPreferences(context)
        try {
            write(context, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
            write(context, AndroidSettings.Global.ADB_ENABLED, 1)
            p.lastError = null
            p.deadlineElapsed = 0
            policy = DebugExitPolicy()
            countdown?.cancel()
            context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
        } catch (e: Exception) { p.lastError = "Không bật lại được ADB: ${e.message}" }
        finally { changes.unlock(); refresh(context) }
    }

    suspend fun afterBoot(context: Context) {
        val p = DebugPreferences(context)
        changes.withLock {
            p.deadlineElapsed = 0
            policy = DebugExitPolicy()
            countdown?.cancel()
            context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
        }
        if (p.enableAfterBoot && !p.restoreOnCar) {
            enableUsbAdb(context)
        }
        if (p.hideDeveloperOptions && hasPermission(context)) setHidden(context, true)
        refresh(context)
    }
}

class DebugExitReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { DebugAutomation.turnOffIfDue(context.applicationContext) } finally { pending.finish() }
        }
    }
}
