package net.prototux.aare.diagnostics

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A small, opt-in incident recorder alongside the existing support journal. It accepts only
 * SupportEvent values: not error messages, stack traces, app identities or connection details.
 * The rolling context is memory-only; only actual incidents create saved context.
 */
internal class SupportIncidents(
    initiallyEnabled: Boolean,
    saved: String,
    private val build: Int,
    private val elapsedNow: () -> Long,
    private val wallNow: () -> Long,
    private val persist: (enabled: Boolean, rows: String, synchronous: Boolean) -> Boolean,
) {
    private data class EventAt(val event: SupportEvent, val ms: Long)
    private data class Incident(
        val time: Long,
        val build: Int,
        val trigger: SupportEvent,
        val context: MutableList<EventAt>, // Offsets from trigger on the monotonic clock.
    ) {
        fun encode(): String = "$time|$build|${trigger.name}|" +
            context.joinToString(";") { "${it.ms},${it.event.name}" }
    }
    private data class Active(val start: Long, val incident: Incident)

    private var enabled = initiallyEnabled
    private val recent = ArrayDeque<EventAt>()
    private var active: Active? = null
    private val incidents = if (enabled && saved.length <= MAX_SAVED_CHARS) {
        saved.lineSequence().take(MAX_INCIDENTS + 1).mapNotNull(::decode).take(MAX_INCIDENTS).toMutableList()
    } else mutableListOf()

    @Synchronized
    fun isEnabled(): Boolean = enabled

    /** Disabling also deletes saved incidents and the volatile pre-incident context. */
    @Synchronized
    fun setEnabled(value: Boolean): Boolean {
        if (value == enabled) return true
        if (!persist(value, "", true)) return false
        enabled = value
        reset()
        return true
    }

    @Synchronized
    fun clear(): Boolean {
        if (!persist(enabled, "", true)) return false
        reset()
        return true
    }

    private fun reset() {
        active = null
        incidents.clear()
        recent.clear()
    }

    @Synchronized
    fun record(event: SupportEvent) {
        if (!enabled) return
        val now = elapsedNow()
        val wall = wallNow()
        var changed = expire(wall)
        while (recent.isNotEmpty() && now - recent.first().ms > WINDOW_MS) recent.removeFirst()

        val current = active?.takeIf { now - it.start in 0..WINDOW_MS }
        if (current != null) {
            val row = EventAt(event, now - current.start)
            val context = current.incident.context
            // Stay useful during a burst: keep the trigger and allow a mix of event types.
            if (context.count { it.ms > 0 } < MAX_CONTEXT &&
                context.size <= 2 * MAX_CONTEXT && context.none { duplicates(it, row) }
            ) {
                context.add(row)
                changed = true
            }
        } else {
            active = null
            if (isTrigger(event)) {
                val context = recent.mapTo(mutableListOf()) { EventAt(it.event, it.ms - now) }
                context.add(EventAt(event, 0))
                val incident = Incident(wall, build, event, context)
                if (incidents.size == MAX_INCIDENTS) incidents.removeAt(0)
                incidents.add(incident)
                active = Active(now, incident)
                changed = true
            }
        }

        val row = EventAt(event, now)
        if (recent.none { duplicates(it, row) }) {
            if (recent.size == MAX_CONTEXT) recent.removeFirst()
            recent.addLast(row)
        }
        if (changed) save()
    }

    /** Returns one immutable snapshot for the review pane and explicit copy/share buttons. */
    @Synchronized
    fun preview(version: String, androidApi: Int): String {
        if (!enabled) return ""
        if (expire(wallNow())) save()
        if (incidents.isEmpty()) return ""
        val format = SimpleDateFormat("dd/MM HH:mm:ss.SSS", Locale.US)
        return buildString {
            append("VietAuto ").append(version).append(" | Android API ").append(androidApi)
            for (incident in incidents.asReversed()) {
                append("\n\n").append(format.format(Date(incident.time))).append(" #").append(incident.build)
                append(' ').append(incident.trigger.name)
                for (event in incident.context) {
                    append('\n')
                    if (event.ms >= 0) append('+')
                    append(event.ms).append(" ms  ").append(event.event.name)
                }
            }
        }
    }

    private fun save() = persist(enabled, incidents.joinToString("\n") { it.encode() }, false)

    private fun expire(wall: Long): Boolean {
        val removed = incidents.removeAll { it.time > wall || wall - it.time > RETENTION_MS }
        if (removed && incidents.none { it === active?.incident }) active = null
        return removed
    }

    private fun duplicates(existing: EventAt, new: EventAt): Boolean =
        existing.event == new.event && new.ms - existing.ms in 0..DEDUP_MS

    private fun decode(line: String): Incident? {
        val parts = line.split('|')
        if (parts.size != 4) return null
        val time = parts[0].toLongOrNull()?.takeIf { it >= 0 } ?: return null
        val build = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
        val trigger = decodeEvent(parts[2])?.takeIf(::isTrigger) ?: return null
        val rows = parts[3].split(';')
        if (rows.size !in 1..(2 * MAX_CONTEXT + 1)) return null
        val samples = rows.mapTo(mutableListOf()) {
            val offset = it.substringBefore(',').toLongOrNull()?.takeIf { ms -> ms in -WINDOW_MS..WINDOW_MS } ?: return null
            val event = decodeEvent(it.substringAfter(',', "")) ?: return null
            EventAt(event, offset)
        }
        if (samples.none { it.event == trigger && it.ms == 0L } ||
            samples.zipWithNext().any { (a, b) -> a.ms > b.ms }
        ) return null
        return Incident(time, build, trigger, samples)
    }

    companion object {
        const val WINDOW_MS = 20_000L
        const val RETENTION_DAYS = 7
        const val MAX_INCIDENTS = 3
        internal const val MAX_CONTEXT = 32
        internal const val RETENTION_MS = RETENTION_DAYS * 24 * 60 * 60 * 1000L
        private const val DEDUP_MS = 500L
        private const val MAX_SAVED_CHARS = 24_000

        private fun isTrigger(event: SupportEvent) =
            event == SupportEvent.LINK_LOST || event == SupportEvent.DISPLAY_LOST

        private fun decodeEvent(name: String) = SupportEvent.entries.firstOrNull { it.name == name }
    }
}
