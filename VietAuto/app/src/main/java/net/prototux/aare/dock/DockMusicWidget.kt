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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.prototux.aare.R
import net.prototux.aare.notify.CarNotificationListener
import net.prototux.aare.ui.car.carClickable

/** A VietAuto mini player following YouTube Music only, not an Android AppWidget host. */
@Composable
internal fun DockMusicWidget(modifier: Modifier, vertical: Boolean, onOpen: () -> Unit) {
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val manager = remember(context, preview) { if (preview) null else context.getSystemService(MediaSessionManager::class.java) }
    val listener = remember(context) { ComponentName(context, CarNotificationListener::class.java) }
    val controller by produceState<MediaController?>(null, manager, listener) {
        if (manager == null) return@produceState
        while (true) {
            val next = runCatching { manager.getActiveSessions(listener).firstOrNull { it.packageName == MUSIC_PACKAGE } }.getOrNull()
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
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.dock_music_empty)
    val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
    val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
    val playing = playback?.state == PlaybackState.STATE_PLAYING
    val actions = playback?.actions ?: 0L
    @Composable fun cover() {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colors.primaryContainer)
            .carClickable(RoundedCornerShape(10.dp), onClick = onOpen), contentAlignment = Alignment.Center) {
            if (art != null) Image(art.asImageBitmap(), stringResource(R.string.dock_music_open), Modifier.fillMaxSize())
            else Icon(Icons.Rounded.MusicNote, stringResource(R.string.dock_music_open), Modifier.size(22.dp), tint = colors.onPrimaryContainer)
        }
    }
    @Composable fun control(icon: ImageVector, label: String, supported: Boolean, command: (MediaController) -> Unit) {
        Box(Modifier.size(48.dp).carClickable(RoundedCornerShape(16.dp), enabled = controller != null && supported) {
            controller?.let { runCatching { command(it) } }
        }, contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(24.dp), tint = colors.onSurface.copy(alpha = if (controller != null && supported) 1f else .3f))
        }
    }
    @Composable fun buttons() {
        control(Icons.Rounded.SkipPrevious, "Bài trước", actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) { it.transportControls.skipToPrevious() }
        control(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Tạm dừng" else "Phát nhạc",
            actions and (PlaybackState.ACTION_PLAY_PAUSE or if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY) != 0L) {
            if (playing) it.transportControls.pause() else it.transportControls.play()
        }
        control(Icons.Rounded.SkipNext, "Bài tiếp", actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) { it.transportControls.skipToNext() }
    }
    if (vertical) Column(modifier.clip(shape).background(colors.surfaceContainerHigh).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) { cover(); buttons() }
    else Row(modifier.clip(shape).background(colors.surfaceContainerHigh).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        cover()
        Column(Modifier.weight(1f).carClickable(shape, onClick = onOpen)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.onSurface, style = MaterialTheme.typography.bodyMedium)
            Text(artist.ifBlank { "YouTube Music" }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
        buttons()
    }
}

private const val MUSIC_PACKAGE = "com.google.android.apps.youtube.music"
