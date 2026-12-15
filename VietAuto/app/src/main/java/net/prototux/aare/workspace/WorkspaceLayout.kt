package net.prototux.aare.workspace

/** Shared geometry for app surfaces and the phone's layout thumbnails. */
sealed interface WorkspaceNode {
    data class Pane(val slot: Int) : WorkspaceNode
    data class Group(val horizontal: Boolean, val children: List<WorkspaceNode>, val weights: List<Float>) : WorkspaceNode
}

fun WorkspaceConfig.tree(): WorkspaceNode {
    val c = normalized()
    val p = List(c.panes) { WorkspaceNode.Pane(it) }
    fun group(horizontal: Boolean, nodes: List<WorkspaceNode>, weights: List<Float> = List(nodes.size) { 1f }) =
        WorkspaceNode.Group(horizontal, nodes, weights)
    val type = c.effectiveLayout
    if (c.panes == 1) return p[0]
    val base = when (type) {
        "rows", "columns" -> group(type == "columns", p,
            if (c.panes == 2) listOf(c.ratio, 1f - c.ratio) else List(c.panes) { 1f })
        "main_left" -> group(true, listOf(p[0], group(false, p.drop(1))), listOf(c.ratio, 1f - c.ratio))
        "main_right" -> group(true, listOf(group(false, p.take(2)), p[2]), listOf(1f - c.ratio, c.ratio))
        "main_top" -> group(false, listOf(p[0], group(true, p.drop(1))), listOf(c.ratio, 1f - c.ratio))
        "main_bottom" -> group(false, listOf(group(true, p.take(2)), p[2]), listOf(1f - c.ratio, c.ratio))
        else -> group(false, listOf(group(true, p.take(2)), group(true, p.drop(2))))
    }
    fun restore(node: WorkspaceNode, path: String): WorkspaceNode = when (node) {
        is WorkspaceNode.Pane -> node
        is WorkspaceNode.Group -> node.copy(
            children = node.children.mapIndexed { index, child -> restore(child, "$path.$index") },
            weights = c.splitWeights[c.splitKey(path)]?.takeIf { it.size == node.children.size } ?: node.weights,
        )
    }
    return restore(base, "root")
}

/** Moves just the two panes adjacent to a divider, retaining the remaining panes' area. */
fun resizeWorkspaceWeights(weights: List<Float>, boundary: Int, delta: Float, minimum: Float): List<Float> {
    require(weights.size >= 2 && boundary in 0 until weights.lastIndex)
    require(weights.all { it.isFinite() && it > 0 } && weights.sum().isFinite())
    val sum = weights.sum()
    val result = weights.map { it / sum }.toMutableList()
    if (!delta.isFinite()) return result
    val left = result[boundary]
    val right = result[boundary + 1]
    // Don't squeeze panes which were already narrower than the floor on a small display.
    val floor = minimum.takeIf { it.isFinite() }?.coerceAtLeast(0.01f) ?: 0.01f
    val leftFloor = minOf(floor, left)
    val rightFloor = minOf(floor, right)
    val shift = delta.coerceIn(leftFloor - left, right - rightFloor)
    result[boundary] = left + shift
    result[boundary + 1] = right - shift
    return result
}
