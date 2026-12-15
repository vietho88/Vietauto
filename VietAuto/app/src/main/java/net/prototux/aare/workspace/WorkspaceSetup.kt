package net.prototux.aare.workspace

import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
fun WorkspaceSetup(settings: Settings, apps: List<WorkspaceApp>, onSelectPackage: (String) -> Boolean) {
    var config by remember { mutableStateOf(settings.workspace) }
    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "vf6_workspace") config = settings.workspace
        }
        settings.registerListener(listener)
        onDispose { settings.unregisterListener(listener) }
    }
    var choosing by remember { mutableStateOf<Int?>(null) }
    val selectable = listOf(
        WorkspaceApp(WorkspaceConfig.DASHBOARD, stringResource(R.string.workspace_dashboard)),
        WorkspaceApp(WorkspaceConfig.GUIDANCE, stringResource(R.string.workspace_guidance)),
    ) + apps

    @Composable fun labelFor(pkg: String?): String = selectable.firstOrNull { it.pkg == pkg }?.label
        ?: stringResource(if (WorkspaceConfig.isPhoneApp(pkg)) R.string.workspace_phone_app_unavailable else R.string.workspace_tap_choose)
    fun save(next: WorkspaceConfig) { config = next.normalized(); settings.workspace = config }
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.workspace_title), style = MaterialTheme.typography.titleMedium)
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
            val label = labelFor(config.packages[slot])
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
            val label = labelFor(config.packages[slot])
            OutlinedButton(onClick = { choosing = slot }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.workspace_slot_label, slot + 1, label))
            }
        }
    }
    choosing?.let { slot -> WorkspaceAppPicker(slot, apps, onPick = { pkg ->
        // A built-in can be selected even with no phone-launcher permission. A stale dialog must
        // never add a phone app that is no longer in the current authorized catalogue.
        val allowed = pkg == null || WorkspaceConfig.isBuiltIn(pkg) || apps.any { it.pkg == pkg }
        if (allowed && (pkg == null || WorkspaceConfig.isBuiltIn(pkg) || onSelectPackage(pkg))) {
            save(config.select(slot, pkg))
        }
        choosing = null
    }, onDismiss = { choosing = null }) }
}
