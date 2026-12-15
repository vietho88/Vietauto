package net.prototux.aare.workspace

import org.json.JSONArray
import org.json.JSONObject

/** Saved, ordered app slots. Hidden slots survive a temporary switch to fewer panes. */
data class WorkspaceConfig(
    val panes: Int = 2,
    val ratio: Float = 0.6f,
    val packages: List<String?> = List(4) { null },
    val layout: String = "auto",
    val splitWeights: Map<String, List<Float>> = emptyMap(),
) {
    fun normalized(): WorkspaceConfig {
        val seen = HashSet<String>()
        return copy(
            panes = panes.coerceIn(1, 4),
            ratio = ratio.takeIf { it in RATIOS } ?: 0.6f,
            packages = List(4) { i -> packages.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() && seen.add(it) } },
            layout = layout.takeIf { it == "auto" || it in layoutsFor(panes.coerceIn(1, 4)) } ?: "auto",
            splitWeights = splitWeights.entries.filter { (key, weights) ->
                key.matches(Regex("[2-4]:(columns|rows|main_left|main_right|main_top|main_bottom|grid):root(\\.[0-3]){0,2}")) &&
                    weights.size in 2..4 && weights.all { it.isFinite() && it > 0f && it <= 1f } &&
                    weights.sum().let { it.isFinite() && it > 0f }
            }.take(64).associate { it.key to it.value.map { value -> value / it.value.sum() } },
        )
    }

    val effectiveLayout: String get() = if (layout == "auto") when (panes) {
        3 -> "main_left"
        4 -> "grid"
        else -> "columns"
    } else layout

    fun hasVisibleBuiltIn(): Boolean = packages.take(panes).any(::isBuiltIn)

    fun splitKey(path: String) = "$panes:$effectiveLayout:$path"

    fun resize(path: String, weights: List<Float>): WorkspaceConfig =
        copy(splitWeights = splitWeights + (splitKey(path) to weights)).normalized()

    fun withRatio(value: Float): WorkspaceConfig =
        copy(ratio = value, splitWeights = splitWeights - splitKey("root")).normalized()

    fun resetSizes(): WorkspaceConfig =
        copy(splitWeights = splitWeights.filterKeys { !it.startsWith("$panes:$effectiveLayout:") })

    /** Selecting an app already in another slot swaps them, never launching it twice. */
    fun select(slot: Int, pkg: String?): WorkspaceConfig {
        require(slot in 0..3)
        val clean = normalized()
        val target = pkg?.trim()?.takeIf { it.isNotEmpty() }
        val next = clean.packages.toMutableList()
        val previous = next.indexOf(target).takeIf { target != null && it >= 0 && it != slot }
        if (previous != null) next[previous] = next[slot]
        next[slot] = target
        return clean.copy(packages = next).normalized()
    }

    fun toJson(): String = normalized().let { config ->
        JSONObject().put("panes", config.panes).put("ratio", config.ratio.toDouble()).put("layout", config.layout)
            .put("packages", JSONArray().also { array -> config.packages.forEach { array.put(it ?: JSONObject.NULL) } })
            .put("splits", JSONObject().also { obj -> config.splitWeights.forEach { (key, weights) -> obj.put(key, JSONArray(weights)) } })
            .toString()
    }

    companion object {
        val RATIOS = listOf(0.5f, 0.6f, 0.7f)
        const val DASHBOARD = "@vf6-dashboard"
        const val GUIDANCE = "@vf6-guidance"

        /** Built-ins use reserved IDs in the existing JSON; they are never phone packages. */
        fun isBuiltIn(slot: String?): Boolean = slot == DASHBOARD || slot == GUIDANCE
        fun isPhoneApp(slot: String?): Boolean = slot != null && !isBuiltIn(slot)
        fun mayShowPhoneApp(slot: String?, launcherReady: Boolean): Boolean = launcherReady && isPhoneApp(slot)
        fun layoutsFor(count: Int): List<String> = when (count) {
            1 -> listOf("columns")
            2 -> listOf("columns", "rows")
            3 -> listOf("columns", "rows", "main_left", "main_right", "main_top", "main_bottom")
            else -> listOf("grid", "columns", "rows")
        }
        fun parse(json: String?): WorkspaceConfig = runCatching {
            val obj = JSONObject(json ?: return WorkspaceConfig())
            val array = obj.optJSONArray("packages")
            val splits = obj.optJSONObject("splits")
            val weights = splits?.keys()?.asSequence()?.take(64)?.mapNotNull { key ->
                val values = splits.optJSONArray(key) ?: return@mapNotNull null
                if (values.length() !in 2..4) return@mapNotNull null
                key to List(values.length()) { values.optDouble(it, Double.NaN).toFloat() }
            }?.toMap().orEmpty()
            WorkspaceConfig(obj.optInt("panes", 2), obj.optDouble("ratio", 0.6).toFloat(),
                List(4) { i -> array?.optString(i)?.takeUnless { it == "null" } }, obj.optString("layout", "auto"), weights).normalized()
        }.getOrDefault(WorkspaceConfig())
    }
}
