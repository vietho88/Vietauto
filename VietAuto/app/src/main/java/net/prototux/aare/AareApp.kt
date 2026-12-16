package net.prototux.aare

import android.app.Application
import android.os.Build
import net.prototux.aare.devlog.DevLog

class AareApp : Application() {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(VietAutoLocale.context(base))
    }

    override fun onCreate() {
        super.onCreate()
        VietAutoLocale.apply(this)
        instance = this
        net.prototux.aare.diagnostics.SupportLog.install(this)
        // First, before anything writes a setting: it tells a new install from an update.
        Settings(this).settleDefaults()
        DiagLog.init(this)
        net.prototux.aare.display.OledShade.start(this)
        net.prototux.aare.adb.AdbBridge.start(this)
        net.prototux.aare.debugcontrol.DebugAutomation.start(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Settings(this).developerMode) DevLog.start(this)
    }

    companion object {
        lateinit var instance: AareApp
            private set
    }
}
