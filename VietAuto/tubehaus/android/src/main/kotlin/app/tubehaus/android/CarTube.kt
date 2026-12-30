package app.tubehaus.android

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.media3.common.audio.AudioProcessor
import app.tubehaus.data.Store
import app.tubehaus.ui.App
import app.tubehaus.ui.AppState
import app.tubehaus.ui.CarPanels
import app.tubehaus.ui.PanelHost

/** VietAuto adapter. No TubeHaus activity, notification service or second Application. */
class CarTube(app: Application) {
    private val platform = AndroidPlatform(app)
    private val store = Store(platform.dataDir).also { store ->
        if (store.settings.value.lang.isBlank()) {
            // The car display has no Activity file picker. Start at TubeHaus's topic chooser.
            store.settings.update { it.copy(lang = "vi", region = it.region.ifBlank { "VN" }, welcomed = true, checkUpdates = false) }
        }
    }
    private val state = AppState(object : app.tubehaus.ui.Platform by platform {
        override val caster: app.tubehaus.ui.Caster? get() = null
        override val nearby: app.tubehaus.ui.Nearby? get() = null
        override val canDownload = false
        override val canPip = false
        override val notifiesUploads = false
        override val canChooseDownloads = false
        override val canPickPicture = false
        override val canOpenFolderFiles = false
        override val canPickFolder = false
    }, store)
    val player get() = platform.androidPlayer.exo

    private val panels = CarPanels()
    @Composable fun Content() = PanelHost(panels) { App(state) }
    fun back() = panels.back() || state.back()
    fun leave() {
        state.playback.close(keep = true)
        store.flush()
    }

    companion object {
        var audioProcessors: () -> Array<AudioProcessor> = { emptyArray() }
    }
}
