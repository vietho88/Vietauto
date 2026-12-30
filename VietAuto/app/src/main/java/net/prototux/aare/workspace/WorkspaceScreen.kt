package net.prototux.aare.workspace

import android.content.SharedPreferences
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.prototux.aare.dock.*
import net.prototux.aare.ui.car.CarScreen
import net.prototux.aare.R
import net.prototux.aare.diagnostics.SupportEvent
import net.prototux.aare.diagnostics.SupportLog
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.launch.LaunchPhase
import net.prototux.aare.launch.StandaloneDisplay
import net.prototux.aare.launch.standaloneDisplay
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.ui.rememberPrivileged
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
    val contextResources = androidx.compose.ui.platform.LocalResources.current
    var config by remember { mutableStateOf(settings.workspace) }
    var dock by remember { mutableStateOf(settings.dock) }
    val prefs = remember(context) { context.getSharedPreferences("workspace_home", 0) }
    fun stored(key: String) = prefs.getString(key, null)?.split(',')?.filter { it.isNotBlank() }
    var shortcuts by remember { mutableStateOf(stored("shortcuts")) }
    var recent by remember { mutableStateOf(stored("recent").orEmpty()) }
    fun used(pkg: String?) {
        if (pkg == null || (pkg != WorkspaceConfig.MAPS_AUTO && !DockConfig.validPackage(pkg)) || recent.firstOrNull() == pkg) return
        recent = listOf(pkg) + (recent - pkg)
        prefs.edit().putString("recent", recent.joinToString(",")).apply()
    }
    var home by remember { mutableStateOf(config.packages.take(config.panes).all { it == null }) }
    var paneKeys by remember { mutableStateOf(List(4) { "slot$it" }) }
    var presetChange by remember { mutableStateOf<WorkspacePresetChange?>(null) }
    var pending by remember { mutableStateOf<WorkspaceSwitch?>(null) }
    // Hold just the chosen metadata until CarRuntime's asynchronous allow-list refresh.
    // A provisional entry is parked-only, never classified as a navigation app.
    // Manual reopen also resets this pane's automatic retry budget.
    val running = remember { mutableStateMapOf<String, CarAppEntry>() }
    var menu by remember { mutableStateOf<Int?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val reopens = remember { mutableStateMapOf<String, Int>() }
    val provisional = remember { mutableStateMapOf<String, CarAppEntry>() }
    var focusedPackage by remember { mutableStateOf<String?>(null) }
    var focusedSlot by remember { mutableIntStateOf(runtime.initialWorkspaceSlot(config.panes)) }
    LaunchedEffect(focusedSlot, config) {
        if (focusedSlot in 0 until config.panes && pending == null && presetChange == null) {
            runtime.rememberWorkspaceSlot(focusedSlot)
        }
    }
    var choosing by remember { mutableStateOf<Int?>(null) }
    var editing by remember { mutableStateOf(false) }
    var layoutPicker by remember { mutableStateOf(false) }
    var standaloneEnabled by remember { mutableStateOf(settings.standaloneApps) }
    var allowedPackages by remember { mutableStateOf(settings.standaloneAppPackages) }
    val restricted = runtime.ui.drivingRestricted
    val helper = workspaceHelperStatus(standaloneEnabled, rememberPrivileged(context))
    val ready = helper == WorkspaceHelperStatus.READY
    // The roster may have been queried while the helper was down.
    LaunchedEffect(ready) { if (ready) runtime.refreshApps() }
    val canEdit = ready && !restricted
    var zoom by remember { mutableStateOf<Int?>(null) }
    var target by remember { mutableStateOf<Int?>(null) }
    var draggedApp by remember { mutableStateOf<String?>(null) }
    var dragPoint by remember { mutableStateOf<Offset?>(null) }
    val bounds = remember { mutableMapOf<Int, Rect>() }
    LaunchedEffect(config, canEdit, choosing, pending, presetChange, layoutPicker) {
        zoom = null
        menu = null
        target = null
        draggedApp = null
        dragPoint = null
    }
    val pickerSlot = choosing?.takeIf { canEdit && it in 0 until config.panes }
    var catalogGeneration by remember { mutableIntStateOf(0) }
    val catalog by produceState<Result<List<WorkspaceApp>>?>(null, ready, catalogGeneration) {
        value = null
        if (!ready) return@produceState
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
    fun cancelPreset() {
        if (presetChange != null) SupportLog.record(SupportEvent.SWITCH_CANCELLED)
        presetChange = null
    }
    fun openPicker(slot: Int) {
        if (presetChange != null) return
        if (runtime.ui.drivingRestricted || !ready || choosing != null || slot !in 0 until config.panes) return
        cancelLaunch()
        editing = false
        layoutPicker = false
        choosing = slot
        SupportLog.record(SupportEvent.PICKER_OPENED)
    }
    LaunchedEffect(canEdit, config.panes) {
        if (!canEdit) { editing = false; layoutPicker = false; home = false }
        if (pickerSlot == null) dismissPicker()
    }
    LaunchedEffect(config) {
        val existing = config.packages.take(config.panes).indexOf(focusedPackage)
        focusedSlot = if (focusedPackage != null && existing >= 0) existing else focusedSlot.coerceIn(0, config.panes - 1)
        focusedPackage = config.packages[focusedSlot]
    }
    val autoMaps = runtime.ui.apps.filter {
        it.kind == CarAppKind.NAVIGATION && (it.packageName == WorkspaceConfig.MAPS_MOBILE ||
            it.packageName == "org.ungoogled.android.apps.maps.microg")
    }.let { maps -> maps.firstOrNull { it.id == runtime.ui.activeNavAppId } ?: maps.firstOrNull() }
    val currentAutoMaps by rememberUpdatedState(autoMaps)
    DisposableEffect(settings, runtime) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == DockConfig.KEY) dock = settings.dock
            if (key == "vf6_workspace") config = settings.workspace
            if (key == "standalone_apps") standaloneEnabled = settings.standaloneApps
            if (key == "standalone_app_pkgs") {
                val allowed = settings.standaloneAppPackages
                allowedPackages = allowed
                provisional.keys.toList().filterNot(allowed::contains).forEach { provisional.remove(it) }
                if (pending?.target?.let { it !in allowed } == true) cancelLaunch()
            }
        }
        val back: () -> Boolean = {
            when {
                home -> { home = false; true }
                menu != null -> { menu = null; true }
                presetChange != null -> { cancelPreset(); true }
                choosing != null -> { dismissPicker(); true }
                pending != null -> { cancelLaunch(); true }
                layoutPicker -> { layoutPicker = false; true }
                editing -> { editing = false; true }
                zoom != null -> { zoom = null; true }
                focusedPackage == WorkspaceConfig.MAPS_AUTO ->
                    currentAutoMaps?.let { runtime.connection(it.id)?.back(); true } ?: false
                else -> focusedPackage?.let { runtime.dispatchWorkspaceBack(it) } ?: false
            }
        }
        settings.registerListener(listener)
        runtime.registerScreenBack(CarRuntime.WORKSPACE_ID, back)
        onDispose {
            cancelLaunch()
            cancelPreset()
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
        runtime.notice(contextResources.getString(R.string.workspace_change_app), contextResources.getString(R.string.workspace_switch_kept))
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
            used(request.target)
            focusedSlot = request.slot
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
    val registered = runtime.ui.apps.filter { it.kind == CarAppKind.STANDALONE }.associateBy { it.packageName }
    LaunchedEffect(registered.keys, config) {
        provisional.keys.toList().forEach { pkg ->
            if (pkg in registered || (pkg != pending?.target && pkg !in config.packages)) provisional.remove(pkg)
        }
    }
    val apps = provisional + registered
    val staging = pending?.takeIf { it.valid(pending, config, canEdit) }
    // Recheck both the current catalogue and the live allow-list on tap and commit.
    // No preset is permitted to grant access to an app, even if it used to be allowed.
    fun allowedNow(picker: Int? = null) = !runtime.ui.drivingRestricted && settings.standaloneApps &&
        Privileged.now(context).appLauncher && choosing == picker && pending == null && !editing
    fun installedNow() = runtime.ui.apps.filter { it.kind == CarAppKind.STANDALONE }.map { it.packageName }.toSet()
    fun finishPreset(change: WorkspacePresetChange, failed: Boolean = false) {
        if (change !== presetChange) return
        if (!change.valid(presetChange, settings.workspace, allowedNow(), settings.standaloneAppPackages, installedNow())) {
            cancelPreset()
        } else if (failed) {
            presetChange = null
            SupportLog.record(SupportEvent.SWITCH_FAILED)
            runtime.notice(contextResources.getString(R.string.workspace_preset_title), contextResources.getString(R.string.workspace_preset_failed))
        } else if (change.ready) {
            presetChange = null
            paneKeys = change.paneKeys(paneKeys)
            save(change.after)
            SupportLog.record(SupportEvent.SWITCH_APPLIED)
        }
    }
    fun openSnapshot(target: WorkspaceConfig?, title: String) {
        if (!allowedNow() || presetChange != null || settings.workspace != config) return
        when {
            target == null -> runtime.notice(title, contextResources.getString(R.string.workspace_preset_empty, title))
            !target.available(settings.standaloneAppPackages, installedNow()) ->
                runtime.notice(title, contextResources.getString(R.string.workspace_preset_unavailable))
            else -> {
                SupportLog.record(SupportEvent.SWITCH_REQUESTED)
                val change = WorkspacePresetChange(config, target)
                presetChange = change
                finishPreset(change)
            }
        }
    }
    fun selectPackage(slot: Int, pkg: String?) {
        if (runtime.ui.drivingRestricted || slot !in 0 until config.panes || !settings.standaloneApps ||
            !Privileged.now(context).appLauncher || presetChange != null) {
            SupportLog.record(SupportEvent.SWITCH_IGNORED)
            return
        }
        choosing = null
        cancelLaunch()
        SupportLog.record(SupportEvent.SWITCH_REQUESTED)
        val request = WorkspaceSwitch(config, slot, pkg)
        pending = request
        try {
            if (request.needsLaunch && pkg != null) {
                val selected = catalog?.getOrNull()?.firstOrNull { it.pkg == pkg }
                if (selected == null) failed(request)
                else if (pkg !in registered) provisional[pkg] = CarAppEntry(CarRuntime.standaloneId(pkg), pkg,
                    selected.label, selected.icon, CarAppKind.STANDALONE, isNavigation = false)
            } else finish(request, launched = false)
        } catch (error: Exception) { failed(request, error) }
    }
    val preview = presetChange?.takeIf { it.valid(presetChange, config, canEdit, allowedPackages, registered.keys) }
    LaunchedEffect(presetChange, preview) {
        val change = presetChange ?: return@LaunchedEffect
        if (preview == null) cancelPreset() else {
            delay(WorkspaceSwitch.TIMEOUT_MS)
            if (presetChange === change) {
                SupportLog.record(SupportEvent.LAUNCH_TIMEOUT)
                finishPreset(change, failed = true)
            }
        }
    }
    val shownConfig = preview?.after ?: config
    val active = config.packages.take(config.panes).filterNotNull()
    fun closeDockApp(pkg: String) {
        if (!allowedNow() || presetChange != null || config != settings.workspace) return
        val slot = config.packages.take(config.panes).indexOf(pkg)
        if (slot >= 0) {
            val next = config.withoutSessions(mapOf(slot to pkg)) ?: return
            menu = null
            zoom = null
            // Removing the keyed layer disposes its session and cancels its retry effect.
            save(next)
        }
        recent = recent - pkg
        prefs.edit().putString("recent", recent.joinToString(",")).apply()
    }
    Box(modifier.onGloballyPositioned { origin = it.boundsInRoot().topLeft }
        .background(MaterialTheme.colorScheme.background)) {
        val dockApps = remember(catalog, autoMaps, apps) {
            (catalog?.getOrNull() ?: apps.values.map { WorkspaceApp(it.packageName, it.label, it.icon) })
                .mapChoices(autoMaps != null)
        }
        val installed = remember(dockApps) { dockApps.map { it.pkg }.toSet() }
        val showHome = home && canEdit && catalog?.isSuccess == true
        val recents = remember(dock, recent, installed, active, canEdit) {
            if (canEdit) dock.recentEntries((recent + active).filter { it in installed || it in active })
            else emptyList()
        }
        fun launch(pkg: String) {
            home = false
            val existing = config.packages.take(config.panes).indexOf(pkg)
            if (existing >= 0 && presetChange == null && pkg in running.keys) {
                cancelLaunch()
                focusedPackage = pkg
                focusedSlot = existing
                used(pkg)
            } else selectPackage(if (existing >= 0) existing else focusedSlot.coerceIn(0, config.panes - 1), pkg)
        }
        val dockReady = canEdit && !editing && choosing == null && pending == null && presetChange == null &&
            !layoutPicker && menu == null
        fun dockDrag(pkg: String, point: Offset?, drop: Boolean) {
            val slot = point?.let { at ->
                (0 until config.panes).firstOrNull { (zoom == null || zoom == it) && bounds[it]?.contains(at) == true }
            }
            if (point == null || drop) {
                draggedApp = null
                dragPoint = null
                target = null
                if (drop && slot != null && dockReady && allowedNow() && settings.workspace == config) {
                    home = false
                    selectPackage(slot, pkg)
                }
            } else {
                draggedApp = pkg
                dragPoint = point
                target = slot
            }
        }
        DockHost(dock, dockApps, Modifier.fillMaxSize(), recents = recents,
            active = active,
            onCloseApp = if (dockReady) ::closeDockApp else null,
            onAppDrag = if (dockReady) ::dockDrag else null,
            holdOpen = showHome || editing || layoutPicker || pickerSlot != null, layoutEditing = editing,
            music = { mod -> DockMusicWidget(mod, dock.position.vertical) { pkg ->
                if (dockApps.any { it.pkg == pkg }) selectPackage(focusedSlot, pkg)
                else runtime.notice("Thẻ nhạc", "Hãy mở Mochy, YouTube Music hoặc Spotify trên điện thoại và cho phép VietAuto truy cập thông báo.")
            } },
            onPosition = { x, y -> settings.dock = settings.dock.copy(floatX = x, floatY = y) },
            onAction = { entry ->
                if (entry.kind !in listOf(DockKind.HOME, DockKind.BACK, DockKind.CLOCK, DockKind.AMOLED)) home = false
                if (entry.kind !in listOf(DockKind.AMOLED, DockKind.CLOCK, DockKind.BACK)) zoom = null
                val slot = focusedSlot.coerceIn(0, config.panes - 1)
                when (entry.kind) {
                    DockKind.AMOLED -> net.prototux.aare.display.OledShade.toggleFromDock()?.let {
                        runtime.notice("AMOLED", it)
                    }
                    DockKind.CLOCK -> Unit
                    DockKind.BACK -> runtime.back()
                    DockKind.HOME -> {
                        cancelLaunch(); cancelPreset()
                        editing = false
                        if (canEdit && catalog?.isSuccess == true) home = !home
                        else runtime.ui.screen = CarScreen.Dashboard
                    }
                    DockKind.APPS -> openPicker(slot)
                    DockKind.LAYOUT -> if (canEdit && choosing == null && presetChange == null) { cancelLaunch(); if (editing) editing = false else layoutPicker = true }
                    DockKind.APP -> entry.pkg?.let { launch(it) }
                    DockKind.COMMUTE -> openSnapshot(settings.workspacePreset(WorkspacePreset.COMMUTE), contextResources.getString(R.string.workspace_preset_commute))
                    DockKind.TRIP -> openSnapshot(settings.workspacePreset(WorkspacePreset.TRIP), contextResources.getString(R.string.workspace_preset_trip))
                    DockKind.PRESET -> openSnapshot(entry.snapshot, entry.title)
                    DockKind.DIVIDER -> Unit
                }
            }) { paneArea ->
            // Visible seams can be resized directly; no separate layout mode is required.
            val resize: ((String, List<Float>) -> Unit)? = if (!canEdit || pickerSlot != null || pending != null || preview != null) null
                else { path, weights ->
                    if (!runtime.ui.drivingRestricted) save(config.resize(path, weights))
                }
            val tree = shownConfig.tree()
            WorkspaceGeometry(tree, paneArea, gap = 0.dp, zoom = zoom,
                onResize = resize, paneKeys = preview?.paneKeys(paneKeys) ?: paneKeys) { slot, mod ->
                val pkg = shownConfig.packages[slot]
                val touchedPackage by rememberUpdatedState(pkg)
                val request = staging?.takeIf { it.slot == slot }
                val liveSlot by rememberUpdatedState(slot)
                Box(mod.onGloballyPositioned { bounds[liveSlot] = it.boundsInRoot() }
                    .clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, if (focusedSlot == slot) MaterialTheme.colorScheme.primary.copy(alpha = .35f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = .3f), RoundedCornerShape(10.dp))
                    .onTouched { focusedSlot = liveSlot; focusedPackage = touchedPackage }) {
                    // Keep one call site and key for the candidate before and after promotion.
                    // Only the outgoing pane is disposed, and only after a successful launch.
                    val layers = request?.layers(slot) ?: listOf(pkg)
                    for (layer in layers) key(layer, layer?.let { reopens[it] }) {
                        val candidate = request?.takeIf { it.target == layer }
                        // A refresh can temporarily omit phone apps while Shizuku is unavailable.
                        // Keep an already mounted pane at the same call site; never reconnect a
                        // working pane or open a new helper merely to show a recovery message.
                        val eligible = standaloneEnabled && (layer in allowedPackages || candidate != null)
                        var mountedApp by remember(eligible) { mutableStateOf<CarAppEntry?>(null) }
                        var launchPhase by remember(eligible) { mutableStateOf<LaunchPhase?>(null) }
                        val app = (apps[layer] ?: mountedApp)?.takeIf { eligible }
                        // Include already-mounted displays: a reused app will not emit STARTED again.
                        DisposableEffect(app, launchPhase) {
                            if (app != null && launchPhase == LaunchPhase.STARTED) running[app.packageName] = app
                            onDispose {
                                if (app != null && running[app.packageName] === app) running.remove(app.packageName)
                            }
                        }
                        if (preview != null && app != null) LaunchedEffect(preview, launchPhase) {
                            when (launchPhase) {
                                LaunchPhase.STARTED -> { preview.started(app.packageName); finishPreset(preview) }
                                LaunchPhase.FAILED, LaunchPhase.DIED -> finishPreset(preview, failed = true)
                                else -> Unit
                            }
                        }
                        val failed = launchPhase == LaunchPhase.DIED || launchPhase == LaunchPhase.FAILED
                        if (layer == WorkspaceConfig.DASHBOARD) VehicleDashboard(runtime, Modifier.fillMaxSize())
                        else if (layer == WorkspaceConfig.MAPS_AUTO) {
                            val connection = autoMaps?.let { runtime.connection(it.id) }
                            if (connection == null) {
                                Text("Google Maps Auto chưa sẵn sàng. Chọn Google Maps Mobile trong menu •••.",
                                    Modifier.align(Alignment.Center).padding(24.dp))
                            } else {
                                DisposableEffect(connection, autoMaps) {
                                    runtime.ui.activeNavAppId = autoMaps.id
                                    val entry = CarAppEntry(autoMaps.id, WorkspaceConfig.MAPS_AUTO, "Google Maps Auto",
                                        autoMaps.icon, CarAppKind.NAVIGATION)
                                    running[WorkspaceConfig.MAPS_AUTO] = entry
                                    onDispose {
                                        if (running[WorkspaceConfig.MAPS_AUTO] === entry) running.remove(WorkspaceConfig.MAPS_AUTO)
                                    }
                                }
                                CompositionLocalProvider(net.prototux.aare.ui.car.LocalInSplitPane provides true) {
                                    net.prototux.aare.host.CarAppScreen(connection, runtime, Modifier.fillMaxSize(), compact = true)
                                }
                            }
                        }
                        else if (app != null && WorkspaceRecoveryPolicy.mountPhonePane(helper, mountedApp != null)) {
                            val shown = standaloneDisplay(settings.standaloneDrivingRules[app.packageName],
                                runtime.ui.drivingRestricted, app.isNavigation)
                            if (launchPhase == LaunchPhase.STARTED && shown == StandaloneDisplay.SHOWN &&
                                candidate == null && config.packages.getOrNull(slot) == app.packageName) {
                                DisposableEffect(runtime, app.packageName, slot) {
                                    runtime.startedPanes[app.packageName] = slot
                                    onDispose {
                                        if (runtime.startedPanes[app.packageName] == slot) runtime.startedPanes.remove(app.packageName)
                                    }
                                }
                            }
                            var attempts by remember { mutableIntStateOf(0) }
                            var generation by remember { mutableIntStateOf(0) }
                            val retryMs = WorkspaceRecoveryPolicy.retryDelayMs(launchPhase, attempts, ready,
                                shown == StandaloneDisplay.SHOWN && (!restricted || app.isNavigation),
                                pending != null || presetChange != null || choosing != null || layoutPicker || editing)
                            LaunchedEffect(launchPhase, retryMs, slot) {
                                if (launchPhase == LaunchPhase.STARTED && attempts > 0) {
                                    // A rapidly failing helper cannot replenish its own retry budget.
                                    delay(60_000)
                                    if (launchPhase == LaunchPhase.STARTED) attempts = 0
                                } else if (retryMs != null) {
                                    delay(retryMs)
                                    if (launchPhase != LaunchPhase.DIED && launchPhase != LaunchPhase.FAILED) return@LaunchedEffect
                                    if (pending != null || presetChange != null || choosing != null || layoutPicker || editing ||
                                        !settings.standaloneApps || settings.workspace.packages.getOrNull(slot) != app.packageName ||
                                        app.packageName !in settings.standaloneAppPackages || !Privileged.now(context).appLauncher ||
                                        (runtime.ui.drivingRestricted && !app.isNavigation)) return@LaunchedEffect
                                    attempts++
                                    launchPhase = null
                                    generation++
                                }
                            }
                            key(generation) {
                                // Distinct Shizuku tags shield a replacement from a late old release.
                                val helperKey = remember { "workspace:$layer:${java.util.UUID.randomUUID()}" }
                                StandaloneAppScreen(runtime, shown != StandaloneDisplay.SHOWN, app.packageName,
                                    Modifier.fillMaxSize(), audioOnly = shown == StandaloneDisplay.AUDIO_ONLY,
                                    appId = "workspace:$layer", helperKey = helperKey,
                                    showPhoneAppLabel = false,
                                    onPhase = { phase ->
                                        mountedApp = app
                                        launchPhase = phase
                                        if (phase == LaunchPhase.STARTED && candidate == null && preview == null && liveSlot == focusedSlot)
                                            used(app.packageName)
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
                            }
                            if (layer == WorkspaceConfig.MAPS_MOBILE && launchPhase == LaunchPhase.STARTED &&
                                shown == StandaloneDisplay.SHOWN) MapSpeed(runtime, canEdit && !showHome)
                            // A driving restriction remains the highest-priority presentation policy.
                            if (candidate == null && failed && !ready && shown == StandaloneDisplay.SHOWN) {
                                WorkspacePaneRecovery(helper, Modifier.fillMaxSize())
                            }
                        } else if (candidate == null && !ready) {
                            WorkspacePaneRecovery(helper, Modifier.fillMaxSize())
                        } else if (candidate == null) Box(
                            Modifier.fillMaxSize().carClickable(RectangleShape, enabled = canEdit) { openPicker(slot) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(if (canEdit) R.string.workspace_tap_choose else R.string.workspace_empty),
                                Modifier.padding(8.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    // Keep the handle inside this pane so it follows resize and zoom.
                    if (canEdit && preview == null && !editing && pickerSlot == null && request == null) {
                        if (target == slot) Box(Modifier.fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = .18f))
                            .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)))
                        if (pending == null && presetChange == null && !layoutPicker) {
                            var faded by remember { mutableStateOf(false) }
                            LaunchedEffect(menu, zoom, pkg) {
                                faded = false
                                delay(3000)
                                faded = true
                            }
                            val scale = LocalCarControlScale.current.coerceAtLeast(1f)
                            fun showMenu() {
                                if (allowedNow() && settings.workspace == config) menu = slot
                            }
                            // A horizontal resize target extends 24 dp into the lower pane.
                            val inset = if (zoom == null && tree.hasDividerAbove(slot)) 24.dp else 0.dp
                            Box(Modifier.align(Alignment.TopCenter).padding(top = inset).size(72.dp * scale, 48.dp * scale)
                                .semantics {
                                    contentDescription = "Tùy chọn ô ${slot + 1}"
                                    onClick { showMenu(); true }
                                }
                                .pointerInput(slot, config, zoom) {
                                    detectTapGestures(onTap = { showMenu() }, onDoubleTap = {
                                        if (config.panes == 1) showMenu()
                                        else if (allowedNow()) {
                                            focusedSlot = slot
                                            focusedPackage = config.packages[slot]
                                            zoom = if (zoom == slot) null else slot
                                        }
                                    })
                                }
                                .pointerInput(slot, config, zoom) {
                                    if (zoom != null) return@pointerInput
                                    var point = Offset.Zero
                                    detectDragGestures(
                                        onDragStart = { down ->
                                            point = (bounds[slot]?.topCenter ?: Offset.Zero) + down - Offset(size.width / 2f, -inset.toPx())
                                        },
                                        onDragCancel = { target = null; dragPoint = null },
                                        onDragEnd = {
                                            val to = target
                                            dragPoint = null
                                            target = null
                                            if (to != null && to != slot && allowedNow() && settings.workspace == config) {
                                                paneKeys = paneKeys.exchange(slot, to)
                                                focusedPackage = config.packages[slot]
                                                focusedSlot = to
                                                save(config.copy(packages = config.packages.exchange(slot, to)))
                                            }
                                        }
                                    ) { change, delta ->
                                        change.consume()
                                        point += delta
                                        dragPoint = point
                                        target = (0 until config.panes).firstOrNull { bounds[it]?.contains(point) == true }
                                    }
                                }, contentAlignment = Alignment.Center) {
                                Box(Modifier.size(50.dp * scale, 22.dp * scale)
                                    .alpha(if (faded && menu != slot) .55f else .9f)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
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
            if (target != null && dragPoint != null && canEdit) {
                val name = draggedApp?.let { pkg -> dockApps.firstOrNull { it.pkg == pkg }?.label }
                Text((name?.let { "$it → " } ?: "") + "Ô ${(target ?: 0) + 1}", Modifier.offset {
                    val at = (dragPoint ?: origin) - origin
                    androidx.compose.ui.unit.IntOffset(at.x.toInt() - 28.dp.roundToPx(), at.y.toInt() - 54.dp.roundToPx())
                }.background(MaterialTheme.colorScheme.primary, CircleShape).padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimary)
            }
            if (showHome && draggedApp == null) WorkspaceHome(paneArea, dockApps,
                shortcuts ?: config.packages.take(config.panes).filterNotNull().filter { it in installed },
                focusedSlot.coerceIn(0, config.panes - 1),
                save = { next ->
                    shortcuts = next
                    prefs.edit().putString("shortcuts", next.joinToString(",")).apply()
                }, open = { launch(it) }, close = { home = false },
                dashboard = { runtime.ui.screen = CarScreen.Dashboard })
        }
        if (layoutPicker && canEdit) WorkspaceLayoutOverlay(config,
            onSave = { save(it) }, onDismiss = { layoutPicker = false },
            onResize = { layoutPicker = false; editing = true })
        if (!dock.enabled || dock.entries.none { it.kind == DockKind.HOME }) androidx.compose.material3.IconButton(onClick = {
            if (canEdit && catalog?.isSuccess == true && pending == null && presetChange == null) home = !home
            else runtime.ui.screen = CarScreen.Dashboard
        },
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)) {
            Icon(androidx.compose.material.icons.Icons.Rounded.Home, stringResource(R.string.dock_home))
        }
        if (preview != null) Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)
                .carClickable(RectangleShape) { if (presetChange === preview) cancelPreset() },
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.workspace_preset_starting), Modifier.padding(12.dp))
        }
        if (canEdit && !editing && pending == null && preview == null) menu?.let { slot ->
            val anchor = bounds[slot]?.topCenter ?: return@let
            val pkg = config.packages.getOrNull(slot)
            val inset = if (zoom == null && config.tree().hasDividerAbove(slot)) 24.dp else 0.dp
            val anchorOffset = with(androidx.compose.ui.platform.LocalDensity.current) { Offset(0f, inset.toPx()) }
            PaneActions(anchor - origin + anchorOffset, slot, config.panes, zoom == slot, pkg != null,
                dismiss = { menu = null },
                change = { menu = null; openPicker(slot) },
                expand = {
                    menu = null
                    if (allowedNow()) {
                        focusedSlot = slot
                        focusedPackage = pkg
                        zoom = if (zoom == slot) null else slot
                    }
                },
                swap = { other ->
                    menu = null
                    if (allowedNow() && config == settings.workspace && slot in 0 until config.panes && other in 0 until config.panes) {
                        paneKeys = paneKeys.exchange(slot, other)
                        focusedSlot = other
                        focusedPackage = pkg
                        save(config.copy(packages = config.packages.exchange(slot, other)))
                    }
                })
        }
        // Keep surfaces mounted underneath the car picker, without creating a separate window.
        pickerSlot?.let { slot ->
            val current = config.packages[slot]?.takeIf { it != WorkspaceConfig.DASHBOARD && it in allowedPackages }
            val reopen: (() -> Unit)? = if (current == null) null else ({
                if (choosing == slot && !runtime.ui.drivingRestricted && settings.standaloneApps &&
                    settings.workspace.packages.getOrNull(slot) == current &&
                    current in settings.standaloneAppPackages && Privileged.now(context).appLauncher) {
                    choosing = null
                    reopens[current] = (reopens[current] ?: 0) + 1
                    runtime.refreshApps()
                }
            })
            WorkspaceCarPicker(slot, dockApps, onPick = { pkg ->
                if (choosing == slot) selectPackage(slot, pkg)
            }, onDismiss = { dismissPicker() }, loading = catalog == null, error = catalog?.isFailure == true,
                retry = { catalogGeneration++ }, reopen = reopen,
                panes = config.packages.take(config.panes),
                running = running.mapValues { it.value.label },
                choosePane = { index -> if (allowedNow(slot) && settings.workspace == config) {
                    zoom = null
                    choosing = index
                } })
        }
    }
}
