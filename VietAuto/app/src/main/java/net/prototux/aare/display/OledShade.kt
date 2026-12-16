package net.prototux.aare.display

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.PowerManager
import android.app.KeyguardManager
import android.provider.Settings
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.graphics.PixelFormat
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import net.prototux.aare.service.ProjectionService

/** A black overlay, not device sleep: the projected virtual displays can continue rendering. */
object OledShade {
    private const val PREF = "oled_shade"
    private var application: Context? = null
    private var recovery: Job? = null
    fun mirroringStarted() {
        session?.cancel()
        application?.let { hide(it) }
    }
    private var view: View? = null
    private var started = false
    private var session: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var connected = false
    fun enabled(context: Context) = context.getSharedPreferences(PREF, 0).getBoolean("enabled", false)
    fun enable(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF, 0).edit().putBoolean("enabled", enabled).apply()
        session?.cancel(); hide(context)
        if (enabled && connected) schedule(context.applicationContext)
    }
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        application = app
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                recovery?.cancel()
                net.prototux.aare.launch.LaunchSession.cancelSleepCheck()
                if (intent.action == Intent.ACTION_SCREEN_OFF) {
                    session?.cancel()
                    hide(app)
                    if (connected) recovery = scope.launch { net.prototux.aare.launch.LaunchSession.checkSleep() }
                    return
                }
                if (!connected) return
                recovery = scope.launch {
                    delay(450)
                    if (!connected || app.getSystemService(KeyguardManager::class.java).isKeyguardLocked ||
                        !app.getSystemService(PowerManager::class.java).isInteractive) return@launch
                    net.prototux.aare.launch.LaunchSession.refreshAfterUnlock()
                    if (enabled(app) && view == null) {
                        session?.cancel()
                        schedule(app)
                    }
                }
            }
        }
        val filter = android.content.IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        androidx.core.content.ContextCompat.registerReceiver(app, receiver, filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch {
            ProjectionService.state.map { it.connected }.distinctUntilChanged().collect {
                recovery?.cancel()
                net.prototux.aare.launch.LaunchSession.cancelSleepCheck()
                connected = it
                session?.cancel(); hide(app)
                if (it && enabled(app)) schedule(app)
            }
        }
    }
    private fun schedule(context: Context) {
        session = scope.launch {
            delay(5000)
            if (allowShade(connected, enabled(context), net.prototux.aare.mirror.PhoneMirror.attached,
                    Settings.canDrawOverlays(context), context.getSystemService(PowerManager::class.java).isInteractive,
                    context.getSystemService(KeyguardManager::class.java).isKeyguardLocked)) show(context)
        }
    }
    private fun show(context: Context) {
        if (view != null) return
        val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onDoubleTap(e: MotionEvent): Boolean { hide(context); return true }
        })
        val shade = View(context).apply {
            setBackgroundColor(Color.BLACK)
            contentDescription = "Màn hình đen tiết kiệm pin; chạm đúp để mở lại"
            setOnTouchListener { _, event -> detector.onTouchEvent(event); true }
            setOnClickListener { hide(context) } // accessibility click is an escape path
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            if (android.os.Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE).apply { screenBrightness = 0f }
        runCatching { context.getSystemService(WindowManager::class.java).addView(shade, params); view = shade }
    }
    private fun hide(context: Context) {
        val old = view ?: return
        view = null
        runCatching { context.getSystemService(WindowManager::class.java).removeView(old) }
    }
}

@Composable
fun OledShadeSettings() {
    val context = LocalContext.current
    val settings = remember { net.prototux.aare.Settings(context) }
    var independent by remember { mutableStateOf(settings.standaloneKeepScreenAwake) }
    val reports by net.prototux.aare.launch.LaunchSession.lastSleep.collectAsState()
    var enabled by remember { mutableStateOf(OledShade.enabled(context)) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            Text("Giữ từng màn hình ảo hoạt động", Modifier.weight(1f))
            Switch(independent, onCheckedChange = {
                independent = it
                settings.standaloneKeepScreenAwake = it
            })
        }
        Text("Thử nghiệm · Mở lại các ô sau khi đổi. Có thể tăng hao pin và để nội dung ứng dụng hiện trên xe khi điện thoại khóa. Android có thể tạm dừng hình.")
        if (reports.isNotEmpty()) {
            Text("Lần tắt màn hình gần nhất", style = MaterialTheme.typography.titleMedium)
            reports.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text("Đo trong khoảng 5 giây đầu. Hình tĩnh có thể không tạo khung mới. Số khung không xác nhận nội dung hình.", style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        Row { Text("AMOLED · Giữ hình trên xe", Modifier.weight(1f)); Switch(enabled, onCheckedChange = {
            enabled = it; OledShade.enable(context, it)
            if (it && !Settings.canDrawOverlays(context)) context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
        }) }
        Text("Sau 5 giây, màn hình phủ đen và giữ điện thoại thức ở độ sáng thấp nhất. Điện thoại vẫn mở khóa. Chỉ dùng khi bạn giữ máy bên mình. Chạm đúp để mở lại; tự gỡ lớp phủ khi ngắt xe. Khóa bằng nút nguồn có thể làm ô tối. Sau khi mở khóa, VietAuto thử nối lại hình từng ô. Tạm ngừng lớp phủ khi phản chiếu toàn màn hình.")
        Text("Cần cho phép Hiện trên ứng dụng khác. Nếu vừa cấp quyền, hãy tắt/bật công tắc hoặc kết nối lại xe.")
    }
}
