package net.prototux.aare.dock

import net.prototux.aare.workspace.WorkspaceConfig
import net.prototux.aare.workspace.snapshot
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DockPosition { BOTTOM, TOP, LEFT, RIGHT;
    val vertical get() = this == LEFT || this == RIGHT
}
enum class DockSize(val extent: Int, val icon: Int) { SMALL(48, 24), MEDIUM(52, 26), LARGE(58, 30), EXTRA_LARGE(64, 32) }
enum class DockBackground { SOLID, GLASS, TRANSPARENT }
enum class DockMode { PINNED, AUTO_HIDE, FLOATING }
enum class DockKind { BACK, APPS, RUNNING, LAYOUT, HOME, COMMUTE, TRIP, APP, PRESET, DIVIDER, AMOLED, CLOCK }

data class DockEntry(
    val id: String = UUID.randomUUID().toString(),
    val kind: DockKind,
    val pkg: String? = null,
    val title: String = "",
    val snapshot: WorkspaceConfig? = null,
)

/** One ordered divider is also draggable; everything after it belongs to the second group. */
data class DockConfig(
    val enabled: Boolean = true,
    val position: DockPosition = DockPosition.BOTTOM,
    val size: DockSize = DockSize.MEDIUM,
    val background: DockBackground = DockBackground.SOLID,
    val rounded: Boolean = true,
    val centered: Boolean = false,
    val mode: DockMode = DockMode.PINNED,
    val floatX: Float = .95f,
    val floatY: Float = .7f,
    val entries: List<DockEntry> = defaults(),
    val musicWidget: Boolean = false,
) {
    fun normalized(): DockConfig {
        val ids = HashSet<String>()
        val builtins = HashSet<DockKind>()
        val clean = entries.take(40).mapNotNull { e ->
            if (e.id.isBlank() || e.id.length > 100 || !ids.add(e.id)) return@mapNotNull null
            if (e.kind !in listOf(DockKind.APP, DockKind.PRESET) && !builtins.add(e.kind)) return@mapNotNull null
            when (e.kind) {
                DockKind.APP -> e.takeIf { validPackage(it.pkg) }?.copy(snapshot = null, title = e.title.take(60))
                DockKind.PRESET -> e.snapshot?.snapshot()?.takeIf { c ->
                    c.packages.take(c.panes).any { it != null } && c.packages.filterNotNull().all { validPackage(it) || it == WorkspaceConfig.DASHBOARD }
                }?.let { e.copy(pkg = null, title = e.title.trim().take(60), snapshot = it) }
                else -> e.copy(pkg = null, title = "", snapshot = null)
            }
        }.toMutableList()
        var shortcuts = 0
        val bounded = clean.filter { it.kind == DockKind.DIVIDER || shortcuts++ < 32 }.toMutableList()
        if (bounded.none { it.kind == DockKind.DIVIDER }) {
            val dividerId = generateSequence("divider") { "_${it}" }.first { id -> bounded.none { it.id == id } }
            bounded += DockEntry(dividerId, DockKind.DIVIDER)
        }
        return copy(floatX = floatX.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: .95f,
            floatY = floatY.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: .7f, entries = bounded)
    }

    val groups: Pair<List<DockEntry>, List<DockEntry>> get() {
        val clean = normalized().entries
        val pivot = clean.indexOfFirst { it.kind == DockKind.DIVIDER }
        return clean.take(pivot) to clean.drop(pivot + 1)
    }

    fun move(id: String, delta: Int): DockConfig {
        val list = normalized().entries.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return this
        val target = (from + delta).coerceIn(0, list.lastIndex)
        list.add(target, list.removeAt(from))
        return copy(entries = list).normalized()
    }

    fun crossDivider(id: String): DockConfig {
        val list = normalized().entries.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        val divider = list.indexOfFirst { it.kind == DockKind.DIVIDER }
        if (from < 0 || from == divider) return this
        val entry = list.removeAt(from)
        val pivot = list.indexOfFirst { it.kind == DockKind.DIVIDER }
        list.add(if (from < divider) pivot + 1 else pivot, entry)
        return copy(entries = list).normalized()
    }

    fun remove(id: String) = copy(entries = entries.filterNot { it.id == id && it.kind != DockKind.DIVIDER }).normalized()

    fun toJson(): String = normalized().let { c -> JSONObject()
        .put("utilitiesVersion", 2).put("enabled", c.enabled).put("position", c.position.name).put("size", c.size.name)
        .put("background", c.background.name).put("rounded", c.rounded).put("centered", c.centered).put("musicWidget", c.musicWidget)
        .put("mode", c.mode.name).put("x", c.floatX.toDouble()).put("y", c.floatY.toDouble())
        .put("entries", JSONArray().also { array -> c.entries.forEach { e -> array.put(JSONObject()
            .put("id", e.id).put("kind", e.kind.name).put("pkg", e.pkg ?: "").put("title", e.title)
            .apply { e.snapshot?.let { put("workspace", JSONObject(it.toJson())) } }) } }).toString() }

    companion object {
        const val KEY = "vf6_dock_v1"
        const val HIDE_AFTER_MS = 5_000L
        fun validPackage(pkg: String?) = pkg != null && pkg.length <= 250 && pkg.matches(Regex("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+"))
        fun defaults() = listOf(DockEntry("back", DockKind.BACK), DockEntry("apps", DockKind.APPS),
            DockEntry("running", DockKind.RUNNING), DockEntry("layout", DockKind.LAYOUT), DockEntry("divider", DockKind.DIVIDER),
            DockEntry("amoled", DockKind.AMOLED), DockEntry("clock", DockKind.CLOCK), DockEntry("commute", DockKind.COMMUTE), DockEntry("trip", DockKind.TRIP), DockEntry("home", DockKind.HOME))
        fun parse(json: String?): DockConfig = runCatching {
            if (json == null || json.length > 96 * 1024) return DockConfig()
            val o = JSONObject(json)
            val a = o.optJSONArray("entries")
            val entries = if (a == null) defaults() else (0 until minOf(a.length(), 40)).mapNotNull { i ->
                val e = a.optJSONObject(i) ?: return@mapNotNull null
                val kind = enumValues<DockKind>().firstOrNull { it.name == e.optString("kind") } ?: return@mapNotNull null
                DockEntry(e.optString("id"), kind, e.optString("pkg").takeIf { it.isNotEmpty() }, e.optString("title"),
                    e.optJSONObject("workspace")?.let { WorkspaceConfig.parse(it.toString()) })
            }
            // Upgrade existing docks once without displacing a shortcut or undoing later removals.
            val upgraded = entries.toMutableList()
            if (!o.has("utilitiesVersion")) {
                var index = upgraded.indexOfFirst { it.kind == DockKind.DIVIDER } + 1
                for (entry in defaults().filter { it.kind == DockKind.AMOLED || it.kind == DockKind.CLOCK }) {
                    if (upgraded.count { it.kind != DockKind.DIVIDER } >= 32) break
                    if (upgraded.none { it.kind == entry.kind || it.id == entry.id }) upgraded.add(index++, entry)
                }
            }
            if (o.optInt("utilitiesVersion") < 2 && upgraded.none { it.kind == DockKind.RUNNING } &&
                upgraded.count { it.kind != DockKind.DIVIDER } < 32) {
                val index = upgraded.indexOfFirst { it.kind == DockKind.APPS } + 1
                val id = generateSequence("running") { "_$it" }.first { key -> upgraded.none { it.id == key } }
                upgraded.add(index, DockEntry(id, DockKind.RUNNING))
            }
            DockConfig(o.optBoolean("enabled", true), pick(o, "position", DockPosition.BOTTOM),
                pick(o, "size", DockSize.MEDIUM), pick(o, "background", DockBackground.SOLID),
                o.optBoolean("rounded", true), o.optBoolean("centered"), pick(o, "mode", DockMode.PINNED),
                o.optDouble("x", .95).toFloat(), o.optDouble("y", .7).toFloat(), upgraded, o.optBoolean("musicWidget", false)).normalized()
        }.getOrDefault(DockConfig())
        private inline fun <reified T : Enum<T>> pick(o: JSONObject, key: String, default: T): T =
            enumValues<T>().firstOrNull { it.name == o.optString(key) } ?: default
    }
}
