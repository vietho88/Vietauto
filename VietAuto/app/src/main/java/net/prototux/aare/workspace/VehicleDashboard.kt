package net.prototux.aare.workspace

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.prototux.aare.car.CarData
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.ui.car.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

internal fun trackTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    val minutes = seconds / 60
    val clock = (seconds % 60).toString().padStart(2, '0')
    return if (minutes < 60) "$minutes:$clock"
        else "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}:$clock"
}

internal fun validSpeed(mps: Float?, age: Long): Float? =
    mps?.takeIf { age in 0..5000 && it.isFinite() && it >= 0 }

@Composable
private fun speedReading(runtime: CarRuntime, now: Long): Pair<Int?, Boolean> {
    val car by CarData.state.collectAsState()
    val sensor = car.speed?.let { validSpeed(it.value.metersPerSecond.toFloat(), now - it.atMillis) }
    val gps = runtime.carLocation?.takeIf { it.hasSpeed() }?.let { validSpeed(it.speed, now - it.time) }
    return (sensor ?: gps)?.let { (it * 3.6f).roundToInt() } to (sensor != null)
}

@Composable
internal fun MapSpeed(runtime: CarRuntime, editable: Boolean) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) { delay(500); value = System.currentTimeMillis() }
    }
    val speed = speedReading(runtime, now).first
    val store = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("workspace_home", 0)
    var x by remember { mutableFloatStateOf(store.getFloat("speedX", .04f)) }
    var y by remember { mutableFloatStateOf(store.getFloat("speedY", .7f)) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(5.dp)) {
        val diameter = minOf(54.dp, maxWidth, maxHeight)
        val side = with(androidx.compose.ui.platform.LocalDensity.current) { diameter.roundToPx() }
        val dx = (constraints.maxWidth - side).coerceAtLeast(0)
        val dy = (constraints.maxHeight - side).coerceAtLeast(0)
        val move = if (!editable) Modifier else Modifier.pointerInput(dx, dy) {
            detectDragGestures(onDragEnd = {
                store.edit().putFloat("speedX", x).putFloat("speedY", y).apply()
            }) { change, delta ->
                change.consume()
                if (dx > 0) x = (x + delta.x / dx).coerceIn(0f, 1f)
                if (dy > 0) y = (y + delta.y / dy).coerceIn(0f, 1f)
            }
        }
        Column(Modifier.offset { IntOffset((x * dx).roundToInt(), (y * dy).roundToInt()) }
            .size(diameter).background(Color(0xE6192331), CircleShape).then(move),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(speed?.toString() ?: "—", color = Color.White, fontSize = 19.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
            Text("km/h", color = Color.White, fontSize = 11.sp, lineHeight = 13.sp)
        }
    }
}

@Composable
fun VehicleDashboard(runtime: CarRuntime, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val now by produceState(System.currentTimeMillis()) {
        while (true) { value = System.currentTimeMillis(); delay(1000) }
    }
    val (speed, fromSensor) = speedReading(runtime, now)
    val locale = remember { Locale("vi", "VN") }
    val clock = remember { SimpleDateFormat("HH:mm", locale) }
    val date = remember { SimpleDateFormat("EEE, dd/MM", locale) }
    var musicOnly by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier.background(Brush.linearGradient(listOf(colors.primaryContainer.copy(alpha=.42f),
        colors.surface, colors.tertiaryContainer.copy(alpha=.25f)))).padding(horizontal=12.dp, vertical=8.dp)) {
        val availableWidth = maxWidth
        val wide = availableWidth >= 460.dp
        val compact = maxHeight < 222.dp && !wide
        val tall = maxHeight >= 302.dp
        val showMusic = musicOnly || compact
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().height(42.dp).padding(top=15.dp, end=46.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(clock.format(Date(now)), fontSize=21.sp, fontWeight=FontWeight.Bold, maxLines=1)
                if (compact) Text("${speed ?: "—"} km/h", fontWeight=FontWeight.Bold, style=MaterialTheme.typography.labelMedium)
                else if (availableWidth >= 330.dp) Text(date.format(Date(now)), style=MaterialTheme.typography.labelMedium)
                Spacer(Modifier.weight(1f))
                if (availableWidth >= 300.dp && runtime.ui.weatherInBar) WeatherChip(runtime.ui.weather)
                if (availableWidth >= 430.dp) PhoneStatusIcons(runtime.ui.chrome)
            }
            @Composable fun instruments(mod: Modifier) {
                Box(mod, contentAlignment=Alignment.Center) {
                    if (wide || tall) Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                        val diameter = size.minDimension
                        val origin = androidx.compose.ui.geometry.Offset((size.width-diameter)/2, (size.height-diameter)/2)
                        val arc = androidx.compose.ui.geometry.Size(diameter, diameter)
                        val stroke = Stroke(5.dp.toPx(), cap=StrokeCap.Round)
                        drawArc(colors.primary.copy(alpha=.15f),145f,250f,false,origin,arc,style=stroke)
                        if (speed != null) drawArc(colors.primary,145f,250f*(speed/160f).coerceIn(0f,1f),false,origin,arc,style=stroke)
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            Text(speed?.toString() ?: "—", fontSize=if (tall || wide) 36.sp else 24.sp,
                                fontWeight=FontWeight.Bold, color=colors.onSurface)
                            Text("km/h", style=MaterialTheme.typography.labelSmall)
                        }
                        if (tall || wide) Text(when {
                            fromSensor -> "Từ xe"
                            speed != null -> "GPS"
                            else -> "Chờ tốc độ"
                        }, style=MaterialTheme.typography.labelSmall, color=colors.primary)
                    }
                }
            }
            @Composable fun music(mod: Modifier) {
                DashboardPlayer(runtime, mod, musicOnly, !compact) { musicOnly = !musicOnly }
            }
            if (showMusic) music(Modifier.weight(1f).fillMaxWidth())
            else if (wide) Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                instruments(Modifier.weight(.38f).fillMaxHeight())
                music(Modifier.weight(.62f).fillMaxHeight())
            } else {
                instruments(Modifier.weight(1f).fillMaxWidth())
                music(Modifier.height(if (tall) 154.dp else 112.dp).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun DashboardPlayer(runtime: CarRuntime, modifier: Modifier, expanded: Boolean, canExpand: Boolean, toggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val song = runtime.ui.nowPlaying
    val source = runtime.ui.app(song?.appId)?.label ?: when (song?.appId) {
        "media:com.google.android.apps.youtube.music" -> "YouTube Music"
        "media:com.spotify.music" -> "Spotify"
        else -> "Âm nhạc"
    }
    val art = song?.art?.takeUnless { it.isRecycled }
    val shape = RoundedCornerShape(22.dp)
    BoxWithConstraints(modifier.clip(shape).background(colors.surfaceContainerHigh).padding(horizontal=10.dp, vertical=4.dp)) {
        val availableWidth = maxWidth
        val roomy = maxHeight >= 136.dp
        val tiny = maxHeight < 86.dp
        val largeArt = maxHeight >= 238.dp
        val duration = song?.durationMs ?: 0L
        val progress by produceState(0f, song) {
            value = 0f
            if (song == null || duration <= 0) return@produceState
            do {
                value = mediaProgress(song.positionMs, duration, song.playing, song.updatedAtMs, SystemClock.elapsedRealtime())
                if (!song.playing) break
                delay(1000)
            } while (true)
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.SpaceEvenly) {
            if (!tiny) Row(Modifier.fillMaxWidth().carClickable(shape, enabled=canExpand, onClick=toggle),
                verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(when { largeArt -> 88.dp; roomy -> 54.dp; else -> 36.dp })
                    .clip(RoundedCornerShape(12.dp)).background(colors.primaryContainer), contentAlignment=Alignment.Center) {
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale=ContentScale.Crop)
                    else Icon(Icons.Rounded.MusicNote, null, tint=colors.onPrimaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    if (roomy) Text(source, color=colors.primary, fontSize=11.sp, lineHeight=14.sp, maxLines=1)
                    Text(song?.title?.ifBlank { source } ?: "Chưa phát nhạc", fontWeight=FontWeight.SemiBold,
                        fontSize=if (largeArt) 19.sp else 15.sp, lineHeight=19.sp, maxLines=if (largeArt) 2 else 1, overflow=TextOverflow.Ellipsis)
                    Text(song?.subtitle ?: "Phát nhạc trên điện thoại", color=colors.onSurfaceVariant,
                        fontSize=12.sp, lineHeight=15.sp, maxLines=1, overflow=TextOverflow.Ellipsis)
                }
                if (canExpand && availableWidth > 195.dp) Icon(if (expanded) Icons.Rounded.Close else Icons.Rounded.ExpandMore,
                    if (expanded) "Thu gọn" else "Mở rộng thẻ nhạc", tint=colors.primary)
            }
            if (duration > 0 && !tiny) Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if (roomy) Text(trackTime((progress*duration).toLong()), fontSize=11.sp, lineHeight=14.sp)
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(colors.primary.copy(alpha=.16f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(colors.primary))
                }
                if (roomy) Text(trackTime(duration), fontSize=11.sp, lineHeight=14.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceEvenly, verticalAlignment=Alignment.CenterVertically) {
                @Composable fun button(icon: ImageVector, label: String, highlight: Boolean = false, action: () -> Unit) {
                    Box(Modifier.weight(1f, fill=false).size(48.dp).clip(CircleShape)
                        .background(if (highlight) colors.primary else colors.surfaceContainerHighest)
                        .carClickable(CircleShape, enabled=song != null, onClick=action), contentAlignment=Alignment.Center) {
                        val tint = if (highlight) colors.onPrimary else colors.onSurface
                        Icon(icon, label, tint=if (song == null) tint.copy(alpha=.4f) else tint)
                    }
                }
                button(Icons.Rounded.SkipPrevious,"Bài trước") { runtime.actions.mediaPrevious() }
                val playing = song?.playing == true
                button(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing) "Tạm dừng" else "Phát",true) { runtime.actions.mediaPlayPause() }
                button(Icons.Rounded.SkipNext,"Bài sau") { runtime.actions.mediaNext() }
            }
        }
    }
}
