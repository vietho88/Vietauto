package net.prototux.aare.dock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.abs
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import net.prototux.aare.display.OledShade
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.prototux.aare.R
import net.prototux.aare.ui.car.carClickable
import net.prototux.aare.ui.car.onTouched
import net.prototux.aare.ui.theme.LocalCarControlScale
import net.prototux.aare.workspace.WorkspaceApp
import kotlin.math.roundToInt

/** The content has exactly one composition location in every mode and dock position.
 * Visibility changes overlay only; virtual displays never resize for an auto-hide timer. */
@Composable
internal fun DockHost(
    config: DockConfig,
    apps: List<WorkspaceApp>,
    modifier: Modifier = Modifier,
    holdOpen: Boolean = false,
    layoutEditing: Boolean = false,
    recents: List<DockEntry> = emptyList(),
    active: List<String> = emptyList(),
    onCloseApp: ((String) -> Unit)? = null,
    onAppDrag: ((String, Offset?, Boolean) -> Unit)? = null,
    onPosition: (Float, Float) -> Unit,
    onAction: (DockEntry) -> Unit,
    music: (@Composable (Modifier) -> Unit)? = null,
    content: @Composable (Modifier) -> Unit,
) {
    val c = config.normalized()
    var expanded by remember(c.mode) { mutableStateOf(c.mode != DockMode.FLOATING) }
    var activity by remember { mutableIntStateOf(0) }
    var touching by remember { mutableStateOf(false) }
    val action by rememberUpdatedState(onAction)
    val savePosition by rememberUpdatedState(onPosition)
    val scale = LocalCarControlScale.current.coerceIn(1f, 1.15f)
    var shade by remember(c.enabled, c.entries.any { it.kind == DockKind.CLOCK }) { mutableFloatStateOf(0f) }
    val thickness = (c.size.extent + 8).dp * scale
    val density = LocalDensity.current
    LaunchedEffect(c.mode, c.enabled, c.position, c.size, c.background, c.rounded, c.centered, c.entries) {
        expanded = c.mode != DockMode.FLOATING; activity++
    }
    LaunchedEffect(c.mode, c.enabled, expanded, activity, holdOpen, touching) {
        if (c.enabled && c.mode == DockMode.AUTO_HIDE && expanded && !holdOpen && !touching) {
            delay(DockConfig.HIDE_AFTER_MS)
            expanded = false
        }
    }
    val progress by animateFloatAsState(if (expanded || holdOpen || c.mode == DockMode.PINNED) 0f else 1f, label = "dock-slide")
    BoxWithConstraints(modifier.clipToBounds()) {
        val fixed = c.enabled && c.mode == DockMode.PINNED
        val dockThickness = thickness.coerceAtMost(if (c.position.vertical) maxWidth / 2 else maxHeight / 2)
        val reserve = if (fixed) dockThickness else 0.dp
        // Do not branch around content: retaining the call site is essential for Android surfaces.
        content(Modifier.fillMaxSize().padding(
            start = if (c.position == DockPosition.LEFT) reserve else 0.dp,
            end = if (c.position == DockPosition.RIGHT) reserve else 0.dp,
            top = if (c.position == DockPosition.TOP) reserve else 0.dp,
            bottom = if (c.position == DockPosition.BOTTOM) reserve else 0.dp))
        if (shade > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = shade)))
        if (c.enabled) {
            if (c.mode == DockMode.FLOATING && expanded && !holdOpen) {
                val close = stringResource(R.string.dock_close)
                Box(Modifier.fillMaxSize().semantics { contentDescription = close }
                    .carClickable(RectangleShape) { expanded = false })
            }
            val alignment = when (c.position) {
                DockPosition.BOTTOM -> Alignment.BottomCenter; DockPosition.TOP -> Alignment.TopCenter
                DockPosition.LEFT -> Alignment.CenterStart; DockPosition.RIGHT -> Alignment.CenterEnd
            }
            // Keep the strip composed during its transition; the hidden strip is outside bounds.
            if ((c.mode != DockMode.FLOATING || expanded || holdOpen) &&
                (c.mode != DockMode.AUTO_HIDE || expanded || holdOpen || progress < .999f)) {
                val travel = with(density) { dockThickness.roundToPx() }
                val offset = when (c.position) {
                    DockPosition.TOP -> IntOffset(0, (-travel * progress).roundToInt())
                    DockPosition.BOTTOM -> IntOffset(0, (travel * progress).roundToInt())
                    DockPosition.LEFT -> IntOffset((-travel * progress).roundToInt(), 0)
                    DockPosition.RIGHT -> IntOffset((travel * progress).roundToInt(), 0)
                }
                DockStrip(c, apps, layoutEditing, recents, active, onCloseApp, onAppDrag, Modifier.align(alignment).offset { offset }.then(
                    if (c.position.vertical) Modifier.width(dockThickness).fillMaxHeight() else Modifier.height(dockThickness).fillMaxWidth())
                    .pointerInput(Unit) {
                        try { awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                touching = event.changes.any { it.pressed }
                                activity++
                            }
                        } } finally { touching = false }
                    }, music = music, onAction = { entry ->
                        activity++
                        if (entry.kind == DockKind.CLOCK) shade = when (shade) {
                            0f -> .18f
                            .18f -> .36f
                            else -> 0f
                        } else action(entry)
                        if (c.mode == DockMode.FLOATING) expanded = false
                    })
            }
            if (c.mode == DockMode.AUTO_HIDE && !expanded && !holdOpen) {
                var inward by remember(c.position) { mutableFloatStateOf(0f) }
                val threshold = with(density) { 18.dp.toPx() }
                val description = stringResource(R.string.dock_show)
                Box(Modifier.align(alignment).then(if (c.position.vertical) Modifier.width(20.dp).fillMaxHeight()
                    else Modifier.height(20.dp).fillMaxWidth())
                    .pointerInput(c.position) {
                        detectDragGestures(onDragStart = { inward = 0f }) { change, delta ->
                            inward += when (c.position) { DockPosition.LEFT -> delta.x; DockPosition.RIGHT -> -delta.x
                                DockPosition.TOP -> delta.y; DockPosition.BOTTOM -> -delta.y }
                            if (inward >= threshold) { change.consume(); expanded = true; activity++ }
                        }
                    }.semantics { contentDescription = description }
                    .carClickable(RectangleShape) { expanded = true; activity++ }, contentAlignment = alignment) {
                    Box(Modifier.padding(4.dp).then(if (c.position.vertical) Modifier.width(4.dp).height(40.dp)
                        else Modifier.height(4.dp).width(40.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = .8f), CircleShape))
                }
            }
            if (c.mode == DockMode.FLOATING && !expanded && !holdOpen) {
                val button = 56.dp * scale
                val maxX = with(density) { (maxWidth - button).coerceAtLeast(0.dp).toPx() }
                val maxY = with(density) { (maxHeight - button).coerceAtLeast(0.dp).toPx() }
                var fx by remember(c.floatX) { mutableFloatStateOf(c.floatX) }
                var fy by remember(c.floatY) { mutableFloatStateOf(c.floatY) }
                val desc = stringResource(R.string.dock_float_description)
                Box(Modifier.offset { IntOffset((fx * maxX).roundToInt(), (fy * maxY).roundToInt()) }
                    .size(button).shadow(10.dp, CircleShape).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
                    .pointerInput(maxX, maxY) {
                        fun persist() { savePosition(fx, fy) }
                        detectDragGestures(onDragEnd = { persist() }, onDragCancel = { persist() }) { change, delta ->
                            change.consume()
                            if (maxX > 0) fx = (fx + delta.x / maxX).coerceIn(0f, 1f)
                            if (maxY > 0) fy = (fy + delta.y / maxY).coerceIn(0f, 1f)
                        }
                    }.semantics { contentDescription = desc }.carClickable(CircleShape) { expanded = true; activity++ },
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Apps, null, Modifier.size(28.dp * scale), tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun DockStrip(config: DockConfig, apps: List<WorkspaceApp>, editing: Boolean,
    recents: List<DockEntry>, active: List<String>, onCloseApp: ((String) -> Unit)?,
    onAppDrag: ((String, Offset?, Boolean) -> Unit)?,
    modifier: Modifier, music: (@Composable (Modifier) -> Unit)?, onAction: (DockEntry) -> Unit) {
    val (start, end) = config.groups
    val vertical = config.position.vertical
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (config.rounded) 24.dp else 18.dp)
    val size = config.size.extent.dp * LocalCarControlScale.current.coerceIn(1f, 1.15f)
    val clockSize = if (vertical) size else maxOf(size, 64.dp)
    fun extent(entries: List<DockEntry>): Dp =
        entries.fold(0.dp) { total, entry -> total + if (entry.kind == DockKind.CLOCK) clockSize else size } +
            2.dp * (entries.size - 1).coerceAtLeast(0)

    var armed by remember(active, recents, onCloseApp != null) { mutableStateOf<String?>(null) }
    LaunchedEffect(armed) {
        if (armed != null) {
            delay(5000)
            armed = null
        }
    }
    fun tap(entry: DockEntry) {
        armed = null
        onAction(entry)
    }
    @Composable fun group(entries: List<DockEntry>, mod: Modifier, history: Boolean = false) {
        val state = rememberLazyListState()
        LaunchedEffect(state.isScrollInProgress) { if (state.isScrollInProgress) armed = null }
        if (history) LaunchedEffect(entries.firstOrNull()?.id) { state.scrollToItem(0) }
        val spacing = Arrangement.spacedBy(2.dp)
        val buttons: LazyListScope.() -> Unit = {
            items(entries, key = { it.id }) { entry ->
                if (entry.kind == DockKind.CLOCK) {
                    DockClock(vertical, size, clockSize) { tap(entry) }
                } else {
                    val dark = entry.kind == DockKind.AMOLED && OledShade.visible.collectAsState().value
                    val label = if (dark) "Gỡ màn đen" else if (entry.kind == DockKind.LAYOUT && editing) stringResource(R.string.dash_layout_done) else entryLabel(entry, apps)
                    val buttonShape = if (config.rounded) CircleShape else RoundedCornerShape(12.dp)
                    val pkg = entry.pkg
                    val closable = onCloseApp != null && entry.kind == DockKind.APP && pkg != null &&
                        (history || pkg in active)
                    val closing = closable && armed == entry.id
                    val description = if (pkg in active) "Đóng $label trên xe" else "Xóa $label khỏi gần đây"
                    val drag = if (entry.kind == DockKind.APP && pkg != null && onAppDrag != null)
                        appDrag(pkg, vertical) { point, drop ->
                            armed = null
                            onAppDrag(pkg, point, drop)
                        } else Modifier
                    Box(Modifier.size(size).then(drag)) {
                        Column(Modifier.size(size)
                            .background(if (dark) colors.primaryContainer else Color.Transparent)
                            .semantics { contentDescription = if (closing) description else label }
                            .carClickable(buttonShape,
                                onLongClick = if (closable) ({ armed = entry.id }) else null,
                                onLongClickLabel = if (closable) "Hiện nút đóng $label" else null
                            ) {
                                if (closing) {
                                    armed = null
                                    onCloseApp(pkg)
                                } else tap(entry)
                            }.padding(3.dp),
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            val iconSize = config.size.icon.dp * LocalCarControlScale.current.coerceIn(1f, 1.15f)
                            if (dark) Icon(Icons.Rounded.WbSunny, null, Modifier.size(iconSize), tint = colors.onPrimaryContainer)
                            else if (entry.kind == DockKind.LAYOUT && editing) Icon(Icons.Rounded.Check, null, Modifier.size(iconSize), tint = colors.primary)
                            else DockEntryIcon(entry, apps, if (entry.kind == DockKind.APP && config.rounded) size * .78f else iconSize)
                            if (!config.rounded && config.size != DockSize.SMALL) Text(label,
                                color = colors.onSurface, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (closing) {
                            Icon(Icons.Rounded.Close, null, Modifier.align(Alignment.TopEnd).size(32.dp)
                                .background(Color(0xFFD82E39), CircleShape)
                                .border(1.dp, Color.White, CircleShape).padding(4.dp), tint = Color.White)
                        } else if (entry.kind == DockKind.APP && pkg in active) {
                            Box(Modifier.align(Alignment.BottomCenter).size(12.dp, 3.dp)
                                .background(colors.primary, CircleShape))
                        }
                    }
                }
            }
        }
        if (vertical) LazyColumn(mod, state, verticalArrangement = spacing, content = buttons)
        else LazyRow(mod, state, horizontalArrangement = spacing, content = buttons)
    }
    val panel = when (config.background) {
        DockBackground.SOLID -> colors.surfaceContainerHigh
        DockBackground.GLASS -> colors.surfaceContainerHigh.copy(alpha = .86f)
        DockBackground.TRANSPARENT -> Color.Transparent
    }
    val surface = Modifier.clip(shape).background(panel)
        .then(if (config.background == DockBackground.GLASS) Modifier.background(
            Brush.linearGradient(listOf(colors.primary.copy(alpha = .12f), Color.Transparent,
                colors.tertiary.copy(alpha = .08f)))) else Modifier)
        .then(if (panel == Color.Transparent) Modifier else Modifier.border(1.dp, colors.outlineVariant.copy(alpha = .45f), shape))
    val left = extent(start)
    val right = extent(end)
    val history = extent(recents)
    val hasMusic = config.musicWidget && music != null
    val gap = 6.dp
    val gaps = (listOf(start.isNotEmpty(), hasMusic, recents.isNotEmpty(), end.isNotEmpty()).count { it } - 1).coerceAtLeast(0)
    BoxWithConstraints(modifier.padding(2.dp).then(surface).padding(2.dp), contentAlignment = Alignment.Center) {
        val usable = (if (vertical) maxHeight else maxWidth) - gap * gaps
        val limit = if (hasMusic) musicLimit(usable.value, left.value + right.value + minOf(history, size).value).dp else 0.dp
        // Give each group its actual content width when it fits, and a scrollable share otherwise.
        val available = (usable - limit).coerceAtLeast(0.dp)
        val groups = listOf(start, recents, end).count { it.isNotEmpty() }.coerceAtLeast(1)
        val historySpace = history.coerceAtMost(maxOf(minOf(size, available / groups), available - left - right))
        val space = available - historySpace
        val first = left.coerceAtMost(maxOf(space / 2, space - right))
        val last = right.coerceAtMost(maxOf(space / 2, space - left))
        if (vertical) Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (config.centered) Arrangement.spacedBy(gap, Alignment.CenterVertically) else Arrangement.SpaceBetween) {
            if (start.isNotEmpty()) group(start, Modifier.weight(first.value.coerceAtLeast(1f), fill = false))
            if (hasMusic) music?.invoke(Modifier.heightIn(max = limit).fillMaxWidth())
            if (recents.isNotEmpty()) group(recents, Modifier.height(historySpace), history = true)
            if (end.isNotEmpty()) group(end, Modifier.weight(last.value.coerceAtLeast(1f), fill = false))
        } else Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (config.centered) Arrangement.spacedBy(gap, Alignment.CenterHorizontally) else Arrangement.SpaceBetween) {
            if (start.isNotEmpty()) group(start, Modifier.weight(first.value.coerceAtLeast(1f), fill = false))
            if (hasMusic) music?.invoke(Modifier.widthIn(max = limit).fillMaxHeight())
            if (recents.isNotEmpty()) group(recents, Modifier.width(historySpace), history = true)
            if (end.isNotEmpty()) group(end, Modifier.weight(last.value.coerceAtLeast(1f), fill = false))
        }
    }
}

@Composable
private fun DockClock(vertical: Boolean, size: Dp, extent: Dp, onTap: () -> Unit) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000L - value % 60_000L)
        }
    }
    val time = remember(now) { java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(now)) }
    val date = remember(now) { java.text.SimpleDateFormat("dd/MM", java.util.Locale.US).format(java.util.Date(now)) }
    val colors = MaterialTheme.colorScheme
    val clockShape = RoundedCornerShape(14.dp)
    Column(Modifier.width(if (vertical) size else extent).height(size)
        .semantics { contentDescription = "Điều chỉnh độ sáng vùng ứng dụng" }
        .carClickable(clockShape, onClick = onTap),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(time, fontWeight = FontWeight.Bold, fontSize = if (vertical) 14.sp else 17.sp,
            lineHeight = 20.sp, color = colors.onSurface, maxLines = 1)
        Text(date, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp,
            color = colors.primary, maxLines = 1)
    }
}

// Take perpendicular drags before the scrolling list. Parallel swipes remain list gestures.
@Composable
private fun appDrag(pkg: String, vertical: Boolean, report: (Offset?, Boolean) -> Unit): Modifier {
    val latest by rememberUpdatedState(report)
    val origin = remember { mutableStateOf(Offset.Zero) }
    return Modifier.onGloballyPositioned { origin.value = it.positionInRoot() }
        .pointerInput(pkg, vertical) {
            var dragging = false
            try {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull { it.id == down.id }
                        if (change == null || event.changes.size != 1 || change.isConsumed) {
                            if (dragging) latest(null, false)
                            dragging = false
                            break
                        }
                        if (!dragging) {
                            if (!change.pressed) break
                            val delta = change.position - down.position
                            if (delta.getDistance() <= viewConfiguration.touchSlop) continue
                            val across = if (vertical) abs(delta.x) else abs(delta.y)
                            val along = if (vertical) abs(delta.y) else abs(delta.x)
                            if (along > across * 2f) break
                            dragging = true
                        }
                        change.consume()
                        latest(origin.value + change.position, !change.pressed)
                        if (!change.pressed) {
                            dragging = false
                            break
                        }
                    }
                }
            } finally {
                if (dragging) latest(null, false)
            }
        }
}
