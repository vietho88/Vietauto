package net.prototux.aare.workspace

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.launch.StandaloneDisplay
import net.prototux.aare.launch.standaloneDisplay
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.ui.car.CarAppKind
import net.prototux.aare.ui.car.StandaloneAppScreen
import net.prototux.aare.ui.car.onTouched
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Independent virtual display and Shizuku helper for each selected package; no phone mirroring. */
@Composable
fun WorkspaceScreen(runtime: CarRuntime, modifier: Modifier) {
    val settings = runtime.settings
    val context = LocalContext.current
    var config by remember { mutableStateOf(settings.workspace) }
    var focusedPackage by remember { mutableStateOf<String?>(null) }
    var choosing by remember { mutableStateOf<Int?>(null) }
    var catalogGeneration by remember { mutableIntStateOf(0) }
    val catalog by produceState<Result<List<WorkspaceApp>>?>(null, choosing != null, catalogGeneration) {
        if (choosing == null) { value = null; return@produceState }
        value = null
        value = withContext(Dispatchers.IO) { runCatching { queryWorkspaceApps(context.applicationContext) } }
    }
    val activePackage by rememberUpdatedState(focusedPackage)
    LaunchedEffect(config) {
        if (focusedPackage == null || focusedPackage !in config.packages.take(config.panes)) focusedPackage = config.packages.take(config.panes).firstOrNull { it != null }
    }
    DisposableEffect(settings, runtime) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "vf6_workspace") config = settings.workspace
        }
        val back: () -> Boolean = { activePackage?.let { runtime.dispatchWorkspaceBack(it) } ?: false }
        settings.registerListener(listener)
        runtime.registerScreenBack(CarRuntime.WORKSPACE_ID, back)
        onDispose {
            settings.unregisterListener(listener)
            runtime.unregisterScreenBack(CarRuntime.WORKSPACE_ID, back)
        }
    }
    if (!settings.standaloneApps || !Privileged.now(context).appLauncher) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.workspace_need_setup), Modifier.padding(24.dp))
        }
        return
    }
    fun save(next: WorkspaceConfig) { config = next.normalized(); settings.workspace = config }
    Column(modifier.background(MaterialTheme.colorScheme.background).padding(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.workspace_title), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            // Configuration controls are available when parked, like the phone app chooser.
            if (!runtime.ui.drivingRestricted) (1..4).forEach { count ->
                TextButton(onClick = { save(config.copy(panes = count)) }) {
                    Text(if (config.panes == count) "[$count]" else "$count")
                }
            }
        }
        if (!runtime.ui.drivingRestricted) TextButton(onClick = { save(config.resetSizes()) }) {
            Text(stringResource(R.string.workspace_reset_sizes))
        }
        val pane: @Composable (Int, Modifier) -> Unit = { slot, paneModifier ->
            val pkg = config.packages[slot]
            val touchedPackage by rememberUpdatedState(pkg)
            val dashboard = pkg == WorkspaceConfig.DASHBOARD
            val app = runtime.ui.apps.firstOrNull { it.kind == CarAppKind.STANDALONE && it.packageName == pkg }
            val shape = RoundedCornerShape(18.dp)
            Column(paneModifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .onTouched { focusedPackage = touchedPackage }) {
                if (!runtime.ui.drivingRestricted) Row(Modifier.fillMaxWidth().clickable { choosing = slot }, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.workspace_slot_label, slot + 1, if (dashboard) stringResource(R.string.workspace_dashboard) else app?.label ?: stringResource(R.string.workspace_empty)),
                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f).padding(start = 12.dp))
                    TextButton(onClick = { choosing = slot }) { Text(stringResource(R.string.workspace_change_app)) }
                } else Text(if (dashboard) stringResource(R.string.workspace_dashboard) else app?.label ?: stringResource(R.string.workspace_empty), style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                if (dashboard) VehicleDashboard(runtime, Modifier.weight(1f).fillMaxWidth())
                else if (app == null) Box(Modifier.weight(1f).fillMaxWidth()
                    .clickable(enabled = !runtime.ui.drivingRestricted) { choosing = slot }, contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.workspace_tap_choose), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                } else key(app.packageName) {
                    // A layout change may dispose and recreate a pane before its old helper has
                    // finished releasing. Distinct Shizuku tags keep that late release from
                    // removing the replacement pane's service.
                    val helperKey = remember(app.packageName) { "workspace:${app.packageName}:${java.util.UUID.randomUUID()}" }
                    val shown = standaloneDisplay(settings.standaloneDrivingRules[app.packageName], runtime.ui.drivingRestricted, app.isNavigation)
                    StandaloneAppScreen(runtime, shown != StandaloneDisplay.SHOWN, app.packageName,
                        Modifier.weight(1f).fillMaxWidth(), audioOnly = shown == StandaloneDisplay.AUDIO_ONLY,
                        appId = "workspace:${app.packageName}", helperKey = helperKey)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val resize: ((String, List<Float>) -> Unit)? = if (runtime.ui.drivingRestricted) null
                else { path, weights -> save(config.resize(path, weights)) }
            WorkspaceGeometry(config.tree(), Modifier.fillMaxSize(), onResize = resize, pane = pane)
        }
    }
    // The picker goes away immediately when the head unit reports movement.
    if (!runtime.ui.drivingRestricted) choosing?.let { slot ->
        WorkspaceAppPicker(slot, catalog?.getOrNull().orEmpty(), onPick = { pkg ->
            if (pkg != null && pkg != WorkspaceConfig.DASHBOARD) {
                settings.standaloneAppPackages = settings.standaloneAppPackages + pkg
            }
            focusedPackage = pkg
            save(config.select(slot, pkg)); choosing = null
        }, onDismiss = { choosing = null }, loading = catalog == null, error = catalog?.isFailure == true,
            retry = { catalogGeneration++ })
    }
    LaunchedEffect(runtime.ui.drivingRestricted) { if (runtime.ui.drivingRestricted) choosing = null }
}
