package net.prototux.aare.workspace

internal fun WorkspaceNode.includes(slot: Int?): Boolean = when (this) {
    is WorkspaceNode.Pane -> slot == this.slot
    is WorkspaceNode.Group -> slot != null && children.any { it.includes(slot) }
}

internal fun equalPair(weights: List<Float>, boundary: Int): List<Float> {
    if (boundary !in 0 until weights.lastIndex) return weights
    val half = (weights[boundary] + weights[boundary + 1]) / 2
    return weights.mapIndexed { i, w -> if (i == boundary || i == boundary + 1) half else w }
}

internal fun <T> List<T>.exchange(a: Int, b: Int): List<T> =
    if (a == b || a !in indices || b !in indices) this
    else toMutableList().also { it[a] = this[b]; it[b] = this[a] }

internal fun WorkspaceNode.hasDividerAbove(slot: Int): Boolean = when (this) {
    is WorkspaceNode.Pane -> false
    is WorkspaceNode.Group -> {
        val index = children.indexOfFirst { it.includes(slot) }
        index >= 0 && ((!horizontal && index > 0) || children[index].hasDividerAbove(slot))
    }
}
