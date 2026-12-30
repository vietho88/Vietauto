package net.prototux.aare.workspace

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import net.prototux.aare.ui.car.carClickable
import kotlin.math.roundToInt

internal fun placeShortcut(order: List<String>, pkg: String, before: String?): List<String> {
    if (before == pkg) return order
    val next = order - pkg
    val at = next.indexOf(before).takeIf { it >= 0 } ?: next.size
    return next.take(at) + pkg + next.drop(at)
}

@Composable
private fun HomeIcon(app: WorkspaceApp, size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(23)).background(Color.White.copy(.16f)),
        contentAlignment = Alignment.Center) {
        val bitmap = app.icon
        if (bitmap != null) Image(bitmap.asImageBitmap(), app.label, Modifier.fillMaxSize())
        else Text(app.label.take(1), color = Color.White, fontSize = 22.sp)
    }
}

@Composable
internal fun WorkspaceHome(modifier: Modifier, apps: List<WorkspaceApp>, order: List<String>,
    slot: Int, save: (List<String>) -> Unit, open: (String) -> Unit, close: () -> Unit, dashboard: () -> Unit) {
    var library by remember { mutableStateOf(order.isEmpty()) }
    var dragged by remember { mutableStateOf<WorkspaceApp?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(Rect.Zero) }
    val cells = remember { mutableMapOf<String, Rect>() }
    val byPkg = remember(apps) { apps.associateBy { it.pkg } }
    val pinned = order.mapNotNull { byPkg[it] }
    val target = cells.entries.firstOrNull { it.value.contains(finger) }?.key
    val pill = RoundedCornerShape(50)
    val glass = Color.White.copy(.15f)
    @Composable fun button(label: String, click: () -> Unit) {
        Text(label, Modifier.background(glass, pill).carClickable(pill, onClick = click)
            .padding(horizontal = 14.dp, vertical = 11.dp), color = Color.White, fontSize = 14.sp)
    }
    @Composable fun tile(app: WorkspaceApp, home: Boolean) {
        var rect by remember { mutableStateOf(Rect.Zero) }
        DisposableEffect(app.pkg, home) { onDispose { if (home) cells.remove(app.pkg) } }
        val shape = RoundedCornerShape(18.dp)
        Column(Modifier.fillMaxWidth().onGloballyPositioned {
            rect = it.boundsInRoot()
            if (home) cells[app.pkg] = rect
        }.background(if (home && dragged != null && target == app.pkg) glass else Color.Transparent, shape)
            .pointerInput(app.pkg, order, home) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragged = app; finger = rect.topLeft + it },
                    onDragCancel = { dragged = null },
                    onDragEnd = {
                        if (area.contains(finger)) save(placeShortcut(order, app.pkg,
                            cells.entries.firstOrNull { it.value.contains(finger) }?.key))
                        dragged = null
                    }
                ) { change, delta -> change.consume(); finger += delta }
            }.carClickable(shape) {
                if (home) open(app.pkg)
                else save(if (app.pkg in order) order - app.pkg else order + app.pkg)
            }.padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                HomeIcon(app, if (home) 54.dp else 44.dp)
                if (!home) Text(if (app.pkg in order) "−" else "+",
                    Modifier.align(Alignment.TopEnd).offset(5.dp, (-4).dp).background(Color(0xff2766d9), pill)
                        .padding(horizontal = 5.dp), color = Color.White)
            }
            Text(app.label, Modifier.padding(top = 4.dp), color = Color.White, fontSize = 13.sp,
                lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Box(modifier.onGloballyPositioned { origin = it.boundsInRoot().topLeft }
        .background(Brush.linearGradient(listOf(Color(0xff125e82), Color(0xff23295b), Color(0xff652e63))))
        .clickable(enabled = false) {}) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                button("‹  Ô ${slot + 1}", close)
                button(if (library) "Xong" else "Thư viện ứng dụng") { library = !library }
                button("Bảng điều khiển", dashboard)
            }
            Row(Modifier.fillMaxSize().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { area = it.boundsInRoot() }
                    .border(1.dp, if (dragged != null) Color.White else Color.Transparent, RoundedCornerShape(20.dp))) {
                    if (pinned.isEmpty()) Text("Giữ và kéo ứng dụng vào đây", Modifier.align(Alignment.Center).padding(12.dp), color = Color.White)
                    LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxSize()) {
                        items(pinned, key = { it.pkg }) { tile(it, true) }
                    }
                }
                if (library) Column(Modifier.weight(.75f).fillMaxHeight().background(glass, RoundedCornerShape(20.dp)).padding(8.dp)) {
                    Text("Chạm + để ghim, − để gỡ", color = Color.White, fontSize = 13.sp)
                    LazyVerticalGrid(GridCells.Adaptive(82.dp), Modifier.fillMaxSize()) {
                        items(apps, key = { it.pkg }) { tile(it, false) }
                    }
                }
            }
        }
        dragged?.let { app ->
            Box(Modifier.offset { val p = finger - origin
                IntOffset(p.x.roundToInt() - 32.dp.roundToPx(), p.y.roundToInt() - 32.dp.roundToPx()) }) {
                HomeIcon(app, 64.dp)
            }
        }
    }
}
