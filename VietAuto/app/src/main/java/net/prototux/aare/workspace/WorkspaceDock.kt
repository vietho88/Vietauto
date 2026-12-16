package net.prototux.aare.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.dock.layoutLabel
import net.prototux.aare.ui.car.carClickable

internal val WorkspacePreset.labelRes: Int
    get() = when (this) {
        WorkspacePreset.COMMUTE -> R.string.workspace_preset_commute
        WorkspacePreset.TRIP -> R.string.workspace_preset_trip
    }

/** In-place overlay: no new Android window and no removal of the virtual-display content. */
@Composable
internal fun WorkspaceLayoutOverlay(config: WorkspaceConfig, onSave: (WorkspaceConfig) -> Unit, onDismiss: () -> Unit, onResize: () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = .55f))
        .carClickable(RectangleShape, onClick = onDismiss), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 640.dp).padding(12.dp).clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).carClickable(RectangleShape) {}.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.dock_layout), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..4).forEach { count ->
                    val shape = RoundedCornerShape(12.dp)
                    Box(Modifier.weight(1f).height(52.dp).background(
                        if (config.panes == count) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh, shape)
                        .carClickable(shape) { onSave(config.copy(panes = count).normalized()) }, contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.workspace_count, count))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WorkspaceConfig.layoutsFor(config.panes).forEach { layout ->
                    val sample = config.copy(layout = layout)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkspaceGeometry(sample.tree(), Modifier.size(96.dp, 72.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh).border(if (config.effectiveLayout == layout) 2.dp else 0.dp,
                                MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)).carClickable(RoundedCornerShape(12.dp)) { onSave(sample) }
                            .padding(8.dp), gap = 4.dp) { _, mod ->
                            Box(mod.background(MaterialTheme.colorScheme.primary.copy(alpha = .55f), RoundedCornerShape(3.dp)))
                        }
                        Text(stringResource(layoutLabel(layout)), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).height(52.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
                    .carClickable(RoundedCornerShape(14.dp)) { onSave(config.resetSizes()) }, contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.workspace_reset_sizes))
                }
                Box(Modifier.weight(1f).height(52.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp))
                    .carClickable(RoundedCornerShape(14.dp), onClick = onResize), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.dock_resize))
                }
                Box(Modifier.weight(1f).height(52.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                    .carClickable(RoundedCornerShape(14.dp), onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.dash_layout_done), color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Text(stringResource(R.string.workspace_resize_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}
