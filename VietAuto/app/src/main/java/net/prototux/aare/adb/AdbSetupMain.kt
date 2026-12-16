package net.prototux.aare.adb

import android.content.Context
import android.os.Looper
import net.prototux.aare.root.RootHandover
import net.prototux.aare.setup.ShellSetupService

object AdbSetupMain {
    const val ACTION = "net.prototux.aare.ADB_SETUP"
    @JvmStatic fun main(args: Array<String>) {
        if (android.os.Process.myUid() != 2000) return
        val pkg = args.firstOrNull() ?: return
        val token = RootHandover.readToken() ?: return
        net.prototux.aare.privileged.HiddenApi.exempt("Landroid/app/ActivityThread;")
        Looper.prepareMainLooper()
        val at = Class.forName("android.app.ActivityThread")
        val thread = at.getMethod("systemMain").invoke(null)
        val system = at.getMethod("getSystemContext").invoke(thread) as Context
        val service = ShellSetupService(system.createPackageContext(pkg, 0))
        RootHandover.handBack(net.prototux.aare.audio.ShellContext(system), ACTION, pkg, token, service)
        RootHandover.exitWithApp()
        Looper.loop()
    }
}
