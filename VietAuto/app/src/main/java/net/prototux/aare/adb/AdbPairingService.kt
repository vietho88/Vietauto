package net.prototux.aare.adb

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.prototux.aare.R

/** User-started, bounded discovery session. Only the local phone's advertised ports are accepted
 * by AdbMdns; the ADB client itself always connects to loopback, never another LAN device. */
class AdbPairingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pairingDiscovery: AdbMdns? = null
    private var connectDiscovery: AdbMdns? = null
    private var pairingPort = -1
    private var connectPort = -1
    private var pairing = false
    private var wantConnect = false
    private var connection: Job? = null
    private var deadline: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            if (automaticDiscovery) AdbBridge.pause(this, true)
            stopSelf()
            return START_NOT_STICKY
        }
        if (AdbBridge.disabled || Build.VERSION.SDK_INT < 30) { stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Ghép đôi ADB VietAuto", NotificationManager.IMPORTANCE_HIGH))
        startForeground(ID, notification())
        val automatic = intent?.getBooleanExtra("automatic", false) == true
        if (automatic && running) return START_NOT_STICKY
        automaticDiscovery = automatic
        running = true
        if (intent?.action == REPLY) {
            if (deadline == null) {
                status("Phiên tìm đã kết thúc. Mở VietAuto và bấm Ghép đôi lại.")
                stopSelf(); return START_NOT_STICKY
            }
            val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(CODE)?.toString()?.trim().orEmpty()
            // Do not retain the reply in the start intent, notification or saved state.
            intent?.replaceExtras(android.os.Bundle())
            pair(code)
        } else {
            wantConnect = intent?.action == CONNECT
            deadline?.cancel()
            deadline = scope.launch {
                delay(if (automatic) 30_000L else 300_000L)
                status("Chưa tìm thấy ADB. Kiểm tra gỡ lỗi Wi-Fi rồi chọn Kết nối lại ADB.")
                stopSelf()
            }
            if (connectDiscovery == null) {
                startDiscovery()
            } else {
                status(if (wantConnect) "Đang tìm cổng kết nối ADB…" else if (pairingPort > 0) "Nhập mã 6 số trong thông báo VietAuto." else "Mở cửa sổ Ghép nối thiết bị bằng mã trong Cài đặt.")
                tryConnect()
            }
        }
        return START_NOT_STICKY
    }

    private fun startDiscovery() {
        status(if (wantConnect) "Đang tìm cổng kết nối ADB trên điện thoại…" else "Mở Gỡ lỗi không dây → Ghép nối thiết bị bằng mã.")
        try {
            pairingDiscovery = AdbMdns(this, AdbMdns.SERVICE_TYPE_TLS_PAIRING) { _, port ->
                scope.launch { pairingPort = port; if (!pairing && !wantConnect) status(if (port > 0) "Đã tìm thấy. Nhập mã 6 số trong thông báo VietAuto." else "Đang tìm dịch vụ ghép đôi…") }
            }.also { it.start() }
            connectDiscovery = AdbMdns(this, AdbMdns.SERVICE_TYPE_TLS_CONNECT) { _, port ->
                scope.launch { connectPort = port; tryConnect() }
            }.also { it.start() }
        } catch (_: Exception) {
            status("Không tìm được ADB. Kiểm tra quyền mạng cục bộ, Wi-Fi hoặc dùng nhập cổng thủ công.")
            stopSelf()
        }
    }

    private fun pair(code: String) {
        if (pairing || wantConnect) return
        if (!AdbPairingInput.validCode(code) || pairingPort !in 1..65535) {
            status("Mã cần đủ 6 số và cửa sổ ghép đôi phải còn mở. Hãy thử lại."); return
        }
        val port = pairingPort
        pairing = true
        status("Đang ghép đôi VietAuto với điện thoại…")
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { AdbBridge.pair(this@AdbPairingService, port.toString(), code) }.getOrDefault(false) }
            pairing = false
            wantConnect = ok
            status(if (ok) "Đã ghép đôi. Đang tìm cổng để tự kết nối…" else "Ghép đôi thất bại. Giữ cửa sổ ghép đôi mở và nhập lại mã mới.")
            if (ok) tryConnect()
        }
    }

    private fun tryConnect() {
        if (!wantConnect || connectPort !in 1..65535 || connection?.isActive == true) return
        connection = scope.launch {
            repeat(5) {
                val port = connectPort
                if (port !in 1..65535) return@launch
                status("Đang kết nối cầu nối ADB…")
                val automatic = automaticDiscovery
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        AdbBridge.connect(this@AdbPairingService, port.toString()) {
                            isActive && (!automatic || !AdbBridge.paused(this@AdbPairingService))
                        }
                    }.getOrDefault(false)
                }
                if (ok) {
                    net.prototux.aare.privileged.Privileged.refresh(this@AdbPairingService)
                    mutableMessage.value = ""
                    stopSelf(); return@launch
                }
                delay(2000)
            }
            status("Chưa kết nối được. Bấm Kết nối lại ADB, hoặc ghép đôi lại nếu điện thoại đã quên VietAuto.")
            stopSelf()
        }
    }

    private fun notification(): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("Cầu nối ADB VietAuto")
            .setContentText(message.value).setStyle(NotificationCompat.BigTextStyle().bigText(message.value))
            .setOngoing(true).setOnlyAlertOnce(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        val settings = PendingIntent.getActivity(this, 0, Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        builder.setContentIntent(settings)
        if (pairingPort in 1..65535 && !pairing && !wantConnect) {
            val reply = if (Build.VERSION.SDK_INT >= 26) PendingIntent.getForegroundService(this, 1, Intent(this, AdbPairingService::class.java).setAction(REPLY), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) else PendingIntent.getService(this, 1, Intent(this, AdbPairingService::class.java).setAction(REPLY), PendingIntent.FLAG_UPDATE_CURRENT)
            builder.addAction(NotificationCompat.Action.Builder(0, "Nhập mã ghép đôi", reply)
                .addRemoteInput(RemoteInput.Builder(CODE).setLabel("Mã ghép đôi 6 số").build()).build())
        }
        val stop = PendingIntent.getService(this, 2, Intent(this, AdbPairingService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        builder.addAction(0, "Dừng tìm", stop)
        return builder.build()
    }

    private fun status(text: String) {
        mutableMessage.value = text
        getSystemService(NotificationManager::class.java).notify(ID, notification())
    }

    override fun onDestroy() {
        runCatching { pairingDiscovery?.stop() }; runCatching { connectDiscovery?.stop() }
        running = false
        automaticDiscovery = false
        scope.cancel()
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "vietauto_adb_pairing"
        private const val ID = 7401
        private const val CODE = "adb_pair_code"
        private const val REPLY = "vietauto.adb.PAIR_REPLY"
        private const val STOP = "vietauto.adb.STOP_DISCOVERY"
        private const val CONNECT = "vietauto.adb.CONNECT_DISCOVERY"
        private val mutableMessage = MutableStateFlow("")
        val message = mutableMessage.asStateFlow()
        @Volatile var automaticDiscovery = false
            private set
        @Volatile var running = false
            private set
        fun begin(context: Context, connectOnly: Boolean = false, automatic: Boolean = false) {
            if (AdbBridge.disabled) return
            if (Build.VERSION.SDK_INT < 30) return
            context.startForegroundService(Intent(context, AdbPairingService::class.java).putExtra("automatic", automatic).setAction(if (connectOnly) CONNECT else "vietauto.adb.BEGIN"))
        }
    }
}
