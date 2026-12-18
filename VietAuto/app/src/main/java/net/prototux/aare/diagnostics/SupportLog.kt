package net.prototux.aare.diagnostics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import net.prototux.aare.BuildConfig

/** Best effort only. No network, Logcat, settings backup, or logging of error messages. */
internal object SupportLog {
    @Volatile private var history: SupportHistory? = null
    @Volatile private var incidents: SupportIncidents? = null

    @Synchronized fun install(context: Context) {
        if (history != null) return
        runCatching {
            val prefs = context.getSharedPreferences("vf6_support", Context.MODE_PRIVATE)
            val saved = runCatching { prefs.getString("events", null) }.getOrNull().orEmpty()
            val journal = SupportHistory(saved, BuildConfig.VERSION_CODE) { rows, synchronous ->
                val edit = prefs.edit()
                if (rows.isEmpty()) edit.remove("events") else edit.putString("events", rows)
                // Normal events update memory and queue a disk write. Only clear and a terminal
                // crash wait for persistence, including pending writes from this preference file.
                if (synchronous) edit.commit() else { edit.apply(); true }
            }
            val reports = runCatching {
                SupportIncidents(
                    initiallyEnabled = prefs.getBoolean("incidents_enabled", false),
                    saved = prefs.getString("incidents", null).orEmpty(),
                    build = BuildConfig.VERSION_CODE,
                    elapsedNow = SystemClock::elapsedRealtime,
                    wallNow = System::currentTimeMillis,
                ) { enabled, rows, synchronous ->
                    val edit = prefs.edit().putBoolean("incidents_enabled", enabled)
                    if (rows.isEmpty()) edit.remove("incidents") else edit.putString("incidents", rows)
                    if (synchronous) edit.commit() else { edit.apply(); true }
                }
            }.getOrNull()
            incidents = reports
            history = journal
            Thread.getDefaultUncaughtExceptionHandler()?.let { previous ->
                Thread.setDefaultUncaughtExceptionHandler(SupportCrashHandler(journal, previous))
            }
        }
    }

    fun record(event: SupportEvent, error: Throwable? = null) {
        runCatching { history?.record(event, error) }
        runCatching { incidents?.record(event) }
    }

    fun preview(): String = history?.preview(BuildConfig.VERSION_NAME, Build.VERSION.SDK_INT).orEmpty()

    fun clear(): Boolean = runCatching { history?.clear() == true }.getOrDefault(false)

    fun incidentsEnabled(): Boolean = incidents?.isEnabled() == true

    fun setIncidentsEnabled(enabled: Boolean): Boolean =
        runCatching { incidents?.setEnabled(enabled) == true }.getOrDefault(false)

    fun incidentPreview(): String =
        runCatching { incidents?.preview(BuildConfig.VERSION_NAME, Build.VERSION.SDK_INT).orEmpty() }.getOrDefault("")

    fun clearIncidents(): Boolean = runCatching { incidents?.clear() == true }.getOrDefault(false)
}
