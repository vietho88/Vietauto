package net.prototux.aare.workspace

import android.view.TextureView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import net.prototux.aare.ui.car.CarAppEntry
import net.prototux.aare.ui.car.RoundIcon
import net.prototux.aare.ui.car.carClickable
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

@Composable
internal fun PaneActions(anchor: Offset, slot: Int, count: Int, expanded: Boolean, occupied: Boolean,
    dismiss: () -> Unit, change: () -> Unit, expand: () -> Unit, swap: (Int) -> Unit, close: () -> Unit) {
    var swapping by remember(slot) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.scrim.copy(alpha = .24f)).clickable(onClick = dismiss)) {
        val width = minOf(maxWidth, 224.dp)
        val top = with(androidx.compose.ui.platform.LocalDensity.current) {
            (anchor.y.toDp() + 42.dp).coerceIn(0.dp, (maxHeight - 216.dp).coerceAtLeast(0.dp))
        }
        val shape = RoundedCornerShape(16.dp)
        Column(Modifier.padding(top = top).offset {
            val left = (anchor.x - width.toPx() / 2).roundToInt().coerceIn(0, (maxWidth - width).roundToPx())
            IntOffset(left, 0)
        }.width(width).background(colors.surfaceContainerHigh, shape).verticalScroll(rememberScrollState()).padding(8.dp)) {
            @Composable fun action(label: String, destructive: Boolean = false, click: () -> Unit) {
                Text(label, color = if (destructive) colors.error else colors.onSurface,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).carClickable(shape, onClick = click)
                        .padding(horizontal = 16.dp, vertical = 12.dp))
            }
            if (swapping) {
                for (index in 0 until count) if (index != slot) action("Đổi với ô ${index + 1}") { swap(index) }
                action("Quay lại") { swapping = false }
            } else {
                action(if (occupied) "Đổi ứng dụng" else "Mở ứng dụng", click = change)
                if (count > 1) {
                    action(if (expanded) "Thu nhỏ" else "Phóng to", click = expand)
                    action("Đổi vị trí") { if (count == 2) swap(1 - slot) else swapping = true }
                }
                if (occupied) action("Đóng ứng dụng", true, close)
            }
        }
    }
}

@Composable
internal fun RunningApps(sessions: Map<Int, CarAppEntry>, views: Map<String, AtomicReference<TextureView?>>,
    dismiss: () -> Unit, select: (Int) -> Unit, close: (Map<Int, String>) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.surface).clickable(enabled = false) {}.padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Đang chạy trên xe (${sessions.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (sessions.isNotEmpty()) TextButton(onClick = { close(sessions.mapValues { it.value.packageName }); dismiss() }) {
                Text("Đóng tất cả", color = colors.error)
            }
            RoundIcon(Icons.Rounded.Close, "Quay lại", filled = false, onClick = dismiss)
        }
        if (sessions.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Không có ứng dụng đang chạy")
        }
        LazyVerticalGrid(GridCells.Adaptive(220.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            sessions.forEach { (index, app) ->
                item(key = app.packageName) {
                    val shape = RoundedCornerShape(16.dp)
                    Column(Modifier.background(colors.surfaceContainerHigh, shape).padding(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(app.label, Modifier.weight(1f).padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            RoundIcon(Icons.Rounded.Close, "Đóng ${app.label} trên xe", filled = false,
                                onClick = { close(mapOf(index to app.packageName)) })
                        }
                        Column(Modifier.fillMaxWidth().carClickable(shape) { select(index) },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            // Read once per card, at thumbnail resolution. Never persist app pixels.
                            val shot = remember(app.packageName) {
                                val view = views[app.packageName]?.get()
                                if (view == null || !view.isAvailable || view.width <= 0) null else runCatching {
                                    val h = (320f * view.height / view.width).roundToInt().coerceIn(1, 480)
                                    view.getBitmap(320, h)
                                }.getOrNull()
                            }
                            Box(Modifier.fillMaxWidth().height(116.dp), contentAlignment = Alignment.Center) {
                                val image = shot ?: app.icon
                                if (image != null) Image(image.asImageBitmap(), null,
                                    if (shot == null) Modifier.size(52.dp) else Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                else Text(app.label.take(1), style = MaterialTheme.typography.headlineMedium)
                            }
                            Text("Ô ${index + 1}", Modifier.padding(6.dp), color = colors.primary)
                        }
                    }
                }
            }
        }
    }
}
