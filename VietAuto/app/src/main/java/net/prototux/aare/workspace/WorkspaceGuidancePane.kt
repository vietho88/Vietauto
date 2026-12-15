package net.prototux.aare.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.host.templates.CarFormat
import net.prototux.aare.host.templates.maneuverVector
import net.prototux.aare.mirror.KNOWN_NAVIGATION
import net.prototux.aare.notify.PhoneGuidance
import net.prototux.aare.ui.car.CarUiState

/**
 * A read-only built-in pane: existing permitted guidance, no full map, hosted activity,
 * notification access request, captured pixels or clickable navigation targets.
 */
@Composable
internal fun WorkspaceGuidancePane(state: CarUiState, modifier: Modifier) {
    val trip = state.trip
    val step = trip?.steps?.firstOrNull()
    val hosted = if (step == null || trip == null) null else WorkspaceGuidance.current(
        distance = trip.stepTravelEstimates.firstOrNull()?.remainingDistance
            ?.takeIf { it.displayDistance.isFinite() && it.displayDistance >= 0 }
            ?.let { CarFormat.distance(it.displayDistance, it.displayUnit) },
        instruction = (step.cue ?: step.road ?: trip.currentRoad)?.toString(),
        maneuver = step.maneuver?.type,
    )
    // These phone notifications already pass the existing guidance reader. Limit this new pane to
    // known navigation packages, not every app that self-declares a navigation notification.
    val phone = state.phoneGuidance?.takeIf { it.packageName in KNOWN_NAVIGATION }
    val phoneDistance = phone?.distance?.let { d ->
        val unit = when (d.unit) {
            PhoneGuidance.DistanceUnit.METERS -> "m"
            PhoneGuidance.DistanceUnit.KILOMETERS -> "km"
            PhoneGuidance.DistanceUnit.MILES -> "mi"
            PhoneGuidance.DistanceUnit.FEET -> "ft"
            PhoneGuidance.DistanceUnit.YARDS -> "yd"
        }
        "${d.display} $unit"
    }
    val current = visibleWorkspaceGuidance(hosted, phone?.let {
        WorkspaceGuidance.current(phoneDistance, it.instruction.ifBlank { it.primary })
    })

    BoxWithConstraints(modifier.padding(12.dp), contentAlignment = Alignment.Center) {
        val compact = maxHeight < 140.dp || maxWidth < 180.dp
        val showIcon = maxHeight >= 85.dp
        val colors = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp, Alignment.CenterVertically)) {
            if (showIcon) Icon(current?.maneuver?.let(::maneuverVector) ?: Icons.Rounded.Route,
                contentDescription = null, modifier = Modifier.size(if (compact) 24.dp else 44.dp),
                tint = if (current == null) colors.onSurfaceVariant else colors.primary)
            if (current == null) {
                Text(stringResource(R.string.workspace_guidance_empty), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            } else {
                current.distance?.let { distance ->
                    Text(distance, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                        color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                current.instruction?.let { instruction ->
                    Text(instruction, modifier = Modifier.fillMaxWidth(), maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
