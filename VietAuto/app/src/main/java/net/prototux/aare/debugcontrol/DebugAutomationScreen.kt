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
fun DebugAutomationScreen(openAdb: () -> Unit) {
    val context = LocalContext.current
    val bridge by net.prototux.aare.adb.AdbBridge.state.collectAsState()
    val online = bridge.phase == net.prototux.aare.adb.AdbPhase.CONNECTED
    val prefs = remember { DebugPreferences(context) }
    val state by DebugAutomation.state.collectAsState()
    val car by ProjectionService.state.collectAsState()
    var offAfterExit by remember { mutableStateOf(prefs.offAfterExit) }
    var recover by remember { mutableStateOf(prefs.recoverWireless) }
    var restore by remember { mutableStateOf(prefs.restoreOnCar) }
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
        Text(if (state.permission) "Quyền quản lý gỡ lỗi: đã cấp" else "Cần cấp quyền quản lý cài đặt gỡ lỗi một lần qua ADB.",
            style = MaterialTheme.typography.bodyMedium)
        if (!state.permission) {
            Text("Quyền này cho VietAuto bật/tắt ADB và thay đổi mục Tùy chọn nhà phát triển, kể cả khi cầu nối đã ngắt.",
                style = MaterialTheme.typography.bodySmall)
            if (!online) Button(onClick = openAdb) { Text("Kết nối ADB") }
            if (online || Privileged.now(context).launcherShizuku) Button(enabled = !busy, onClick = {
                busy = true
                scope.launch { try { DebugAutomation.grant(context) } finally { busy = false } }
            }) { Text(if (busy) "Đang cấp quyền…" else if (online) "Cấp quyền qua ADB" else "Dự phòng qua Shizuku") }
        }
        Text("Gỡ lỗi USB: ${if (state.usbAdb) "bật" else "tắt"} · Gỡ lỗi Wi-Fi: ${if (state.wifiAdb) "bật" else "tắt"}",
            style = MaterialTheme.typography.bodySmall)
        Text("Nhà phát triển: ${if (state.developerOptions) "bật" else "tắt"} · ADB: ${if (online) "đã kết nối" else "đã ngắt"}",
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
            }) { Text("Bật gỡ lỗi USB") }
            val shizukuIntent = remember { context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api") }
            if (!online && !state.permission && shizukuIntent != null) TextButton(onClick = { context.startActivity(shizukuIntent) }) { Text("Mở Shizuku") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Khởi động lại gỡ lỗi Wi-Fi nếu ADB mất kết nối", style = MaterialTheme.typography.titleMedium)
                Text("VietAuto thử dùng khóa đã lưu trước. Nếu chưa nối được, ứng dụng có thể tắt rồi bật lại gỡ lỗi Wi-Fi tối đa một lần mỗi phiên xe. Các phiên ADB Wi-Fi khác có thể bị ngắt. Cần bật sẵn gỡ lỗi Wi-Fi và xác nhận mạng nếu Android hỏi.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(recover, enabled = (state.permission || recover) && !busy && android.os.Build.VERSION.SDK_INT >= 30,
                onCheckedChange = { recover = it; prefs.recoverWireless = it })
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tắt gỡ lỗi khi rời xe", style = MaterialTheme.typography.titleMedium)
                Text("Hẹn tắt gỡ lỗi USB, Wi-Fi và Tùy chọn nhà phát triển sau khi ngắt phiên kết nối xe. Kết nối lại sẽ hủy lịch.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(offAfterExit, enabled = state.permission && !busy, onCheckedChange = {
                if (!it) { restore = false; prefs.restoreOnCar = false }
                offAfterExit = it; prefs.offAfterExit = it; DebugAutomation.preferencesChanged(context)
            })
        }
        if (offAfterExit) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Bật lại cả ba khi kết nối xe", style = MaterialTheme.typography.titleMedium)
                    Text("Mỗi khi VietAuto nhận phiên xe, bật chế độ nhà phát triển, gỡ lỗi USB và Wi-Fi rồi tìm lại ADB. Chỉ dùng với xe và mạng tin cậy. Điện thoại có thể yêu cầu xác nhận Wi-Fi.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(restore, enabled = state.permission && !busy && !prefs.hideDeveloperOptions, onCheckedChange = {
                    restore = it
                    prefs.restoreOnCar = it
                    if (it) { boot = false; prefs.enableAfterBoot = false }
                })
            }
            if (prefs.hideDeveloperOptions) Text("Tắt tùy chọn ẩn bên dưới trước khi bật lại tự động.")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 120, 300).forEach { delay ->
                    FilterChip(seconds == delay, onClick = {
                        seconds = delay; prefs.delaySeconds = delay; DebugAutomation.preferencesChanged(context)
                    }, label = { Text("${delay} giây") })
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
            Switch(prefs.hideDeveloperOptions, enabled = !restore && state.permission && !busy, onCheckedChange = { hidden ->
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
                Text("Bật lại gỡ lỗi USB sau khi máy khởi động và mở khóa, nếu quyền hệ thống còn hiệu lực.",
                    style = MaterialTheme.typography.bodySmall)
            }
            Switch(boot, enabled = !restore && state.permission && !busy, onCheckedChange = { boot = it; prefs.enableAfterBoot = it })
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
