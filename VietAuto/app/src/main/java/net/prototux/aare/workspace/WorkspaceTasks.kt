package net.prototux.aare.workspace

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import net.prototux.aare.ui.car.carClickable
import kotlin.math.roundToInt

@Composable
internal fun PaneActions(anchor: Offset, slot: Int, count: Int, expanded: Boolean, occupied: Boolean,
    dismiss: () -> Unit, change: () -> Unit, expand: () -> Unit, swap: (Int) -> Unit) {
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
            @Composable fun action(label: String, click: () -> Unit) {
                Text(label, color = colors.onSurface,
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
            }
        }
    }
}
