package net.prototux.aare.dock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.workspace.WorkspaceApp

internal val DockPosition.labelRes get() = when (this) {
    DockPosition.BOTTOM -> R.string.dock_bottom; DockPosition.TOP -> R.string.dock_top
    DockPosition.LEFT -> R.string.dock_left; DockPosition.RIGHT -> R.string.dock_right
}
internal val DockSize.labelRes get() = when (this) {
    DockSize.SMALL -> R.string.dock_small; DockSize.MEDIUM -> R.string.dock_medium
    DockSize.LARGE -> R.string.dock_large; DockSize.EXTRA_LARGE -> R.string.dock_extra_large
}
internal val DockBackground.labelRes get() = when (this) {
    DockBackground.SOLID -> R.string.dock_solid; DockBackground.GLASS -> R.string.dock_glass
    DockBackground.TRANSPARENT -> R.string.dock_transparent
}
internal val DockKind.labelRes get() = when (this) {
    DockKind.BACK -> R.string.dock_back; DockKind.APPS -> R.string.dock_apps
    DockKind.RUNNING -> R.string.dock_running
    DockKind.LAYOUT -> R.string.dock_layout; DockKind.HOME -> R.string.dock_home
    DockKind.COMMUTE -> R.string.workspace_preset_commute; DockKind.TRIP -> R.string.workspace_preset_trip
    DockKind.APP -> R.string.dock_add_app; DockKind.PRESET -> R.string.dock_combo_title
    DockKind.AMOLED -> R.string.dock_amoled
    DockKind.CLOCK -> R.string.dock_clock
    DockKind.DIVIDER -> R.string.dock_divider
}
internal val DockKind.icon: ImageVector get() = when (this) {
    DockKind.RUNNING -> Icons.Rounded.FilterNone
    DockKind.BACK -> Icons.AutoMirrored.Rounded.ArrowBack
    DockKind.APPS, DockKind.APP -> Icons.Rounded.Apps
    DockKind.LAYOUT -> Icons.Rounded.SpaceDashboard
    DockKind.HOME -> Icons.Rounded.Home
    DockKind.COMMUTE -> Icons.Rounded.DirectionsCar
    DockKind.TRIP -> Icons.Rounded.Route
    DockKind.PRESET -> Icons.Rounded.ViewQuilt
    DockKind.AMOLED -> Icons.Rounded.NightsStay
    DockKind.CLOCK -> Icons.Rounded.Schedule
    DockKind.DIVIDER -> Icons.Rounded.DragHandle
}
internal fun layoutLabel(layout: String) = when (layout) {
    "rows" -> R.string.dock_rows; "grid" -> R.string.dock_grid
    "main_left" -> R.string.dock_main_left; "main_right" -> R.string.dock_main_right
    "main_top" -> R.string.dock_main_top; "main_bottom" -> R.string.dock_main_bottom
    else -> R.string.dock_columns
}

@Composable
internal fun entryLabel(entry: DockEntry, apps: List<WorkspaceApp>): String = when (entry.kind) {
    DockKind.APP -> apps.firstOrNull { it.pkg == entry.pkg }?.label ?: entry.title.ifBlank { entry.pkg?.substringAfterLast('.') ?: "" }
    DockKind.PRESET -> entry.title.ifBlank { stringResource(R.string.dock_combo_default) }
    else -> stringResource(entry.kind.labelRes)
}

@Composable
internal fun DockEntryIcon(entry: DockEntry, apps: List<WorkspaceApp>, size: Dp, modifier: Modifier = Modifier) {
    val packages = if (entry.kind == DockKind.PRESET) entry.snapshot?.packages?.filterNotNull().orEmpty() else listOfNotNull(entry.pkg)
    val bitmaps = packages.mapNotNull { pkg -> apps.firstOrNull { it.pkg == pkg }?.icon }.take(2)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (bitmaps.isEmpty() && entry.kind == DockKind.APP) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(size * .23f)), contentAlignment = Alignment.Center) {
                Text(entryLabel(entry, apps).take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
        else if (bitmaps.isEmpty()) Icon(entry.kind.icon, null, Modifier.size(size * .8f), tint = MaterialTheme.colorScheme.onSurface)
        else if (bitmaps.size == 1) Image(bitmaps[0].asImageBitmap(), null, Modifier.fillMaxSize().clip(RoundedCornerShape(size * .23f)))
        else {
            Image(bitmaps[1].asImageBitmap(), null, Modifier.size(size * .72f).align(Alignment.BottomEnd).clip(RoundedCornerShape(8.dp)))
            Image(bitmaps[0].asImageBitmap(), null, Modifier.size(size * .72f).align(Alignment.TopStart).clip(RoundedCornerShape(8.dp)))
        }
    }
}
