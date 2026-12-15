package net.prototux.aare.workspace

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.ui.car.carAdjustable

@Composable
fun WorkspaceGeometry(
    node: WorkspaceNode,
    modifier: Modifier,
    gap: Dp = 8.dp,
    onResize: ((String, List<Float>) -> Unit)? = null,
    path: String = "root",
    pane: @Composable (Int, Modifier) -> Unit,
) {
    when (node) {
        is WorkspaceNode.Pane -> pane(node.slot, modifier)
        is WorkspaceNode.Group -> BoxWithConstraints(modifier) {
            val interactive = onResize != null
            val spacing = if (interactive) 28.dp else gap
            val length = if (node.horizontal) maxWidth else maxHeight
            val usable = (length - spacing * (node.children.size - 1)).coerceAtLeast(1.dp)
            val density = LocalDensity.current
            val usablePx = with(density) { usable.toPx() }
            val minimum = ((if (node.horizontal) 140.dp else 96.dp) / usable).coerceAtMost(0.6f / node.children.size)
            val weights = node.weights.map { it / node.weights.sum() }
            val child: @Composable (Int, Modifier) -> Unit = { index, mod ->
                WorkspaceGeometry(node.children[index], mod, gap, onResize, "$path.$index", pane)
            }
            if (node.horizontal) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                node.children.indices.forEach { index -> child(index, Modifier.weight(weights[index]).fillMaxHeight()) }
            } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(spacing)) {
                node.children.indices.forEach { index -> child(index, Modifier.weight(weights[index]).fillMaxWidth()) }
            }
            if (interactive) repeat(node.children.lastIndex) { boundary ->
                var drag by remember(path, weights, boundary) { mutableStateOf<Float?>(null) }
                val latestResize by rememberUpdatedState(onResize)
                val preview = drag?.let { resizeWorkspaceWeights(weights, boundary, it, minimum) } ?: weights
                val position = usable * preview.take(boundary + 1).sum() + spacing * boundary
                val description = stringResource(R.string.workspace_drag_divider, boundary + 1, boundary + 2)
                val handle = Modifier
                    .offset { if (node.horizontal) IntOffset(position.roundToPx(), 0) else IntOffset(0, position.roundToPx()) }
                    .then(if (node.horizontal) Modifier.width(spacing).fillMaxHeight() else Modifier.height(spacing).fillMaxWidth())
                    .semantics { contentDescription = description }
                    .carAdjustable(RoundedCornerShape(8.dp), vertical = !node.horizontal) { step ->
                        latestResize?.invoke(path, resizeWorkspaceWeights(weights, boundary, step * 0.05f, minimum))
                    }
                    .pointerInput(path, node.horizontal, weights, boundary, usablePx) {
                        detectDragGestures(
                            onDragStart = { drag = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                drag = (drag ?: 0f) + (if (node.horizontal) amount.x else amount.y) / usablePx
                            },
                            // App surfaces resize once when released, avoiding repeated display
                            // recreation while the handle follows the finger.
                            onDragEnd = {
                                drag?.let { latestResize?.invoke(path, resizeWorkspaceWeights(weights, boundary, it, minimum)) }
                                drag = null
                            },
                            onDragCancel = { drag = null },
                        )
                    }
                Box(handle, contentAlignment = Alignment.Center) {
                    Box((if (node.horizontal) Modifier.width(if (drag != null) 6.dp else 4.dp).fillMaxHeight(0.3f)
                        else Modifier.height(if (drag != null) 6.dp else 4.dp).fillMaxWidth(0.3f))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (drag != null) 1f else 0.7f), RoundedCornerShape(6.dp)))
                }
            }
        }
    }
}
