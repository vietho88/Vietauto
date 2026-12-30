package net.prototux.aare.adb

import android.content.Intent
import net.prototux.aare.debugcontrol.DebugAutomation
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager

@Composable
internal fun AdbSetup(guided: Boolean = false, shortcut: Boolean = false) {
    if (AdbBridge.mode.collectAsState().value == net.prototux.aare.DriveMode.LITE) {
        if (!shortcut) Text("Lite đã tắt ADB. Chọn Full hoặc Tự động ở Trang chủ để kết nối.")
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by AdbBridge.state.collectAsState()
    var pairingPort by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var connectPort by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    var connectOnly by remember { mutableStateOf(false) }
    var restartWifi by remember { mutableStateOf(false) }
    val discoveryMessage by AdbPairingService.message.collectAsState()
    fun beginDiscovery() {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            message = "Cần bật thông báo VietAuto để nhập mã ghép đôi."
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            return
        }
        val reconnect = connectOnly
        val reset = reconnect && restartWifi
        restartWifi = false
        busy = true
        message = ""
        scope.launch {
            try {
                if (reset) DebugAutomation.restartWireless(context)
                if (reconnect) withContext(Dispatchers.IO) { AdbBridge.prepareReconnect(context) }
                AdbPairingService.begin(context, reconnect)
            } catch (_: Exception) {
                message = if (reset) "Không khởi động lại được. Hãy kiểm tra Gỡ lỗi không dây trong Cài đặt điện thoại."
                    else "Chưa bắt đầu được. Kiểm tra quyền thông báo và mạng cục bộ rồi thử lại."
            } finally { busy = false }
        }
    }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.all { it }) beginDiscovery()
        else message = "Cần quyền thông báo và mạng lân cận để tìm ADB. Bạn có thể cấp lại trong Thông tin ứng dụng."
    }
    fun startDiscovery(connect: Boolean, reset: Boolean = false) {
        restartWifi = reset
        if (Build.VERSION.SDK_INT < 30) { message = "Ghép đôi không dây cần Android 11 trở lên."; return }
        connectOnly = connect
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= 33) { add(Manifest.permission.POST_NOTIFICATIONS); add(Manifest.permission.NEARBY_WIFI_DEVICES) }
            if (Build.VERSION.SDK_INT >= 37) add(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isEmpty()) beginDiscovery() else permissionRequest.launch(needed.toTypedArray())
    }
    val working = busy || state.phase == AdbPhase.PAIRING || state.phase == AdbPhase.CONNECTING
    var confirmReconnect by remember { mutableStateOf(false) }
    fun reconnect() {
        confirmReconnect = true
    }
    if (confirmReconnect) AlertDialog(
        onDismissRequest = { confirmReconnect = false },
        title = { Text("Kết nối lại ADB?") },
        text = {
            val debug by DebugAutomation.state.collectAsState()
            LaunchedEffect(Unit) { DebugAutomation.refresh(context) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kết nối lại sẽ giữ khóa ghép đôi và tìm lại cổng. Âm thanh và các ô trên xe có thể tạm dừng.")
                HorizontalDivider()
                Text("Đổi Wi-Fi nhưng chưa có cổng?", style = MaterialTheme.typography.titleSmall)
                if (debug.permission && debug.wifiAdb) {
                    Text("VietAuto sẽ tắt rồi bật lại gỡ lỗi Wi-Fi. Các phiên ADB không dây khác sẽ ngắt. Chỉ xác nhận mạng bạn tin dùng khi Android hỏi.")
                    OutlinedButton(onClick = {
                        confirmReconnect = false
                        startDiscovery(true, reset = true)
                    }) { Text("Khởi động lại gỡ lỗi Wi-Fi và kết nối") }
                } else {
                    Text(if (!debug.permission)
                        "Để dùng nút khởi động lại, khi ADB còn hoạt động hãy vào Cài đặt → Gỡ lỗi & cầu nối → Cấp quyền qua ADB."
                        else "Gỡ lỗi Wi-Fi đang tắt. Bật lại trên điện thoại rồi thử lại.")
                    TextButton(onClick = {
                        confirmReconnect = false
                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                            .onFailure { message = "Hãy mở Tùy chọn nhà phát triển trên điện thoại." }
                    }) { Text("Mở Tùy chọn nhà phát triển") }
                }
            }
        },
        confirmButton = { TextButton(onClick = {
            confirmReconnect = false
            startDiscovery(true)
        }) { Text("Kết nối lại") } },
        dismissButton = { TextButton(onClick = { confirmReconnect = false }) { Text("Hủy") } }
    )
    if (shortcut) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { reconnect() }, enabled = !working && Build.VERSION.SDK_INT >= 30,
                modifier = Modifier.fillMaxWidth()) {
                Text("Kết nối lại ADB")
            }
            val hint = when {
                message.isNotBlank() -> message
                working -> "Đang kết nối…"
                discoveryMessage.isNotBlank() && !state.launcherReady -> discoveryMessage
                state.phase == AdbPhase.UNPAIRED -> "Lần đầu sử dụng, hãy ghép đôi bên dưới."
                else -> ""
            }
            if (hint.isNotBlank()) Text(hint, style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!guided) Text("Cầu nối ADB của VietAuto", style = MaterialTheme.typography.titleLarge)
        Text(when (state.phase) {
            AdbPhase.CONNECTED -> "Đã kết nối ADB với điện thoại"
            AdbPhase.CONNECTING -> "Trạng thái: Đang mở cầu nối"
            AdbPhase.PAIRING -> "Trạng thái: Đang ghép đôi"
            AdbPhase.PAIRED -> "Đã lưu khóa trên máy. Bật gỡ lỗi Wi-Fi để kết nối lại. Ghép đôi lại nếu điện thoại đã quên khóa."
            AdbPhase.UNPAIRED -> "Trạng thái: Chưa ghép đôi"
        })
        if (state.phase == AdbPhase.CONNECTED) Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kiểm tra dịch vụ VietAuto", style = MaterialTheme.typography.titleMedium)
                for (helper in AdbHelper.entries) {
                    val result = when (helper) {
                        in state.helpers -> "Đã phản hồi"
                        in state.checked -> "Không phản hồi"
                        else -> "Đang kiểm tra…"
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Text(helper.label, Modifier.weight(1f))
                        Text(result, color = if (helper in state.checked && helper !in state.helpers)
                            MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                }
                Text("Kiểm tra kết nối dịch vụ. Việc phát nhạc và mở ứng dụng cần thử trên xe.",
                    style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = state.checked.size == AdbHelper.entries.size, onClick = {
                    scope.launch(Dispatchers.IO) { AdbBridge.verify(context) }
                }) { Text("Kiểm tra lại") }
            }
        }
        if (guided) {
            val reconnect = state.phase == AdbPhase.PAIRED
            if (state.phase != AdbPhase.CONNECTED) {
                Text(if (reconnect) "Bật Wi-Fi và Gỡ lỗi không dây để dùng lại khóa đã lưu."
                    else "Bật Wi-Fi và Gỡ lỗi không dây. Chọn Ghép nối thiết bị bằng mã, rồi nhập 6 số vào thông báo VietAuto.")
                if (!reconnect) Button(onClick = { startDiscovery(false) }, enabled = !working, modifier = Modifier.fillMaxWidth()) {
                    Text(if (working) "Đang kết nối…" else "Ghép đôi bằng thông báo")
                }
                if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                        .onFailure { message = "Hãy mở Tùy chọn nhà phát triển trong Cài đặt điện thoại." }
                }) { Text("Mở Tùy chọn nhà phát triển") }
            }
        } else {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ghép đôi ngay trên điện thoại", style = MaterialTheme.typography.titleMedium)
                Text("1. Bấm Ghép đôi bằng thông báo.\n2. Mở Gỡ lỗi không dây → Ghép nối thiết bị bằng mã.\n3. Kéo thanh thông báo xuống, chọn Nhập mã ghép đôi của VietAuto và gửi mã 6 số. App tự tìm cổng và kết nối.")
                Button(onClick = { startDiscovery(false) }, enabled = !busy) { Text("Ghép đôi bằng thông báo") }
                OutlinedButton(onClick = { reconnect() }, enabled = !working) { Text("Kết nối lại ADB") }
                if (discoveryMessage.isNotEmpty()) Text(discoveryMessage)
                Text("Cần bật Wi-Fi và Gỡ lỗi không dây. Không cần máy tính, root hoặc cài Shizuku. Sau khởi động lại, bấm Kết nối lại ADB khi Gỡ lỗi không dây đã bật.")
            }
        }
        OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }) { Text("Mở Gỡ lỗi không dây trong Cài đặt") }
        TextButton(onClick = { manual = !manual }) { Text(if (manual) "Ẩn nhập cổng thủ công" else "Không tìm thấy? Nhập cổng thủ công") }
        if (manual) {
        Text("Bật Tùy chọn nhà phát triển và Gỡ lỗi không dây. Mở Ghép nối thiết bị bằng mã, giữ cửa sổ đó mở và nhập cổng cùng mã 6 số.")
        OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }) { Text("Mở Tùy chọn nhà phát triển") }
        OutlinedTextField(pairingPort, { pairingPort = it.filter(Char::isDigit).take(5) }, label = { Text("Cổng ghép đôi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(pairingCode, { pairingCode = it.filter(Char::isDigit).take(6) }, label = { Text("Mã ghép đôi 6 số") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
        Button(enabled = !busy && AdbPairingInput.validPort(pairingPort) && AdbPairingInput.validCode(pairingCode), onClick = {
            busy = true
            val code = pairingCode
            pairingCode = ""
            scope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { AdbBridge.pair(context, pairingPort, code) } }
                message = if (result.getOrDefault(false)) "Đã ghép đôi. Nhập cổng kết nối trên màn hình Gỡ lỗi không dây." else "Ghép đôi thất bại. Kiểm tra cổng và mã rồi thử lại."
                net.prototux.aare.privileged.Privileged.refresh(context)
                busy = false
            }
        }) { Text("Ghép đôi") }
        Text("Cổng kết nối khác cổng ghép đôi; xem tại màn hình Gỡ lỗi không dây.")
        OutlinedTextField(connectPort, { connectPort = it.filter(Char::isDigit).take(5) }, label = { Text("Cổng kết nối") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Button(enabled = !busy && AdbPairingInput.validPort(connectPort), onClick = {
            busy = true
            scope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { AdbBridge.connect(context, connectPort) } }
                message = if (result.getOrDefault(false)) "Đã mở kết nối. Xem kết quả kiểm tra dịch vụ phía trên." else "Không kết nối được; kiểm tra gỡ lỗi không dây và cổng."
                net.prototux.aare.privileged.Privileged.refresh(context)
                busy = false
            }
        }) { Text("Kết nối ADB") }
        }
        if (state.phase == AdbPhase.CONNECTED) OutlinedButton(onClick = { scope.launch(Dispatchers.IO) { AdbBridge.disconnect(context) } }) { Text("Ngắt và tạm dừng tự kết nối") }
        Button(enabled = !busy && state.phase == AdbPhase.CONNECTED, onClick = {
            busy = true
            scope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { net.prototux.aare.setup.ShizukuSetupClient(context).grantAll() } }
                message = result.getOrNull()?.let { "Đã cấp ${it.count { item -> item.ok }}/${it.size} quyền. Kiểm tra lại các quyền còn thiếu." } ?: "Chưa cấp được quyền qua ADB."
                busy = false
            }
        }) { Text("Cấp quyền qua cầu nối ADB") }
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
