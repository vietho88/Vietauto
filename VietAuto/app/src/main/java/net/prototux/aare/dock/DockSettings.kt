package net.prototux.aare.dock

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.prototux.aare.R
import net.prototux.aare.Settings
import net.prototux.aare.workspace.*

@Composable
fun DockSettings(settings: Settings, previewApps: List<WorkspaceApp>? = null) {
    var config by remember(settings) { mutableStateOf(settings.dock) }
    val latest by rememberUpdatedState(config)
    val context = androidx.compose.ui.platform.LocalContext.current
    val catalog by produceState<Result<List<WorkspaceApp>>?>(null) {
        value = previewApps?.let { Result.success(it) } ?: withContext(Dispatchers.IO) { runCatching { queryWorkspaceApps(context.applicationContext) } }
    }
    val apps = catalog?.getOrNull().orEmpty()
    var restore by remember { mutableStateOf(false) }
    var addAction by remember { mutableStateOf(false) }
    var addApp by remember { mutableStateOf(false) }
    var combo by remember { mutableStateOf<DockEntry?>(null) }
    var dragging by remember { mutableStateOf<String?>(null) }
    fun save(c: DockConfig) { config = c.normalized(); settings.dock = config }
    fun append(e: DockEntry) {
        val c = latest
        if (c.entries.size < 33) save(c.copy(entries = c.entries + e))
    }
    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == DockConfig.KEY) config = settings.dock }
        settings.registerListener(listener)
        onDispose { settings.unregisterListener(listener) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DockCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dock_preview), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.dock_preview_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.TouchApp, null, tint = MaterialTheme.colorScheme.primary)
            }
            Box(Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = .6f), MaterialTheme.colorScheme.background)))) {
                DockHost(config, apps, Modifier.fillMaxSize(), onPosition = { x, y -> save(latest.copy(floatX = x, floatY = y)) }, onAction = {}, music = { DockMusicWidget(it, config.position.vertical) { } }) { mod ->
                    WorkspaceGeometry(settings.workspace.tree(), mod.padding(8.dp), gap = 5.dp) { slot, pane ->
                        Box(pane.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .75f)), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(if (slot == 0) Icons.Rounded.Navigation else Icons.Rounded.MusicNote, null,
                                    Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(R.string.workspace_slot_label, slot + 1,
                                    apps.firstOrNull { it.pkg == settings.workspace.packages[slot] }?.label ?: stringResource(R.string.workspace_empty)),
                                    style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        DockCard {
            DockToggle(R.string.dock_enabled, config.enabled, onChange = { save(config.copy(enabled = it)) })
            Text("Chạm đồng hồ trên Dock để đổi độ sáng vùng ứng dụng theo ba mức. Dock ngang hiển thị cả pin và nhiệt độ pin điện thoại.", style = MaterialTheme.typography.bodySmall)
            DockToggle(R.string.dock_music_widget, config.musicWidget, R.string.dock_music_widget_hint) { save(config.copy(musicWidget = it)) }
            DockChoice(stringResource(R.string.dock_position), DockPosition.entries, config.position, { it.labelRes }) { save(config.copy(position = it)) }
            DockChoice(stringResource(R.string.dock_size), DockSize.entries, config.size, { it.labelRes }) { save(config.copy(size = it)) }
            DockChoice(stringResource(R.string.dock_background), DockBackground.entries, config.background, { it.labelRes }) { save(config.copy(background = it)) }
            DockToggle(R.string.dock_rounded, config.rounded, R.string.dock_rounded_hint) { save(config.copy(rounded = it)) }
            DockToggle(R.string.dock_centered, config.centered) { save(config.copy(centered = it)) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
            DockToggle(R.string.dock_autohide, config.mode == DockMode.AUTO_HIDE, R.string.dock_autohide_hint) {
                save(config.copy(mode = if (it) DockMode.AUTO_HIDE else DockMode.PINNED))
            }
            DockToggle(R.string.dock_floating, config.mode == DockMode.FLOATING, R.string.dock_floating_hint) {
                save(config.copy(mode = if (it) DockMode.FLOATING else DockMode.PINNED))
            }
        }
        DockCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.dock_components), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { restore = true }) { Text(stringResource(R.string.dock_restore)) }
            }
            Text(stringResource(R.string.dock_components_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            config.entries.forEach { entry -> key(entry.id) {
                val label = entryLabel(entry, apps)
                val divider = entry.kind == DockKind.DIVIDER
                var rowHeight by remember { mutableIntStateOf(90) }
                val currentHeight by rememberUpdatedState(rowHeight)
                val up = stringResource(R.string.dock_move_up)
                val down = stringResource(R.string.dock_move_down)
                val handle = stringResource(R.string.dock_drag)
                Row(Modifier.fillMaxWidth().onSizeChanged { rowHeight = it.height }
                    .zIndex(if (dragging == entry.id) 1f else 0f).clip(RoundedCornerShape(20.dp))
                    .background(if (divider || dragging == entry.id) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .65f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .then(if (divider || dragging == entry.id) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .65f), RoundedCornerShape(20.dp)) else Modifier)
                    .semantics { customActions = listOf(
                        CustomAccessibilityAction(up) { save(latest.move(entry.id, -1)); true },
                        CustomAccessibilityAction(down) { save(latest.move(entry.id, 1)); true }) }
                    .padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(42.dp).height(56.dp).semantics { contentDescription = handle }
                        .pointerInput(entry.id) {
                            var dy = 0f
                            detectDragGesturesAfterLongPress(onDragStart = { dragging = entry.id; dy = 0f },
                                onDragEnd = { dragging = null }, onDragCancel = { dragging = null }) { change, delta ->
                                change.consume(); dy += delta.y
                                val step = currentHeight.coerceAtLeast(1).toFloat()
                                if (dy >= step * .6f) { save(latest.move(entry.id, 1)); dy = 0f }
                                else if (dy <= -step * .6f) { save(latest.move(entry.id, -1)); dy = 0f }
                            }
                        }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragIndicator, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (divider) {
                        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        Box(Modifier.width(52.dp).height(2.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .6f)))
                        Spacer(Modifier.width(14.dp))
                    } else {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.background.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                            DockEntryIcon(entry, apps, 34.dp)
                        }
                        Column(Modifier.weight(1f).then(if (entry.kind == DockKind.PRESET) Modifier.clickable { combo = entry } else Modifier).padding(horizontal = 10.dp)) {
                            Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            entry.snapshot?.let { Text(stringResource(R.string.dock_combo_count, it.panes, stringResource(layoutLabel(it.effectiveLayout))),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        IconButton(onClick = { save(config.crossDivider(entry.id)) }) {
                            Icon(Icons.Rounded.SwapVert, stringResource(R.string.dock_group_move))
                        }
                        IconButton(onClick = { save(config.remove(entry.id)) }) { Icon(Icons.Rounded.Close, stringResource(R.string.dock_remove, label)) }
                    }
                }
            } }
            val full = config.entries.size >= 33
            if (full) Text(stringResource(R.string.dock_full), style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !full, onClick = { addAction = true }) { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.dock_add_action)) }
                OutlinedButton(enabled = !full, onClick = { addApp = true }) { Text(stringResource(R.string.dock_add_app)) }
                FilledTonalButton(enabled = !full, onClick = { combo = DockEntry(kind = DockKind.PRESET, snapshot = settings.workspace.snapshot()) }) { Text(stringResource(R.string.dock_add_combo)) }
            }
            Text(stringResource(R.string.dock_target_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (restore) AlertDialog(onDismissRequest = { restore = false }, title = { Text(stringResource(R.string.dock_restore_title)) },
        text = { Text(stringResource(R.string.dock_restore_body)) }, confirmButton = { TextButton(onClick = { save(DockConfig()); restore = false }) { Text(stringResource(R.string.dock_restore)) } },
        dismissButton = { TextButton(onClick = { restore = false }) { Text(stringResource(R.string.common_cancel)) } })
    if (addAction) AlertDialog(onDismissRequest = { addAction = false }, title = { Text(stringResource(R.string.dock_add_action)) }, text = {
        Column { listOf(DockKind.BACK, DockKind.APPS, DockKind.RUNNING, DockKind.LAYOUT, DockKind.HOME, DockKind.COMMUTE, DockKind.TRIP, DockKind.AMOLED, DockKind.CLOCK).forEach { kind ->
            TextButton(enabled = config.entries.none { it.kind == kind }, onClick = { append(DockEntry(kind = kind)); addAction = false }, modifier = Modifier.fillMaxWidth()) {
                Icon(kind.icon, null); Spacer(Modifier.width(12.dp)); Text(stringResource(kind.labelRes))
            }
        } }
    }, confirmButton = { TextButton(onClick = { addAction = false }) { Text(stringResource(R.string.common_close)) } })
    if (addApp) DockAppPicker(apps.filter { app -> config.entries.none { it.kind == DockKind.APP && it.pkg == app.pkg } }, catalog == null,
        catalog?.isFailure == true, onDismiss = { addApp = false }, onPick = { app ->
            append(DockEntry(kind = DockKind.APP, pkg = app.pkg, title = app.label)); addApp = false
        })
    combo?.let { entry -> DockComboEditor(entry, apps, onDismiss = { combo = null }, onSave = { saved ->
        // This explicit phone selection may add packages. Importing dock JSON never grants them.
        val selected = saved.snapshot!!.packages.filterNotNull().filter(DockConfig::validPackage).toSet()
        settings.standaloneAppPackages = settings.standaloneAppPackages + selected
        if (config.entries.any { it.id == saved.id }) save(config.copy(entries = config.entries.map { if (it.id == saved.id) saved else it })) else append(saved)
        combo = null
    }) }
}

@Composable
private fun DockCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp), content = content)
    }
}

@Composable
private fun DockToggle(title: Int, checked: Boolean, description: Int? = null, onChange: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked, onCheckedChange = onChange)
        }
        description?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
internal fun <T> DockChoice(title: String, values: List<T>, selected: T, label: (T) -> Int, onPick: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            values.forEach { value ->
                val active = value == selected
                Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (active) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onPick(value) }.padding(horizontal = 3.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(label(value)), style = MaterialTheme.typography.labelLarge,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun DockAppPicker(apps: List<WorkspaceApp>, loading: Boolean = false, error: Boolean = false,
    onDismiss: () -> Unit, onPick: (WorkspaceApp) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = apps.filter { it.label.contains(query.trim(), true) || it.pkg.contains(query.trim(), true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.dock_add_app)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(query, { query = it }, label = { Text(stringResource(R.string.workspace_search_apps)) }, singleLine = true)
            LazyColumn(Modifier.heightIn(max = 350.dp)) {
                if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (error) item { Text(stringResource(R.string.workspace_apps_error)) }
                else if (filtered.isEmpty() && !loading) item { Text(stringResource(R.string.dock_no_apps)) }
                items(filtered, key = { it.pkg }) { app ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(app) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        DockEntryIcon(DockEntry(kind = DockKind.APP, pkg = app.pkg), apps, 34.dp)
                        Spacer(Modifier.width(12.dp)); Text(app.label)
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } })
}

@Composable
private fun DockComboEditor(entry: DockEntry, apps: List<WorkspaceApp>, onDismiss: () -> Unit, onSave: (DockEntry) -> Unit) {
    var config by remember(entry.id) { mutableStateOf(entry.snapshot ?: WorkspaceConfig()) }
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var choosing by remember { mutableStateOf<Int?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.dock_combo_title)) }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(stringResource(R.string.dock_combo_hint), style = MaterialTheme.typography.bodySmall) }
            item { OutlinedTextField(title, { title = it.take(60) }, label = { Text(stringResource(R.string.dock_combo_name)) }, singleLine = true) }
            item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (1..4).forEach { count ->
                FilterChip(config.panes == count, onClick = { config = config.copy(panes = count).normalized() }, label = { Text(stringResource(R.string.workspace_count, count)) })
            } } }
            item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceConfig.layoutsFor(config.panes).forEach { layout ->
                    val sample = config.copy(layout = layout)
                    WorkspaceGeometry(sample.tree(), Modifier.size(72.dp, 54.dp).clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh).border(if (config.effectiveLayout == layout) 2.dp else 0.dp,
                            MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)).clickable { config = sample }.padding(6.dp), gap = 3.dp) { _, mod ->
                        Box(mod.background(MaterialTheme.colorScheme.primary.copy(alpha = .5f), RoundedCornerShape(3.dp)))
                    }
                }
            } }
            item { WorkspaceGeometry(config.tree(), Modifier.fillMaxWidth().height(165.dp), onResize = { path, weights -> config = config.resize(path, weights) }) { slot, mod ->
                Box(mod.padding(3.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { choosing = slot }.padding(6.dp), contentAlignment = Alignment.Center) {
                    Text(apps.firstOrNull { it.pkg == config.packages[slot] }?.label ?: stringResource(R.string.workspace_tap_choose),
                        style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            } }
        }
    }, confirmButton = {
        val selected = config.packages.take(config.panes)
        TextButton(enabled = selected.all { it != null && (it == WorkspaceConfig.DASHBOARD || apps.any { a -> a.pkg == it }) }, onClick = {
            val autoTitle = selected.mapNotNull { pkg -> apps.firstOrNull { it.pkg == pkg }?.label }.joinToString(" + ")
            onSave(entry.copy(title = title.trim().ifBlank { autoTitle }, snapshot = config.snapshot()))
        }) { Text(stringResource(R.string.dock_combo_save)) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } })
    choosing?.let { slot -> DockAppPicker(apps, onDismiss = { choosing = null }, onPick = { config = config.select(slot, it.pkg); choosing = null }) }
}
