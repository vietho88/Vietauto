package net.prototux.aare.workspace

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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

/** Keep the gutter stable when handles are enabled, so editing does not resize every display. */
internal fun workspaceSpacing(gap: Dp, interactive: Boolean): Dp =
    gap

/** Centre the touch target on the seam, keeping it inside the group on small nested splits. */
internal fun workspaceHandleStart(position: Dp, spacing: Dp, target: Dp, length: Dp): Dp =
    (position + (spacing - target) / 2).coerceIn(0.dp, (length - target).coerceAtLeast(0.dp))

/** Keep a mounted surface with its identity when siblings exchange positions. Group keys
 * and unassigned slots use the local index, which cannot collide with string pane IDs. */
internal fun workspaceChildKey(child: WorkspaceNode, index: Int, paneKeys: List<String?>): Any =
    (child as? WorkspaceNode.Pane)?.let { paneKeys.getOrNull(it.slot) } ?: index

@Composable
fun WorkspaceGeometry(
    node: WorkspaceNode,
    modifier: Modifier,
    gap: Dp = 8.dp,
    onResize: ((String, List<Float>) -> Unit)? = null,
    path: String = "root",
    paneKeys: List<String?> = emptyList(),
    zoom: Int? = null,
    pane: @Composable (Int, Modifier) -> Unit,
) {
    when (node) {
        is WorkspaceNode.Pane -> pane(node.slot, modifier)
        is WorkspaceNode.Group -> BoxWithConstraints(modifier.clipToBounds()) {
            val interactive = onResize != null
            val spacing = workspaceSpacing(gap, interactive)
            val length = if (node.horizontal) maxWidth else maxHeight
            val usable = (length - spacing * (node.children.size - 1)).coerceAtLeast(1.dp)
            val density = LocalDensity.current
            val usablePx = with(density) { usable.toPx() }
            val minimum = ((if (node.horizontal) 140.dp else 96.dp) / usable).coerceAtMost(0.6f / node.children.size)
            val weights = node.weights.map { it / node.weights.sum() }
            var draft by remember(path, weights, interactive, zoom, usablePx) { mutableStateOf<List<Float>?>(null) }
            val child: @Composable (Int, Modifier) -> Unit = { index, mod ->
                WorkspaceGeometry(node.children[index], mod, gap, onResize, "$path.$index", paneKeys, zoom, pane)
            }
            // Retain every composition during zoom. Place the other surfaces outside
            // the clipped group, keeping their normal sizes and helper connections.
            val full = node.children.indexOfFirst { it.includes(zoom) }
            node.children.forEachIndexed { index, nodeChild ->
                val before = weights.take(index).sum()
                val start = usable * before + spacing * index
                val end = if (index == node.children.lastIndex) length else usable * (before + weights[index]) + spacing * index
                val extent = with(density) { (end.roundToPx() - start.roundToPx()).coerceAtLeast(0).toDp() }
                val offset = if (full < 0) start else if (index == full) 0.dp else length
                val span = if (index == full) length else extent
                key(workspaceChildKey(nodeChild, index, paneKeys)) {
                    val frame = if (node.horizontal) Modifier.offset(x = offset).width(span).fillMaxHeight()
                        else Modifier.offset(y = offset).height(span).fillMaxWidth()
                    // Preview on the GPU. The helper receives the final dimensions only on release.
                    child(index, frame.graphicsLayer {
                        val next = draft
                        val shift = if (next == null) 0f else (next.take(index).sum() - before) * usablePx
                        val ratio = if (next == null || weights[index] <= 0f) 1f else next[index] / weights[index]
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = if (node.horizontal) shift else 0f
                        translationY = if (node.horizontal) 0f else shift
                        scaleX = if (node.horizontal) ratio else 1f
                        scaleY = if (node.horizontal) 1f else ratio
                    })
                }
            }
            if (interactive && zoom == null) repeat(node.children.lastIndex) { boundary ->
                var drag by remember(path, weights, boundary) { mutableStateOf<Float?>(null) }
                val latestResize by rememberUpdatedState(onResize)
                val preview = draft ?: weights
                val position = usable * preview.take(boundary + 1).sum() + spacing * boundary
                val target = if (spacing == 0.dp) 48.dp else spacing.coerceAtLeast(40.dp)
                val start = workspaceHandleStart(position, spacing, target, length)
                val description = stringResource(R.string.workspace_drag_divider, boundary + 1, boundary + 2)
                val handle = Modifier
                    .offset { if (node.horizontal) IntOffset(start.roundToPx(), 0) else IntOffset(0, start.roundToPx()) }
                    .then(if (node.horizontal) Modifier.width(target).fillMaxHeight() else Modifier.height(target).fillMaxWidth())
                    .semantics { contentDescription = description }
                    .carAdjustable(RoundedCornerShape(8.dp), vertical = !node.horizontal) { step ->
                        latestResize.invoke(path, resizeWorkspaceWeights(weights, boundary, step * 0.05f, minimum))
                    }
                    .pointerInput(path, weights, boundary) {
                        detectTapGestures(onDoubleTap = {
                            latestResize.invoke(path, equalPair(weights, boundary))
                        })
                    }
                    .pointerInput(path, node.horizontal, weights, boundary, usablePx) {
                        detectDragGestures(
                            onDragStart = { drag = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                drag = (drag ?: 0f) + (if (node.horizontal) amount.x else amount.y) / usablePx
                                draft = resizeWorkspaceWeights(weights, boundary, drag ?: 0f, minimum)
                            },
                            // App surfaces resize once when released, avoiding repeated display
                            // recreation while the handle follows the finger.
                            onDragEnd = {
                                drag?.let { latestResize.invoke(path, resizeWorkspaceWeights(weights, boundary, it, minimum)) }
                                draft = null
                                drag = null
                            },
                            onDragCancel = { draft = null; drag = null },
                        )
                    }
                Box(handle, contentAlignment = Alignment.Center) {
                    // In edit mode give the small grip contrast against either a dark or light app.
                    val grip = if (node.horizontal) Modifier.width(12.dp).height(56.dp)
                        else Modifier.height(12.dp).width(56.dp)
                    val shape = RoundedCornerShape(8.dp)
                    Box((if (node.horizontal) Modifier.width(1.dp).fillMaxHeight() else Modifier.height(1.dp).fillMaxWidth())
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .3f)))
                    Box(grip.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape), contentAlignment = Alignment.Center) {
                        val line = if (drag != null) 5.dp else 3.dp
                        Box((if (node.horizontal) Modifier.width(line).fillMaxHeight(0.8f)
                            else Modifier.height(line).fillMaxWidth(0.8f))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (drag != null) 1f else .55f), shape))
                    }
                }
            }
        }
    }
}
