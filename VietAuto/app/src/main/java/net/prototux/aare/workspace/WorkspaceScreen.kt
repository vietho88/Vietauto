package net.prototux.aare.workspace

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.prototux.aare.R
import net.prototux.aare.diagnostics.SupportEvent
import net.prototux.aare.diagnostics.SupportLog
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.launch.LaunchPhase
import net.prototux.aare.launch.StandaloneDisplay
import net.prototux.aare.launch.standaloneDisplay
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.ui.car.CarAppEntry
import net.prototux.aare.ui.car.CarAppKind
import net.prototux.aare.ui.car.StandaloneAppScreen
import net.prototux.aare.ui.car.carClickable
import net.prototux.aare.ui.car.onTouched
import net.prototux.aare.ui.theme.LocalCarControlScale

/** Independent virtual display and Shizuku helper for each selected package; no phone mirroring. */
@Composable
fun WorkspaceScreen(runtime: CarRuntime, modifier: Modifier) {
    val settings = runtime.settings
    val context = LocalContext.current
    var config by remember { mutableStateOf(settings.workspace) }
    var paneKeys by remember { mutableStateOf(List(4) { "slot$it" }) }
    var pending by remember { mutableStateOf<WorkspaceSwitch?>(null) }
    // Hold just the chosen metadata until CarRuntime's asynchronous allow-list refresh.
    // A provisional entry is parked-only, never classified as a navigation app.
    val provisional = remember { mutableStateMapOf<String, CarAppEntry>() }
    var focusedPackage by remember { mutableStateOf<String?>(null) }
    var choosing by remember { mutableStateOf<Int?>(null) }
    var editing by remember { mutableStateOf(false) }
    val restricted = runtime.ui.drivingRestricted
    val ready = settings.standaloneApps && Privileged.now(context).appLauncher
    val canEdit = ready && !restricted
    val pickerSlot = choosing?.takeIf { canEdit && it in 0 until config.panes }
    var catalogGeneration by remember { mutableIntStateOf(0) }
    val catalog by produceState<Result<List<WorkspaceApp>>?>(null, pickerSlot, catalogGeneration) {
        value = null
        if (pickerSlot == null) return@produceState
        val result = withContext(Dispatchers.IO) { runCatching { queryWorkspaceApps(context.applicationContext) } }
        result.exceptionOrNull()?.let { SupportLog.record(SupportEvent.SWITCH_FAILED, it) }
        value = result
    }
    fun dismissPicker() {
        if (choosing != null) SupportLog.record(SupportEvent.SWITCH_CANCELLED)
        choosing = null
    }
    fun cancelLaunch() {
        pending?.target?.let { provisional.remove(it) }
        if (pending != null) SupportLog.record(SupportEvent.SWITCH_CANCELLED)
        pending = null
    }
    fun openPicker(slot: Int) {
        if (runtime.ui.drivingRestricted || !ready || choosing != null || slot !in 0 until config.panes) return
        cancelLaunch()
        editing = false
        choosing = slot
        SupportLog.record(SupportEvent.PICKER_OPENED)
    }
    LaunchedEffect(canEdit, config.panes) {
        if (!canEdit) editing = false
        if (pickerSlot == null) dismissPicker()
    }
    LaunchedEffect(config) {
        if (focusedPackage == null || focusedPackage !in config.packages.take(config.panes)) focusedPackage = config.packages.take(config.panes).firstOrNull { it != null }
    }
    DisposableEffect(settings, runtime) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "vf6_workspace") config = settings.workspace
            if (key == "standalone_app_pkgs") {
                val allowed = settings.standaloneAppPackages
                provisional.keys.toList().filterNot(allowed::contains).forEach { provisional.remove(it) }
                if (pending?.target?.let { it !in allowed } == true) cancelLaunch()
            }
        }
        val back: () -> Boolean = {
            when {
                choosing != null -> { dismissPicker(); true }
                pending != null -> { cancelLaunch(); true }
                editing -> { editing = false; true }
                else -> focusedPackage?.takeIf { WorkspaceConfig.isPhoneApp(it) }?.let { runtime.dispatchWorkspaceBack(it) } ?: false
            }
        }
        settings.registerListener(listener)
        runtime.registerScreenBack(CarRuntime.WORKSPACE_ID, back)
        onDispose {
            settings.unregisterListener(listener)
            runtime.unregisterScreenBack(CarRuntime.WORKSPACE_ID, back)
        }
    }
    fun save(next: WorkspaceConfig) {
        val clean = next.normalized()
        settings.workspace = clean
        config = clean
    }
    fun failed(request: WorkspaceSwitch, error: Exception? = null) {
        if (pending !== request) return
        request.target?.let { provisional.remove(it) }
        pending = null
        SupportLog.record(SupportEvent.SWITCH_FAILED, error)
        runtime.notice(context.getString(R.string.workspace_change_app), context.getString(R.string.workspace_switch_kept))
    }
    fun finish(request: WorkspaceSwitch, launched: Boolean) {
        if (pending !== request) return
        try {
            val allowed = !runtime.ui.drivingRestricted && settings.standaloneApps &&
                Privileged.now(context).appLauncher
            val next = request.commitIfReady(pending, config, allowed, launched)
            if (next == null) {
                if (request.valid(pending, config, allowed)) failed(request) else cancelLaunch()
                return
            }
            if (request.needsLaunch && request.target != null) {
                val packages = settings.standaloneAppPackages
                if (request.target !in packages) settings.standaloneAppPackages = packages + request.target
                else if (request.target in provisional) runtime.refreshApps()
            }
            save(next)
            paneKeys = request.paneKeys(paneKeys)
            focusedPackage = request.target
            pending = null
            SupportLog.record(SupportEvent.SWITCH_APPLIED)
        } catch (error: Exception) {
            failed(request, error)
        }
    }
    // The current pane stays alive while the helper connects. A stale result cannot replace
    // a subsequent choice, a phone edit, or a layout that has since become restricted.
    LaunchedEffect(pending, config, canEdit) {
        val request = pending ?: return@LaunchedEffect
        if (!request.valid(pending, config, canEdit)) {
            cancelLaunch()
            return@LaunchedEffect
        }
        delay(WorkspaceSwitch.TIMEOUT_MS)
        if (pending === request) {
            SupportLog.record(SupportEvent.LAUNCH_TIMEOUT)
            failed(request)
        }
    }
    if (!ready && !config.hasVisibleBuiltIn()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.workspace_need_setup), Modifier.padding(24.dp))
        }
        return
    }
    val registered = runtime.ui.apps.filter { it.kind == CarAppKind.STANDALONE }.associateBy { it.packageName }
    LaunchedEffect(registered.keys, config) {
        provisional.keys.toList().forEach { pkg ->
            if (pkg in registered || (pkg != pending?.target && pkg !in config.packages)) provisional.remove(pkg)
        }
    }
    val apps = provisional + registered
    val visibleApps = config.packages.take(config.panes).map { apps[it] }
    val staging = pending?.takeIf { it.valid(pending, config, canEdit) }
    Box(modifier.background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            // An overlay handle exists only during layout editing. Normal edge taps go to the apps.
            val resize: ((String, List<Float>) -> Unit)? = if (!canEdit || !editing) null
                else { path, weights ->
                    if (!runtime.ui.drivingRestricted && editing) save(config.resize(path, weights))
                }
            WorkspaceGeometry(config.tree(), Modifier.weight(1f).fillMaxWidth(), gap = 0.dp, onResize = resize, paneKeys = paneKeys) { slot, mod ->
                val pkg = config.packages[slot]
                val touchedPackage by rememberUpdatedState(pkg)
                val request = staging?.takeIf { it.slot == slot }
                Box(mod.clipToBounds().background(MaterialTheme.colorScheme.surfaceContainer)
                    .onTouched { focusedPackage = touchedPackage }) {
                    // Keep one call site and key for the candidate before and after promotion.
                    // Only the outgoing pane is disposed, and only after a successful launch.
                    val layers = request?.layers(slot) ?: listOf(pkg)
                    for (layer in layers) key(layer) {
                        val app = apps[layer]
                        val candidate = request?.takeIf { it.target == layer }
                        if (layer == WorkspaceConfig.DASHBOARD) VehicleDashboard(runtime, Modifier.fillMaxSize())
                        else if (layer == WorkspaceConfig.GUIDANCE) WorkspaceGuidancePane(runtime.ui, Modifier.fillMaxSize())
                        else if (app != null && WorkspaceConfig.mayShowPhoneApp(layer, ready)) {
                            // Distinct Shizuku tags shield a replacement from a late old release.
                            val helperKey = remember { "workspace:$layer:${java.util.UUID.randomUUID()}" }
                            val shown = standaloneDisplay(settings.standaloneDrivingRules[app.packageName],
                                runtime.ui.drivingRestricted, app.isNavigation)
                            StandaloneAppScreen(runtime, shown != StandaloneDisplay.SHOWN, app.packageName,
                                Modifier.fillMaxSize(), audioOnly = shown == StandaloneDisplay.AUDIO_ONLY,
                                appId = "workspace:$layer", helperKey = helperKey,
                                showPhoneAppLabel = false,
                                onPhase = { phase ->
                                    SupportLog.record(when (phase) {
                                        LaunchPhase.STARTING -> SupportEvent.LAUNCH_STARTED
                                        LaunchPhase.STARTED -> SupportEvent.LAUNCH_READY
                                        LaunchPhase.FAILED -> SupportEvent.LAUNCH_FAILED
                                        LaunchPhase.DIED -> SupportEvent.DISPLAY_LOST
                                    })
                                    if (candidate != null && phase != LaunchPhase.STARTING) {
                                        finish(candidate, phase == LaunchPhase.STARTED)
                                    }
                                })
                        } else if (candidate == null) Box(
                            Modifier.fillMaxSize().carClickable(RectangleShape, enabled = canEdit) { openPicker(slot) },
                            contentAlignment = Alignment.Center,
                        ) {
                            val message = when {
                                !ready && WorkspaceConfig.isPhoneApp(layer) -> R.string.workspace_phone_app_unavailable
                                canEdit -> R.string.workspace_tap_choose
                                else -> R.string.workspace_empty
                            }
                            Text(stringResource(message),
                                Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    // The overlay consumes only the corner button, not a full-width banner.
                    // The dock stays available and uses the exact same picker entry point.
                    if (canEdit && !editing && pickerSlot == null && request == null) {
                        WorkspacePaneMenu(slot, Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                            openPicker(slot)
                        }
                    }
                    // No partial touches to the old or the new app during handover.
                    if (request != null) Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)
                            .carClickable(RectangleShape) { if (pending === request) cancelLaunch() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.workspace_switch_starting), Modifier.padding(12.dp))
                    }
                }
            }
            if (canEdit) WorkspaceDock(config, visibleApps, editing,
                onEdit = { if (!runtime.ui.drivingRestricted && choosing == null) { cancelLaunch(); editing = it } },
                onCount = { if (!runtime.ui.drivingRestricted && editing) save(config.copy(panes = it)) },
                onReset = { if (!runtime.ui.drivingRestricted && editing) save(config.resetSizes()) },
                onChoose = { openPicker(it) })
        }
        // Keep surfaces mounted underneath the car picker, without creating a separate window.
        pickerSlot?.let { slot ->
            WorkspaceCarPicker(slot, catalog?.getOrNull().orEmpty(), onPick = { pkg ->
                if (runtime.ui.drivingRestricted || choosing != slot || slot !in 0 until config.panes ||
                    !settings.standaloneApps || !Privileged.now(context).appLauncher) {
                    SupportLog.record(SupportEvent.SWITCH_IGNORED)
                } else {
                    choosing = null
                    SupportLog.record(SupportEvent.SWITCH_REQUESTED)
                    val request = WorkspaceSwitch(config, slot, pkg)
                    pending = request
                    try {
                        if (request.needsLaunch && pkg != null) {
                            // Only a current, explicit picker choice may be staged. Never add failed
                            // candidates to the persistent launcher or lose the old pane on timeout.
                            val selected = catalog?.getOrNull()?.firstOrNull { it.pkg == pkg }
                            if (selected == null) failed(request)
                            else if (pkg !in registered) {
                                provisional[pkg] = CarAppEntry(CarRuntime.standaloneId(pkg), pkg, selected.label,
                                    selected.icon, CarAppKind.STANDALONE, isNavigation = false)
                            }
                        } else {
                            finish(request, launched = false)
                        }
                    } catch (error: Exception) {
                        failed(request, error)
                    }
                }
            }, onDismiss = { dismissPicker() }, loading = catalog == null, error = catalog?.isFailure == true,
                retry = { catalogGeneration++ })
        }
    }
}

/** A small visible chip on a car-sized focus/touch target. */
@Composable
private fun WorkspacePaneMenu(slot: Int, modifier: Modifier, onClick: () -> Unit) {
    val scale = LocalCarControlScale.current.coerceAtLeast(1f)
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.workspace_slot_label, slot + 1, stringResource(R.string.workspace_change_app))
    Box(
        modifier.size(48.dp * scale).carClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(34.dp * scale).background(colors.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MoreVert, description, Modifier.size(24.dp * scale), tint = colors.onSurface)
        }
    }
}
