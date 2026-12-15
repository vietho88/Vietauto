package net.prototux.aare.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.ui.car.CarAppEntry
import net.prototux.aare.ui.car.carClickable
import net.prototux.aare.ui.theme.LocalCarControlScale

/**
 * One parked-only row inside the app, not the vehicle's own bar. Layout editing replaces
 * the slot shortcuts in place so opening it never resizes the running displays.
 */
@Composable
internal fun WorkspaceDock(
    config: WorkspaceConfig,
    apps: List<CarAppEntry?>,
    editing: Boolean,
    onEdit: (Boolean) -> Unit,
    onCount: (Int) -> Unit,
    onReset: () -> Unit,
    onChoose: (Int) -> Unit,
    onPreset: (WorkspacePreset) -> Unit,
) {
    val height = 52.dp * LocalCarControlScale.current.coerceAtLeast(1f)
    Row(Modifier.fillMaxWidth().height(height).background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DockButton(
            stringResource(if (editing) R.string.dash_layout_done else R.string.dash_layout_tab_layout),
            Modifier.widthIn(min = 124.dp, max = 168.dp),
            icon = if (editing) Icons.Rounded.Check else Icons.Rounded.SpaceDashboard,
            accent = true,
        ) { onEdit(!editing) }
        // On a narrow screen only the secondary actions scroll; Bố cục / Xong stays reachable.
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            key(editing) {
                val presetWidth = 96.dp
                val slotSpace = maxWidth - (presetWidth + 4.dp) * WorkspacePreset.entries.size
                val cellWidth = ((slotSpace - 4.dp * (config.panes - 1)) / config.panes).coerceAtLeast(132.dp)
                Row(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                    if (editing) {
                        for (count in 1..4) {
                            DockButton(stringResource(R.string.workspace_count, count),
                                Modifier.widthIn(min = 76.dp).semantics { selected = config.panes == count },
                                accent = config.panes == count) { onCount(count) }
                        }
                        if (config.panes > 1) {
                            DockButton(stringResource(R.string.workspace_reset_sizes),
                                Modifier.widthIn(min = 156.dp), icon = Icons.Rounded.RestartAlt, onClick = onReset)
                        }
                    } else {
                        for (preset in WorkspacePreset.entries) {
                            DockButton(stringResource(preset.labelRes), Modifier.width(presetWidth)) {
                                onPreset(preset)
                            }
                        }
                        repeat(config.panes) { slot ->
                            val label = when (config.packages[slot]) {
                                WorkspaceConfig.DASHBOARD -> stringResource(R.string.workspace_dashboard)
                                else -> apps[slot]?.label ?: stringResource(R.string.workspace_empty)
                            }
                            DockButton(stringResource(R.string.workspace_slot_label, slot + 1, label),
                                Modifier.width(cellWidth), icon = Icons.Rounded.SwapHoriz,
                                actionLabel = stringResource(R.string.workspace_change_app)) { onChoose(slot) }
                        }
                    }
                }
            }
        }
    }
}

internal val WorkspacePreset.labelRes: Int
    get() = when (this) {
        WorkspacePreset.COMMUTE -> R.string.workspace_preset_commute
        WorkspacePreset.TRIP -> R.string.workspace_preset_trip
    }

@Composable
private fun DockButton(
    label: String,
    modifier: Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (accent) colors.onPrimaryContainer else colors.onSurface
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.fillMaxHeight().clip(shape)
        .background(if (accent) colors.primaryContainer else colors.surfaceContainerHigh)
        .carClickable(shape, onClick = onClick).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, actionLabel, Modifier.size(22.dp), tint = ink)
        Text(label, style = MaterialTheme.typography.labelMedium, color = ink,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
