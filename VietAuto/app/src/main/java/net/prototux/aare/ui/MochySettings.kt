package net.prototux.aare.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

import net.prototux.aare.ui.car.MOCHY
internal val provider = ComponentName(MOCHY, "com.mochyy.mochymusic.widget.NowPlaying4x1WidgetReceiver")
internal const val HOST = 4701
internal fun Context.widgetPrefs() = getSharedPreferences("mochy_widget", Context.MODE_PRIVATE)
internal fun Context.boundId(): Int {
    val id = widgetPrefs().getInt("id", 0)
    return if (id > 0 && runCatching { AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider == provider }.getOrDefault(false)) id else 0
}
internal var mochyRevision by mutableIntStateOf(0)

@Composable
internal fun MochySettings(refresh: Int) {
    val ctx = LocalContext.current
    val available = remember(refresh) { ctx.packageManager.getLaunchIntentForPackage(MOCHY) }
    if (available == null) return
    val prefs = remember { ctx.widgetPrefs() }
    val host = remember { AppWidgetHost(ctx.applicationContext, HOST) }
    val id = remember(mochyRevision, refresh) { ctx.boundId() }
    val shown = remember(mochyRevision) { prefs.getBoolean("show", true) }
    var pending by rememberSaveable { mutableIntStateOf(0) }
    fun finishBinding(ok: Boolean) {
        val candidate = pending
        pending = 0
        if (candidate <= 0) return
        if (ok && runCatching { AppWidgetManager.getInstance(ctx).getAppWidgetInfo(candidate)?.provider == provider }.getOrDefault(false)) {
            prefs.edit().putInt("id", candidate).apply()
        } else {
            runCatching { host.deleteAppWidgetId(candidate) }
            Toast.makeText(ctx, "Đang dùng thẻ nhạc VietAuto.", Toast.LENGTH_SHORT).show()
        }
        mochyRevision++
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        finishBinding(it.resultCode == android.app.Activity.RESULT_OK)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Widget Mochy trên màn hình xe", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(shown, { prefs.edit().putBoolean("show", it).apply(); mochyRevision++ })
    }
    if (shown) {
        Text(if (id > 0) "Đã chọn widget 4 × 1 của Mochy. Khi xe di chuyển, VietAuto hiện thẻ điều khiển gọn."
            else "Mở Mochy từ danh sách ứng dụng trên xe để chọn bài. Bạn có thể dùng widget gốc thay cho thẻ nhạc VietAuto.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(enabled = pending == 0, onClick = {
            if (id > 0) {
                runCatching { host.deleteAppWidgetId(id) }
                prefs.edit().remove("id").apply()
                mochyRevision++
            } else {
                runCatching {
                    pending = host.allocateAppWidgetId()
                    require(pending > 0)
                    request.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider))
                }.onFailure { finishBinding(false) }
            }
        }) { Text(if (id > 0) "Dùng thẻ nhạc VietAuto" else "Dùng widget gốc Mochy 4 × 1") }
    }
}

