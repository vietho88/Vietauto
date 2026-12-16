package net.prototux.aare.dock

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import net.prototux.aare.Settings
import net.prototux.aare.ui.VietAutoPhoneColors
import net.prototux.aare.workspace.WorkspaceConfig
import net.prototux.aare.ui.theme.PhoneTheme
import net.prototux.aare.workspace.WorkspaceApp
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.lang.reflect.Proxy

private val demoApps = listOf(WorkspaceApp("com.maps.app", "Bản đồ"), WorkspaceApp("com.music.app", "Âm nhạc"))
private val demoDock = DockConfig(entries = DockConfig.defaults().filter { it.kind !in listOf(DockKind.COMMUTE, DockKind.TRIP) } +
    listOf(DockEntry("map", DockKind.APP, "com.maps.app", "Bản đồ"), DockEntry("music", DockKind.APP, "com.music.app", "Âm nhạc")))

/** Layoutlib only: a tiny preference store keeps previews independent from a real phone. */
private fun previewSettings(base: Context): Settings {
    val values = mutableMapOf<String, Any>(DockConfig.KEY to demoDock.toJson(), "vf6_workspace" to
        WorkspaceConfig(packages = listOf("com.maps.app", "com.music.app", null, null)).toJson())
    lateinit var prefs: SharedPreferences
    lateinit var editor: SharedPreferences.Editor
    editor = Proxy.newProxyInstance(SharedPreferences.Editor::class.java.classLoader, arrayOf(SharedPreferences.Editor::class.java)) { _, method, args ->
        when {
            method.name.startsWith("put") -> { if (args!![1] == null) values.remove(args[0]) else values[args[0] as String] = args[1]!!; editor }
            method.name == "remove" -> { values.remove(args!![0]); editor }
            method.name == "clear" -> { values.clear(); editor }
            method.name == "commit" -> true
            else -> null
        }
    } as SharedPreferences.Editor
    prefs = Proxy.newProxyInstance(SharedPreferences::class.java.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
        when {
            method.name == "edit" -> editor
            method.name == "getAll" -> values
            method.name == "contains" -> values.containsKey(args!![0])
            method.name.startsWith("get") -> values[args!![0]] ?: args.getOrNull(1)
            else -> null
        }
    } as SharedPreferences
    return Settings(object : ContextWrapper(base) {
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String, mode: Int) = prefs
    })
}

class DockPhoneMockups {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(
        screenWidth = 822, screenHeight = 3600, xdpi = 320, ydpi = 320, density = Density.XHIGH,
        orientation = ScreenOrientation.PORTRAIT, softButtons = false), theme = "android:Theme.Material.NoActionBar")
    @Test fun dockSettings() {
        val settings = previewSettings(paparazzi.context)
        paparazzi.snapshot(name = "dock-settings") { MaterialTheme(colorScheme = VietAutoPhoneColors) {
            Surface {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Thanh dock", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
                    DockSettings(settings, previewApps = demoApps)
                }
            }
        } }
    }
}

class DockCarMockups {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(
        screenWidth = 1280, screenHeight = 720, xdpi = 160, ydpi = 160, density = Density.MEDIUM,
        orientation = ScreenOrientation.LANDSCAPE, softButtons = false), theme = "android:Theme.Material.NoActionBar")
    @Composable private fun scene(config: DockConfig, holdOpen: Boolean = false, viewport: (IntSize) -> Unit = {}) {
        MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF8BB4FF))) {
            DockHost(config, demoApps, Modifier.fillMaxSize().background(Color(0xFF0C111B)), holdOpen = holdOpen, onPosition = { _, _ -> }, onAction = {}) { mod ->
                Row(mod.onSizeChanged(viewport).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1.4f).fillMaxHeight().background(Color(0xFF1D3342)), contentAlignment = Alignment.Center) {
                        Text("BẢN ĐỒ · Ô 1", color = Color(0xFFB8E4F1), style = MaterialTheme.typography.headlineLarge)
                    }
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF282644)), contentAlignment = Alignment.Center) {
                        Text("ÂM NHẠC · Ô 2", color = Color(0xFFD5CAFF), style = MaterialTheme.typography.headlineLarge)
                    }
                }
            }
        }
    }
    @Test fun bottomPills() { paparazzi.snapshot(name = "dock-bottom") { scene(demoDock) } }
    @Test fun leftGlass() { paparazzi.snapshot(name = "dock-left-glass") { scene(demoDock.copy(position = DockPosition.LEFT, background = DockBackground.GLASS, rounded = false)) } }
    @Test fun floating() { paparazzi.snapshot(name = "dock-floating") { scene(demoDock.copy(mode = DockMode.FLOATING)) } }
    @Test fun autoHideDoesNotResizeApplicationViewport() {
        val sizes = mutableListOf<IntSize>()
        paparazzi.gif("dock-auto-hide", 0, 7000, 2) { scene(demoDock.copy(mode = DockMode.AUTO_HIDE), viewport = { sizes += it }) }
        assertTrue(sizes.isNotEmpty())
        assertEquals(1, sizes.distinct().size)
        assertEquals(IntSize(1280, 720), sizes.first())
    }
    @Test fun editingKeepsAutoHideDockOpen() {
        paparazzi.gif("dock-editing-keeps-open", 0, 7000, 2) { scene(demoDock.copy(mode = DockMode.AUTO_HIDE), holdOpen = true) }
    }
}
