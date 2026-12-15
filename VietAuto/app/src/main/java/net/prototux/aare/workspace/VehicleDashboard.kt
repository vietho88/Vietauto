package net.prototux.aare.workspace

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.prototux.aare.car.CarData
import net.prototux.aare.host.CarRuntime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Vehicle card uses received sensors or a fresh GPS speed. Missing data stays missing. */
@Composable
fun VehicleDashboard(runtime: CarRuntime, modifier: Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val car by CarData.state.collectAsState()
    val sensor = car.speed?.takeIf { now - it.atMillis in 0..5000 }?.value?.metersPerSecond
    val location = runtime.carLocation?.takeIf { now - it.time in 0..5000 && it.hasSpeed() }
    val speed = (sensor ?: location?.speed)?.takeIf { it.isFinite() && it >= 0 }?.let { (it * 3.6).roundToInt() }
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly) {
        Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(speed?.toString() ?: "—", style = MaterialTheme.typography.displayLarge)
            Text("km/h", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 8.dp))
        }
        Canvas(Modifier.fillMaxWidth().weight(1f).heightIn(min = 40.dp, max = 140.dp)) {
            val w = size.width
            val h = size.height
            val body = Path().apply {
                moveTo(w * .08f, h * .65f); lineTo(w * .12f, h * .45f); lineTo(w * .28f, h * .4f)
                lineTo(w * .4f, h * .18f); lineTo(w * .68f, h * .18f); lineTo(w * .82f, h * .42f)
                lineTo(w * .92f, h * .5f); lineTo(w * .92f, h * .73f); lineTo(w * .08f, h * .73f); close()
            }
            drawPath(body, accent.copy(alpha = .18f))
            drawPath(body, accent, style = Stroke(2.dp.toPx()))
            drawLine(accent.copy(alpha = .6f), Offset(w * .3f, h * .43f), Offset(w * .78f, h * .43f), 2.dp.toPx())
            listOf(.26f, .76f).forEach { x ->
                drawCircle(ink, h * .115f, Offset(w * x, h * .73f))
                drawCircle(accent, h * .06f, Offset(w * x, h * .73f), style = Stroke(2.dp.toPx()))
            }
        }
        Text("VINFAST VF6", style = MaterialTheme.typography.titleMedium)
        Text(if (speed == null) "Chưa có dữ liệu tốc độ" else if (sensor != null) "Tốc độ từ xe" else "Tốc độ GPS",
            style = MaterialTheme.typography.labelSmall)
    }
}
