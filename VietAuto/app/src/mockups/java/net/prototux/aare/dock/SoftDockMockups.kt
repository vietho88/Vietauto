package net.prototux.aare.dock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import net.prototux.aare.workspace.*
import net.prototux.aare.ui.theme.CarTheme
import net.prototux.aare.ui.theme.LocalCarControlScale
import org.junit.Rule
import org.junit.Test

class SoftDockMockups {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(
        screenWidth = 1280, screenHeight = 720, xdpi = 160, ydpi = 160, density = Density.MEDIUM,
        orientation = ScreenOrientation.LANDSCAPE, softButtons = false), theme = "android:Theme.Material.NoActionBar")
    @Composable private fun scene(position: DockPosition) {
        CompositionLocalProvider(LocalInspectionMode provides true, LocalCarControlScale provides 1.5f) {
        CarTheme(night = true) {
            DockHost(DockConfig(position = position, musicWidget = true), emptyList(),
                Modifier.fillMaxSize().background(Color(0xFF0C111B)), onPosition = { _, _ -> }, onAction = {},
                music = { DockMusicWidget(it, position.vertical) {} }) { area ->
                WorkspaceGeometry(WorkspaceConfig(panes = 3, layout = "main_left").tree(), area.padding(6.dp),
                    gap = 12.dp, onResize = { _, _ -> }) { slot, mod ->
                    val shape = RoundedCornerShape(18.dp)
                    Box(mod.clip(shape).background(if (slot == 0) Color(0xFF1C2C37) else Color(0xFF202A34))
                        .border(1.dp, Color(0xFF8BB4FF).copy(alpha = .25f), shape), contentAlignment = Alignment.Center) {
                        Text(if (slot == 0) "BẢN ĐỒ · Ô 1" else "Chạm để chọn ứng dụng · Ô ${slot + 1}", color = Color(0xFFCCDCEB))
                    }
                }
            }
        }
        }
    }
    @Test fun roundedWorkspaceWithCompactMusicDock() { paparazzi.snapshot("soft-dock-bottom") { scene(DockPosition.BOTTOM) } }
    @Test fun roundedWorkspaceWithSideMusicDock() { paparazzi.snapshot("soft-dock-left") { scene(DockPosition.LEFT) } }
}
