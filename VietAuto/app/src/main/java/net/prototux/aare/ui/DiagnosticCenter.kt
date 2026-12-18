package net.prototux.aare.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.prototux.aare.BuildConfig
import net.prototux.aare.adb.AdbBridge
import net.prototux.aare.diagnostics.*
import net.prototux.aare.permissions.Capability
import net.prototux.aare.service.ProjectionService
import java.text.DateFormat
import java.util.Date

/** Passive checks only. Never starts shell helpers or restarts wireless debugging. */
@Composable
internal fun DiagnosticCenter(open: (DiagnosticTarget) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var checks by remember { mutableStateOf<List<DiagnosticCheck>>(emptyList()) }
    var sampledAt by remember { mutableStateOf(0L) }
    var revision by remember { mutableIntStateOf(0) }
    var report by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lifecycle, revision) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                checks = withContext(Dispatchers.IO) {
                    fun read(check: () -> Boolean): Boolean? = runCatching(check).getOrNull()
                    val session = ProjectionService.state.value
                    val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    diagnosticChecks(DiagnosticFacts(
                        bridge = AdbBridge.state.value,
                        connected = session.connected, findingCar = session.findingCar,
                        audioCapture = session.audioCapture,
                        notificationAccess = read { Capability.NOTIFICATION_LISTENER.granted(context) },
                        runtimePermissions = read { Capability.RUNTIME_PERMISSIONS.granted(context) },
                        overlay = read { Settings.canDrawOverlays(context) },
                        batteryUnrestricted = power?.let { read { it.isIgnoringBatteryOptimizations(context.packageName) } },
                        interactive = power?.let { read { it.isInteractive } },
                        sessionError = session.lastError != null,
                    ))
                }
                sampledAt = System.currentTimeMillis()
                delay(3_000)
            }
        }
    }
    Section("Tổng quan hệ thống") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("VietAuto ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.headlineSmall)
            val attention = checks.count { it.level == DiagnosticLevel.ATTENTION }
            Text(if (checks.isEmpty()) "Đang kiểm tra…" else if (attention > 0) "$attention mục cần kiểm tra" else "Không phát hiện mục cần xử lý trong các kiểm tra hiện tại",
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
            Text("Kiểm tra thụ động khi mở trang này, cập nhật mỗi 3 giây. Kết nối sẵn sàng chưa đảm bảo từng ứng dụng có hình hoặc loa xe có tiếng.",
                style = MaterialTheme.typography.bodySmall)
            if (sampledAt > 0) Text("Lần kiểm tra gần nhất ${DateFormat.getTimeInstance().format(Date(sampledAt))}", style = MaterialTheme.typography.labelMedium)
            OutlinedButton(onClick = { revision++ }, modifier = Modifier.fillMaxWidth()) { Text("Kiểm tra lại") }
            Button(onClick = {
                // Freeze exactly what is reviewed and shared. Never include car names, ports,
                // app contents, settings backups or unfiltered exception messages.
                report = buildString {
                    appendLine("VietAuto ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Android API ${Build.VERSION.SDK_INT}")
                    appendLine("Thời điểm ${DateFormat.getDateTimeInstance().format(Date(sampledAt))}")
                    checks.forEach { appendLine("${it.title} [${it.level.name}]\n${it.detail}") }
                    appendLine(SupportLog.preview())
                    appendLine(SupportLog.incidentPreview())
                }
            }, enabled = checks.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Xem báo cáo để chia sẻ") }
        }
    }
    checks.forEach { check ->
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val color = when (check.level) {
                    DiagnosticLevel.READY -> MaterialTheme.colorScheme.primary
                    DiagnosticLevel.ATTENTION -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val status = when (check.level) { DiagnosticLevel.READY -> "Sẵn sàng"
                    DiagnosticLevel.ATTENTION -> "Cần kiểm tra"; DiagnosticLevel.IDLE -> "Thông tin"
                    DiagnosticLevel.UNKNOWN -> "Chưa xác minh" }
                Text(check.title, style = MaterialTheme.typography.titleMedium)
                Text(status, color = color, style = MaterialTheme.typography.labelLarge)
                Text(check.detail, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { open(check.target) }) { Text("Mở thiết lập") }
            }
        }
    }
    report?.let { frozen ->
        AlertDialog(onDismissRequest = { report = null },
            title = { Text("Xem báo cáo chẩn đoán") },
            text = {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                        Text(frozen, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, frozen)
                }, "Chia sẻ báo cáo VietAuto")) }.onFailure {
                    android.widget.Toast.makeText(context, "Chưa mở được trình chia sẻ", android.widget.Toast.LENGTH_SHORT).show()
                }
            }) { Text("Chia sẻ") } },
            dismissButton = { TextButton(onClick = { report = null }) { Text("Đóng") } })
    }
}
