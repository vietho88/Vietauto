package net.prototux.aare.player

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import net.prototux.aare.host.CarRuntime

/** The selection belongs to this process, never to the settings backup or diagnostics. */
internal object TubePlayer {
    var selected by mutableStateOf<VideoItem?>(null)
        private set

    fun chooseLocal(uri: android.net.Uri) {
        if (uri.scheme == "content") selected = VideoItem(uri.toString(), "Video đã chọn")
    }

    fun chooseLink(server: String, link: String, title: String? = null): Boolean {
        val playlist = tubePlaylist(server, link) ?: return false
        selected = VideoItem(playlist, title?.take(100)?.takeIf { it.isNotBlank() }
            ?: "TubeHaus · " + playlist.substringAfterLast('/').substringBefore('.'), tubeHls = true)
        return true
    }

    fun clear() { selected = null }
}

@Composable
internal fun TubePlayerScreen(runtime: CarRuntime, driving: Boolean, server: String, modifier: Modifier) {
    val item = TubePlayer.selected
    if (item == null || (item.tubeHls && (!tubeServerValidForItem(server, item.uri)))) {
        if (runtime.settings.videos) VideosScreen(runtime, driving, runtime.settings, modifier)
        else androidx.compose.foundation.layout.Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
            androidx.compose.material3.Text(if (driving) "Chỉ xem video khi xe đỗ."
                else "Chọn video trên Trang chủ VietAuto hoặc bấm Phát trên xe trong TubeHaus Web.")
        }
        return
    }
    key(item.uri) {
        VideoPlayerScreen(runtime, driving, item, runtime.settings,
            onClose = { runtime.actions.openLauncher() }, modifier = modifier)
    }
}
