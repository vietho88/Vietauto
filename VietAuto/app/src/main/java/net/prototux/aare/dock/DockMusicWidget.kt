package net.prototux.aare.dock

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.prototux.aare.R
import net.prototux.aare.notify.CarNotificationListener
import net.prototux.aare.ui.car.carClickable
import net.prototux.aare.ui.car.MOCHY

internal fun dockMusicSource(pkg: String) = pkg == MOCHY || pkg == MUSIC_PACKAGE || pkg == "com.spotify.music"

/** Follow the active music session without claiming other apps' media controls. */
@Composable
internal fun DockMusicWidget(modifier: Modifier, vertical: Boolean, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val manager = remember(context, preview) { if (preview) null else context.getSystemService(MediaSessionManager::class.java) }
    val listener = remember(context) { ComponentName(context, CarNotificationListener::class.java) }
    val controller by produceState<MediaController?>(null, manager, listener) {
        if (manager == null) return@produceState
        while (true) {
            val next = runCatching { manager.getActiveSessions(listener)
                .filter { dockMusicSource(it.packageName) }
                .maxByOrNull { if (it.playbackState?.state == PlaybackState.STATE_PLAYING) 1 else 0 } }.getOrNull()
            if (next?.sessionToken != value?.sessionToken) value = next
            delay(2000)
        }
    }
    var metadata by remember(controller) { mutableStateOf(controller?.metadata) }
    var playback by remember(controller) { mutableStateOf(controller?.playbackState) }
    DisposableEffect(controller) {
        val callback = object : MediaController.Callback() {
            override fun onMetadataChanged(data: MediaMetadata?) { metadata = data }
            override fun onPlaybackStateChanged(state: PlaybackState?) { playback = state }
            override fun onSessionDestroyed() { metadata = null; playback = null }
        }
        runCatching { controller?.registerCallback(callback, Handler(Looper.getMainLooper())) }
        metadata = controller?.metadata; playback = controller?.playbackState
        onDispose { runCatching { controller?.unregisterCallback(callback) }; Unit }
    }
    val pkg = controller?.packageName ?: MUSIC_PACKAGE
    val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    val progress by produceState(0f, playback, duration) {
        val state = playback
        do {
            value = songProgress(state?.position ?: -1, duration,
                if (state?.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0)
                    android.os.SystemClock.elapsedRealtime() - state.lastPositionUpdateTime else 0,
                state?.playbackSpeed ?: 0f)
            if (state?.state != PlaybackState.STATE_PLAYING || duration <= 0) break
            delay(1000)
        } while (true)
    }
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        ?: when (pkg) {
            MOCHY -> "Mochy"
            "com.spotify.music" -> "Spotify"
            else -> stringResource(R.string.dock_music_empty)
        }
    val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
    val playing = playback?.state == PlaybackState.STATE_PLAYING
    val actions = playback?.actions ?: 0L
    @Composable fun cover() {
        Box(Modifier.size(48.dp).carClickable(shape) { onOpen(pkg) }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                if (art != null) Image(art.asImageBitmap(), title, Modifier.fillMaxSize())
                else Icon(Icons.Rounded.MusicNote, when (pkg) {
                    MOCHY -> "Mở Mochy"
                    "com.spotify.music" -> "Mở Spotify"
                    else -> stringResource(R.string.dock_music_open)
                }, Modifier.size(22.dp), tint = colors.onPrimaryContainer)
            }
        }
    }
    @Composable fun control(icon: ImageVector, label: String, supported: Boolean, command: (MediaController) -> Unit) {
        Box(Modifier.size(48.dp).carClickable(RoundedCornerShape(16.dp), enabled = controller != null && supported) {
            controller?.let { runCatching { command(it) } }
        }, contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(24.dp), tint = colors.onSurface.copy(alpha = if (controller != null && supported) 1f else .3f))
        }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val room = if (vertical) maxHeight else maxWidth
        val slots = if (controller == null) 1 else (room / 48.dp).toInt().coerceIn(1, 4)
        @Composable fun buttons() {
            if (controller == null || slots >= 2) cover()
            if (controller == null) return
            if (slots == 4) control(Icons.Rounded.SkipPrevious, "Bài trước",
                actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) { it.transportControls.skipToPrevious() }
            control(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Tạm dừng" else "Phát nhạc",
                actions and (PlaybackState.ACTION_PLAY_PAUSE or if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY) != 0L) {
                if (playing) it.transportControls.pause() else it.transportControls.play()
            }
            if (slots >= 3) control(Icons.Rounded.SkipNext, "Bài tiếp",
                actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) { it.transportControls.skipToNext() }
        }
        val span = 48.dp * slots
        val card = Modifier.clip(shape).background(colors.primary.copy(alpha = .10f))
        if (vertical) Column(card.height(span), horizontalAlignment = Alignment.CenterHorizontally) { buttons() }
        else Box(card.width(span)) {
            Row(verticalAlignment = Alignment.CenterVertically) { buttons() }
            if (duration > 0) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = 12.dp).height(2.dp).background(colors.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(colors.primary))
            }
        }
    }
}

// Reserve one touch target for music and only add whole controls in leftover space.
internal fun musicLimit(available: Float, shortcuts: Float): Float {
    val slots = ((available - shortcuts) / 48f).toInt().coerceIn(1, 4)
    return (slots * 48f).coerceAtMost(available.coerceAtLeast(0f))
}

internal fun songProgress(position: Long, duration: Long, elapsed: Long, speed: Float): Float {
    if (duration <= 0 || position < 0 || !speed.isFinite()) return 0f
    return ((position + elapsed.coerceAtLeast(0) * speed) / duration).coerceIn(0f, 1f)
}

private const val MUSIC_PACKAGE = "com.google.android.apps.youtube.music"
