package net.prototux.aare.debugcontrol

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.prototux.aare.R
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.service.ProjectionService

@Composable
fun DebugAutomationScreen() {
    val context = LocalContext.current
    val prefs = remember { DebugPreferences(context) }
    val state by DebugAutomation.state.collectAsState()
    val car by ProjectionService.state.collectAsState()
    var offAfterExit by remember { mutableStateOf(prefs.offAfterExit) }
    var boot by remember { mutableStateOf(prefs.enableAfterBoot) }
    var seconds by remember { mutableIntStateOf(prefs.delaySeconds) }
    var busy by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { while (true) { now = SystemClock.elapsedRealtime(); delay(1000) } }
    val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) DebugAutomation.refresh(context) }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val remaining = ((state.deadline - now + 999) / 1000).coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.debug_automation_title), style = MaterialTheme.typography.titleLarge)
        Text(if (state.permission) "Quyền quản lý gỡ lỗi: đã cấp" else "Cần cấp quyền quản lý cài đặt gỡ lỗi một lần qua Shizuku.",
            style = MaterialTheme.typography.bodyMedium)
        if (!state.permission) {
            Text("Quyền này cho VietAuto bật/tắt ADB và thay đổi mục Tùy chọn nhà phát triển, kể cả khi Shizuku đã dừng.",
                style = MaterialTheme.typography.bodySmall)
            Button(enabled = !busy, onClick = {
                busy = true
                scope.launch { try { DebugAutomation.grant(context) } finally { busy = false } }
            }) { Text(if (busy) "Đang cấp quyền…" else "Cấp quyền qua Shizuku") }
        }
        Text("USB debugging: ${if (state.usbAdb) "bật" else "tắt"} · Gỡ lỗi Wi-Fi: ${if (state.wifiAdb) "bật" else "tắt"}",
            style = MaterialTheme.typography.bodySmall)
        Text("Shizuku: ${if (Privileged.now(context).launcherShizuku) "sẵn sàng" else "chưa chạy hoặc chưa cấp quyền"}",
            style = MaterialTheme.typography.bodySmall)
        Row {
            if (!state.usbAdb && state.permission) TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        DebugAutomation.enableUsbAdb(context)
                        if (prefs.hideDeveloperOptions) DebugAutomation.setHidden(context, true)
                    } finally { busy = false }
                }
            }) { Text("Bật USB debugging") }
            val shizukuIntent = remember { context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api") }
            if (shizukuIntent != null) TextButton(onClick = { context.startActivity(shizukuIntent) }) { Text("Mở Shizuku") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tắt gỡ lỗi khi rời xe", style = MaterialTheme.typography.titleMedium)
                Text("Hẹn tắt USB và gỡ lỗi Wi-Fi sau khi ngắt phiên kết nối xe. Kết nối lại sẽ hủy lịch.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(offAfterExit, enabled = state.permission && !busy, onCheckedChange = {
                offAfterExit = it; prefs.offAfterExit = it; DebugAutomation.preferencesChanged(context)
            })
        }
        if (offAfterExit) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 120, 300).forEach { delay ->
                    FilterChip(seconds == delay, onClick = {
                        seconds = delay; prefs.delaySeconds = delay; DebugAutomation.preferencesChanged(context)
                    }, label = { Text("${delay}s") })
                }
            }
            if (state.deadline > 0) {
                Text("Đã rời xe: tắt gỡ lỗi sau ${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}.")
                LinearProgressIndicator(progress = { (remaining.toFloat() / seconds).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                TextButton(enabled = !car.connected && !busy, onClick = {
                    scope.launch { DebugAutomation.turnOffNow(context) }
                }) { Text("Tắt ngay") }
            } else Text(if (car.connected) "Đang trên xe: không hẹn tắt gỡ lỗi." else "Chờ phiên kết nối xe tiếp theo.",
                style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ẩn Tùy chọn nhà phát triển", style = MaterialTheme.typography.titleMedium)
                Text(if (prefs.hideDeveloperOptions && !state.developerOptions) "Đang ẩn mục trong Cài đặt. Trạng thái ADB hiển thị ở trên."
                    else "Thay đổi trạng thái hiển thị mục nhà phát triển trong Cài đặt.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(prefs.hideDeveloperOptions && !state.developerOptions, enabled = state.permission && !busy, onCheckedChange = { hidden ->
                busy = true
                scope.launch { try { DebugAutomation.setHidden(context, hidden) } finally { busy = false } }
            })
        }
        Text("Ẩn mục này không che trạng thái ADB với ứng dụng khác và không đảm bảo app ngân hàng chấp nhận.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tự bật gỡ lỗi khi khởi động lại máy", style = MaterialTheme.typography.titleMedium)
                Text("Bật lại USB debugging sau khi máy khởi động và mở khóa, nếu quyền hệ thống còn hiệu lực. Shizuku vẫn cần được khởi động lại riêng.",
                    style = MaterialTheme.typography.bodySmall)
            }
            Switch(boot, enabled = state.permission && !busy, onCheckedChange = { boot = it; prefs.enableAfterBoot = it })
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
