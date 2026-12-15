package net.prototux.aare.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.*

/** Re-arms wireless listening after a reboot, if the user enabled it. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                net.prototux.aare.debugcontrol.DebugAutomation.afterBoot(context.applicationContext)
                ProjectionService.startIdleIfEnabled(context)
            } finally { pending.finish() }
        }
    }
}
