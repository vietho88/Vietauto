package net.prototux.aare.player

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import app.tubehaus.android.CarTube
import app.tubehaus.ui.CarSearchKeys
import app.tubehaus.ui.LocalCarSearchKeys
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.host.templates.CarKeyboard
import net.prototux.aare.host.templates.KeyboardMode
import net.prototux.aare.host.templates.KeyboardSink

// App-wide library and browsing state. The player owns the car channel only while visible.
private var library: CarTube? = null

@Composable
internal fun TubeHome(runtime: CarRuntime, driving: Boolean, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (driving) {
            Text("Chỉ mở TubeHaus khi xe đỗ.")
            return@Box
        }
        val tube = remember {
            CarTube.audioProcessors = {
                CarVideoPlayer.carProcessors(CarPlayerAudio.mediaFormat ?: CarVideoPlayer.DEFAULT_FORMAT)
            }
            library ?: CarTube(runtime.context.applicationContext as Application).also { library = it }
        }
        val player = tube.player
        DisposableEffect(runtime, tube) {
            val back: () -> Boolean = { tube.back() }
            runtime.registerScreenBack(CarRuntime.TUBE_HOME_ID, back)
            val listener = object : Player.Listener {
                override fun onEvents(p: Player, events: Player.Events) {
                    CarPlayerAudio.setPlaying(p.playWhenReady &&
                        p.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE &&
                        p.playbackState != Player.STATE_IDLE && p.playbackState != Player.STATE_ENDED)
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (!isPlaying) CarPlayerAudio.flush()
                }
                override fun onVolumeChanged(volume: Float) {
                    if (volume > 0 && CarPlayerAudio.toCar.value) player.volume = 0f
                }
            }
            player.addListener(listener)
            CarPlayerAudio.setActive(true)
            onDispose {
                runtime.unregisterScreenBack(CarRuntime.TUBE_HOME_ID, back)
                player.removeListener(listener)
                tube.leave()
                CarPlayerAudio.setPlaying(false)
                CarPlayerAudio.setActive(false)
                CarPlayerAudio.flush()
            }
        }
        LaunchedEffect(player) {
            CarPlayerAudio.toCar.collect { player.volume = if (it) 0f else 1f }
        }
        val keys: CarSearchKeys = { value, change, submit, hide ->
            val latest by rememberUpdatedState(value)
            CarKeyboard(KeyboardMode.Text, object : KeyboardSink {
                override fun type(text: String) = change(latest + text)
                override fun backspace() = change(latest.dropLast(1))
                override fun submit() = submit.invoke()
                override fun hide() = hide.invoke()
            }, Icons.Rounded.Search, keyHeight = 44.dp)
        }
        CompositionLocalProvider(LocalCarSearchKeys provides keys) { tube.Content() }
    }
}
