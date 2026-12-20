package net.prototux.aare.dock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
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
    runningCount: Int = 0,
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
                DockStrip(c, apps, layoutEditing, runningCount, Modifier.align(alignment).offset { offset }.then(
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
private fun DockStrip(config: DockConfig, apps: List<WorkspaceApp>, editing: Boolean, runningCount: Int, modifier: Modifier, music: (@Composable (Modifier) -> Unit)?, onAction: (DockEntry) -> Unit) {
    val (start, end) = config.groups
    val vertical = config.position.vertical
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (config.rounded) 100.dp else 18.dp)
    val size = config.size.extent.dp * LocalCarControlScale.current.coerceIn(1f, 1.15f)
    @Composable fun group(entries: List<DockEntry>, mod: Modifier) {
        val background = when (config.background) {
            DockBackground.SOLID -> colors.surfaceContainerHigh
            DockBackground.GLASS -> colors.surfaceContainerHigh.copy(alpha = .76f)
            DockBackground.TRANSPARENT -> Color.Transparent
        }
        val sheen = if (config.background == DockBackground.GLASS) Modifier.background(
            Brush.linearGradient(listOf(colors.primary.copy(alpha = .16f), Color.Transparent,
                colors.tertiary.copy(alpha = .10f)))) else Modifier
        Box(mod.clip(shape).background(background).then(sheen)
            .then(if (config.background == DockBackground.TRANSPARENT) Modifier else Modifier.border(1.dp, colors.outlineVariant.copy(alpha = .5f), shape))
            .padding(2.dp)) {
            @Composable fun buttons() { entries.forEach { entry -> key(entry.id) {
                if (entry.kind == DockKind.CLOCK) {
                    DockClock(vertical, size) { onAction(entry) }
                } else {
                    val dark = entry.kind == DockKind.AMOLED && OledShade.visible.collectAsState().value
                    val label = if (dark) "Gỡ màn đen" else if (entry.kind == DockKind.LAYOUT && editing) stringResource(R.string.dash_layout_done) else entryLabel(entry, apps)
                    val buttonShape = if (config.rounded) CircleShape else RoundedCornerShape(12.dp)
                    Column(Modifier.size(size).clip(buttonShape)
                        .background(if (dark) colors.primaryContainer else Color.Transparent)
                        .semantics { contentDescription = label }
                        .carClickable(buttonShape) { onAction(entry) }.padding(3.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        val iconSize = config.size.icon.dp * LocalCarControlScale.current.coerceIn(1f, 1.15f)
                        if (dark) Icon(Icons.Rounded.WbSunny, null, Modifier.size(iconSize), tint = colors.onPrimaryContainer)
                        else if (entry.kind == DockKind.LAYOUT && editing) Icon(Icons.Rounded.Check, null, Modifier.size(iconSize), tint = colors.primary)
                        else if (entry.kind == DockKind.RUNNING) Box(contentAlignment = Alignment.Center) {
                            DockEntryIcon(entry, apps, iconSize)
                            Box(Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-3).dp).size(17.dp)
                                .background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                                Text("$runningCount", color = colors.onPrimary, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        } else DockEntryIcon(entry, apps, iconSize)
                        if (!config.rounded && config.size != DockSize.SMALL) Text(label,
                            color = colors.onSurface, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } } }
            // Each group scrolls independently; the second group can never steal all touch targets.
            if (vertical) Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) { buttons() }
            else Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) { buttons() }
        }
    }
    if (vertical) Column(modifier.padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (config.centered) Arrangement.Center else Arrangement.SpaceBetween) {
        if (start.isNotEmpty()) group(start, Modifier.weight(1f, fill = false))
        if (config.musicWidget && music != null) music(Modifier.weight(1.3f, fill = false).fillMaxWidth().padding(vertical = 2.dp))
        if (start.isNotEmpty() && end.isNotEmpty()) Spacer(Modifier.height(8.dp))
        if (end.isNotEmpty()) group(end, Modifier.weight(1f, fill = false))
    } else Row(modifier.padding(2.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (config.centered) Arrangement.Center else Arrangement.SpaceBetween) {
        if (start.isNotEmpty()) group(start, Modifier.weight(1f, fill = false))
        if (config.musicWidget && music != null) music(Modifier.weight(1.3f).fillMaxHeight().padding(horizontal = 6.dp))
        if (start.isNotEmpty() && end.isNotEmpty()) Spacer(Modifier.width(8.dp))
        if (end.isNotEmpty()) group(end, Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun DockClock(vertical: Boolean, size: androidx.compose.ui.unit.Dp, onTap: () -> Unit) {
    val context = LocalContext.current
    val battery by produceState("", context) {
        while (true) {
            val info = runCatching { context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
            val level = info?.getIntExtra("level", -1) ?: -1
            val scale = info?.getIntExtra("scale", 100) ?: 100
            val temp = info?.getIntExtra("temperature", Int.MIN_VALUE) ?: Int.MIN_VALUE
            value = if (scale > 0 && level in 0..scale) {
                val charging = if (info?.getIntExtra("plugged", 0) != 0) "ϟ" else ""
                val heat = if (temp in -500..1000) " · ${(temp / 10f).roundToInt()}°C" else ""
                "$charging${level * 100 / scale}%$heat"
            } else ""
            delay(30000)
        }
    }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000L - value % 60_000L)
        }
    }
    val time = remember(now) { java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(now)) }
    val date = remember(now, vertical) {
        java.text.SimpleDateFormat(if (vertical) "dd/MM" else "EEE · dd/MM", java.util.Locale("vi", "VN"))
            .format(java.util.Date(now))
    }
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Row(Modifier.width(if (vertical) size else 132.dp).height(if (vertical) 82.dp else size)
        .clip(shape).background(Brush.linearGradient(listOf(colors.primary.copy(alpha = .19f), colors.tertiary.copy(alpha = .07f))))
        .semantics { contentDescription = "Điều chỉnh độ sáng vùng ứng dụng" }
        .carClickable(shape, onClick = onTap),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(time, fontWeight = FontWeight.Bold, fontSize = if (vertical) 14.sp else 18.sp,
            lineHeight = 20.sp, color = colors.onSurface, maxLines = 1)
        Text(date, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp,
            color = colors.primary, maxLines = 1)
        if (vertical) Text(battery.substringBefore(" ·"), fontSize = 11.sp, color = colors.onSurface, maxLines = 1)
    }
    if (!vertical && battery.isNotEmpty()) {
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(battery.substringBefore(" ·"), fontSize = 13.sp, lineHeight = 16.sp, color = colors.onSurface, fontWeight = FontWeight.Bold)
            Text(battery.substringAfter(" · ", ""), fontSize = 11.sp, lineHeight = 14.sp, color = colors.onSurfaceVariant)
        }
    }
    }
}
