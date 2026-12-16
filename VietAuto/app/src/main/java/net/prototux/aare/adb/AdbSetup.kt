package net.prototux.aare.adb

import android.content.Intent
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

@Composable
internal fun AdbSetup() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by AdbBridge.state.collectAsState()
    var pairingPort by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var connectPort by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Cầu nối ADB của VietAuto", style = MaterialTheme.typography.titleLarge)
        Text(when (state.phase) {
            AdbPhase.CONNECTED -> "Trạng thái: Đang kết nối ADB"
            AdbPhase.CONNECTING -> "Trạng thái: Đang mở cầu nối"
            AdbPhase.PAIRING -> "Trạng thái: Đang ghép đôi"
            AdbPhase.PAIRED -> "Trạng thái: Chưa kết nối; nhập cổng để kết nối lại"
            AdbPhase.UNPAIRED -> "Trạng thái: Chưa ghép đôi"
        })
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
                message = if (result.getOrDefault(false)) "ADB đã kết nối. Sẵn sàng thử mở ứng dụng và âm thanh." else "Không kết nối được; kiểm tra gỡ lỗi không dây và cổng."
                net.prototux.aare.privileged.Privileged.refresh(context)
                busy = false
            }
        }) { Text("Kết nối ADB") }
        if (state.phase == AdbPhase.CONNECTED) OutlinedButton(onClick = { scope.launch(Dispatchers.IO) { AdbBridge.disconnect(context) } }) { Text("Ngắt cầu nối") }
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
