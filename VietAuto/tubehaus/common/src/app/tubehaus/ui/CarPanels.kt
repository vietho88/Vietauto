package app.tubehaus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

// Presentation owns the only Android window that receives head-unit touch events.
internal class CarPanels {
    class Panel(val close: () -> Unit, val body: @Composable () -> Unit)
    val entries = mutableStateListOf<Panel>()
    fun back(): Boolean {
        val top = entries.lastOrNull() ?: return false
        top.close()
        return true
    }
}

private val LocalPanels = staticCompositionLocalOf<CarPanels> { error("Missing car panel host") }

@Composable
internal fun PanelHost(panels: CarPanels, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPanels provides panels) {
        Box(Modifier.fillMaxSize()) {
            content()
            for (panel in panels.entries) key(panel) { panel.body() }
        }
    }
}

@Composable
internal fun CarDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    val panels = LocalPanels.current
    val latest by rememberUpdatedState(content)
    val dismiss by rememberUpdatedState(onDismissRequest)
    val locals = currentCompositionLocalContext
    DisposableEffect(panels) {
        val panel = CarPanels.Panel({ dismiss() }) {
            CompositionLocalProvider(locals) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .62f)).clickable { dismiss() })
                    latest()
                }
            }
        }
        panels.entries.add(panel)
        onDispose { panels.entries.remove(panel) }
    }
}

@Composable
internal fun CarAlert(onDismissRequest: () -> Unit, confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null, icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null, text: (@Composable () -> Unit)? = null) {
    CarDialog(onDismissRequest) {
        Surface(Modifier.widthIn(max = 500.dp).fillMaxWidth().padding(16.dp), shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                icon?.invoke()
                if (title != null) ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
                if (text != null) Box(Modifier.weight(1f, fill = false)) { text() }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

@Composable
internal fun CarMenu(expanded: Boolean, onDismissRequest: () -> Unit,
    offset: DpOffset = DpOffset.Zero, containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit) {
    if (expanded) CarDialog(onDismissRequest) {
        Surface(Modifier.widthIn(max = 360.dp).padding(12.dp).offset(offset.x, offset.y),
            shape = MaterialTheme.shapes.large, color = containerColor) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp), content = content)
        }
    }
}

@Composable
internal fun CarSheet(onDismissRequest: () -> Unit, sheetState: SheetState, containerColor: Color,
    shape: Shape, scrimColor: Color, dragHandle: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    CarDialog(onDismissRequest) {
        Surface(Modifier.widthIn(max = 700.dp).fillMaxWidth().padding(12.dp), shape = shape, color = containerColor) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                dragHandle()
                content()
            }
        }
    }
}
