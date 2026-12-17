package net.prototux.aare.debugcontrol

import android.content.Context
import androidx.core.content.edit

/** Device-specific opt-ins are deliberately separate from exportable workspace preferences. */
class DebugPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("debug_automation", Context.MODE_PRIVATE)
    var recoverWireless: Boolean
        get() = prefs.getBoolean("recover_wireless", false)
        set(value) = prefs.edit { putBoolean("recover_wireless", value) }
    var restoreOnCar: Boolean
        get() = prefs.getBoolean("restore_on_car", false)
        set(value) = prefs.edit { putBoolean("restore_on_car", value) }
    var offAfterExit: Boolean
        get() = prefs.getBoolean("off_after_exit", false)
        set(value) = prefs.edit { putBoolean("off_after_exit", value) }
    var hideDeveloperOptions: Boolean
        get() = prefs.getBoolean("hide_developer_options", false)
        set(value) = prefs.edit { putBoolean("hide_developer_options", value) }
    var enableAfterBoot: Boolean
        get() = prefs.getBoolean("enable_after_boot", false)
        set(value) = prefs.edit { putBoolean("enable_after_boot", value) }
    var delaySeconds: Int
        get() = prefs.getInt("delay_seconds", 60).coerceIn(30, 300)
        set(value) = prefs.edit { putInt("delay_seconds", value.coerceIn(30, 300)) }
    var deadlineElapsed: Long
        get() = prefs.getLong("deadline_elapsed", 0)
        set(value) = prefs.edit { putLong("deadline_elapsed", value) }
    var developerBeforeHide: Int
        get() = prefs.getInt("developer_before_hide", 1)
        set(value) = prefs.edit { putInt("developer_before_hide", value) }
    var lastError: String?
        get() = prefs.getString("last_error", null)
        set(value) = prefs.edit { putString("last_error", value) }
}
