package net.prototux.aare.ui.car

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

import androidx.compose.ui.platform.LocalContext
import net.prototux.aare.ui.HOST
import net.prototux.aare.ui.boundId
import net.prototux.aare.ui.mochyRevision
import net.prototux.aare.ui.provider
import net.prototux.aare.ui.widgetPrefs

internal const val MOCHY = "com.mochy.mochymusic"

@Composable
private fun OriginalWidget(id: Int, width: Int): Boolean {
    val context = LocalContext.current
    val host = remember(context) { AppWidgetHost(context, HOST) }
    val view = remember(context, id) {
        runCatching {
            val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(id)
            require(info?.provider == provider)
            host.createView(context, id, info)
        }.getOrNull()
    } ?: return false
    var failed by remember(id) { mutableStateOf(false) }
    DisposableEffect(host, id) {
        runCatching { host.startListening() }.onFailure { failed = true }
        onDispose { runCatching { host.stopListening() }; Unit }
    }
    if (failed) return false
    LaunchedEffect(view, width) {
        @Suppress("DEPRECATION")
        runCatching { view.updateAppWidgetSize(Bundle(), width, 96, width, 96) }.onFailure { failed = true }
    }
    AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().height(96.dp))
    return true
}

@Composable
internal fun MochyCard(state: CarUiState, actions: CarActions, app: CarAppEntry) {
    val ctx = LocalContext.current
    if (!remember(mochyRevision) { ctx.widgetPrefs().getBoolean("show", true) }) return
    val id = remember(mochyRevision, app.id) { ctx.boundId() }
    val track = state.nowPlaying?.takeIf { it.appId == app.id }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.CenterStart) {
        val width = minOf(maxWidth, 580.dp)
        val compact = width < 340.dp
        Box(Modifier.width(width)) {
            if (id > 0 && !compact && !state.drivingRestricted && OriginalWidget(id, width.value.toInt())) return@Box
            val shape = MaterialTheme.shapes.large
            Row(Modifier.fillMaxWidth().height(80.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).fillMaxHeight().carClickable(shape) { actions.openApp(app) },
                    verticalAlignment = Alignment.CenterVertically) {
                    val art = track?.art ?: app.icon
                    if (art != null) Image(art.asImageBitmap(), "Mochy", Modifier.size(54.dp).clip(MaterialTheme.shapes.medium))
                    Column(Modifier.padding(horizontal = 10.dp)) {
                        Text(track?.title?.ifBlank { "Mochy" } ?: "Mochy", maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium)
                        Text(track?.subtitle?.ifBlank { "Mochy" } ?: "Chọn bài hát", maxLines = 1,
                            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (!compact && track != null) RoundIcon(Icons.Rounded.SkipPrevious, "Bài trước", false, 48.dp, actions::mediaPrevious)
                RoundIcon(when {
                    track == null -> Icons.Rounded.LibraryMusic
                    track.playing -> Icons.Rounded.Pause
                    else -> Icons.Rounded.PlayArrow
                }, if (track == null) "Mở Mochy" else if (track.playing) "Tạm dừng" else "Phát nhạc", true, 48.dp) {
                    if (track == null) actions.openApp(app) else actions.mediaPlayPause()
                }
                if (!compact && track != null) RoundIcon(Icons.Rounded.SkipNext, "Bài tiếp", false, 48.dp, actions::mediaNext)
            }
        }
    }
}
