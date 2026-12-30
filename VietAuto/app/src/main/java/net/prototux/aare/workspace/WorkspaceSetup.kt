package net.prototux.aare.workspace

import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.Settings

data class WorkspaceApp(val pkg: String, val label: String, val icon: android.graphics.Bitmap? = null)

/** Phone configuration: choose the layout, then assign allowed phone apps to numbered slots. */
@Composable
fun WorkspaceSetup(settings: Settings, apps: List<WorkspaceApp>, onSelectPackage: (String) -> Unit) {
    var config by remember { mutableStateOf(settings.workspace) }
    var allowed by remember { mutableStateOf(settings.standaloneAppPackages) }
    val presets = remember(settings) { mutableStateMapOf<WorkspacePreset, WorkspaceConfig?>().apply {
        WorkspacePreset.entries.forEach { put(it, settings.workspacePreset(it)) }
    } }
    var replacing by remember { mutableStateOf<WorkspacePreset?>(null) }
    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "vf6_workspace") {
                config = settings.workspace
                replacing = null
            }
            if (key == "standalone_app_pkgs") allowed = settings.standaloneAppPackages
            WorkspacePreset.entries.firstOrNull { it.key == key }?.let { presets[it] = settings.workspacePreset(it) }
        }
        settings.registerListener(listener)
        onDispose { settings.unregisterListener(listener) }
    }
    var confirmDashboard by remember { mutableStateOf(false) }
    val maps = "com.google.android.apps.maps"
    var choosing by remember { mutableStateOf<Int?>(null) }
    val choices = remember(apps) { apps.mapChoices(apps.any { it.pkg == maps }) }
    val selectable = listOf(WorkspaceApp(WorkspaceConfig.DASHBOARD, stringResource(R.string.workspace_dashboard))) + choices
    val installed = apps.mapTo(mutableSetOf()) { it.pkg }
    val canSave = config.available(allowed, installed)
    fun savePreset(slot: WorkspacePreset) {
        if (config == settings.workspace && config.available(settings.standaloneAppPackages, installed))
            settings.saveWorkspacePreset(slot, config)
        replacing = null
    }
    fun save(next: WorkspaceConfig) { config = next.normalized(); settings.workspace = config }
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.workspace_title), style = MaterialTheme.typography.titleMedium)
        if (maps in installed) OutlinedButton(onClick = { confirmDashboard = true }) {
            Text("Maps + Bảng lái")
        }
        if (confirmDashboard) AlertDialog(onDismissRequest = { confirmDashboard = false },
            title = { Text("Dùng Maps và Bảng lái?") },
            text = { Text("Cho phép Google Maps hiển thị trên xe và thay bố cục hiện tại bằng Maps bên trái (60%), Bảng lái và nhạc bên phải (40%). Các tổ hợp đã lưu vẫn giữ nguyên.") },
            confirmButton = { TextButton(onClick = {
                onSelectPackage(maps)
                save(config.copy(panes = 2, layout = "columns").select(0, maps)
                    .select(1, WorkspaceConfig.DASHBOARD).withRatio(.6f))
                confirmDashboard = false
            }) { Text("Áp dụng") } },
            dismissButton = { TextButton(onClick = { confirmDashboard = false }) { Text("Hủy") } })
        Text("Chọn Bảng lái và nhạc trong một ô. Chạm ảnh bìa để phóng to hoặc thu lại thẻ nhạc. Cấp quyền truy cập thông báo để nhận thông tin bài hát.", style = MaterialTheme.typography.bodySmall)
        Text("Khi xe đỗ, kéo tay nắm trên đầu ô sang ô khác để đổi chỗ. Chạm đúp tay nắm để phóng to hoặc thu lại. Chạm đúp đường chia để chia đều hai bên. Lưu bố cục có tên trong Dock → Thêm tổ hợp.", style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.workspace_setup_hint), style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..4).forEach { count ->
                FilterChip(selected = config.panes == count, onClick = { save(config.copy(panes = count)) },
                    label = { Text(stringResource(R.string.workspace_count, count)) })
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WorkspaceConfig.layoutsFor(config.panes).forEach { type ->
                val choice = config.copy(layout = type)
                val selected = choice.tree() == config.tree()
                WorkspaceGeometry(choice.tree(), Modifier.size(90.dp, 64.dp)
                    .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { save(choice) }.padding(8.dp), gap = 3.dp) { _, mod ->
                    Box(mod.background(MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.8f else 0.3f), RoundedCornerShape(3.dp)))
                }
            }
        }
        Text(stringResource(R.string.workspace_resize_hint), style = MaterialTheme.typography.bodySmall)
        WorkspaceGeometry(config.tree(), Modifier.fillMaxWidth().height(240.dp),
            onResize = { path, weights -> save(config.resize(path, weights)) }) { slot, mod ->
            val label = selectable.firstOrNull { it.pkg == config.packages[slot] }?.label
                ?: stringResource(R.string.workspace_tap_choose)
            Box(mod.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                .clickable { choosing = slot }.padding(8.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text(stringResource(R.string.workspace_slot_label, slot + 1, label), style = MaterialTheme.typography.labelMedium)
            }
        }
        TextButton(onClick = { save(config.resetSizes()) }) { Text(stringResource(R.string.workspace_reset_sizes)) }
        if (config.panes == 2 || (config.panes == 3 && config.layout !in listOf("columns", "rows"))) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceConfig.RATIOS.forEach { ratio ->
                    FilterChip(selected = config.ratio == ratio && config.splitKey("root") !in config.splitWeights,
                        onClick = { save(config.withRatio(ratio)) },
                        label = { Text("${(ratio * 100).toInt()}/${100 - (ratio * 100).toInt()}") })
                }
            }
        }
        repeat(config.panes) { slot ->
            val label = selectable.firstOrNull { it.pkg == config.packages[slot] }?.label
                ?: stringResource(R.string.workspace_choose_app)
            OutlinedButton(onClick = { choosing = slot }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.workspace_slot_label, slot + 1, label))
            }
        }
        HorizontalDivider()
        Text(stringResource(R.string.workspace_preset_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.workspace_preset_hint), style = MaterialTheme.typography.bodySmall)
        if (!canSave && config.packages.take(config.panes).any { it != null }) {
            Text(stringResource(R.string.workspace_preset_unavailable), style = MaterialTheme.typography.bodySmall)
        }
        for (slot in WorkspacePreset.entries) {
            val preset = presets[slot]
            val empty = stringResource(R.string.workspace_empty)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (preset != null) {
                    WorkspaceGeometry(preset.tree(), Modifier.size(64.dp, 44.dp), gap = 2.dp) { i, mod ->
                        Box(mod.background(if (preset.packages[i] == null) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp)))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(slot.labelRes), style = MaterialTheme.typography.labelLarge)
                    Text(preset?.packages?.take(preset.panes)?.joinToString(" · ") { pkg ->
                        selectable.firstOrNull { it.pkg == pkg }?.label ?: pkg ?: empty
                    } ?: stringResource(R.string.workspace_preset_unset), style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(enabled = canSave, onClick = {
                    if (preset == null) savePreset(slot) else replacing = slot
                }) {
                    Text(stringResource(if (preset == null) R.string.workspace_preset_save else R.string.workspace_preset_replace))
                }
            }
        }
    }
    replacing?.let { slot ->
        AlertDialog(onDismissRequest = { replacing = null },
            title = { Text(stringResource(R.string.workspace_preset_confirm, stringResource(slot.labelRes))) },
            confirmButton = { TextButton(enabled = canSave, onClick = { savePreset(slot) }) {
                Text(stringResource(R.string.workspace_preset_replace))
            } },
            dismissButton = { TextButton(onClick = { replacing = null }) { Text(stringResource(android.R.string.cancel)) } })
    }
    choosing?.let { slot -> WorkspaceAppPicker(slot, choices, onPick = { pkg ->
        if (pkg != null && !WorkspaceConfig.builtIn(pkg)) onSelectPackage(pkg)
        save(config.select(slot, pkg)); choosing = null
    }, onDismiss = { choosing = null }) }
}
