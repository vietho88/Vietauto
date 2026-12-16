package net.prototux.aare.adb

import android.content.Context
import android.os.Looper
import net.prototux.aare.root.RootHandover
import net.prototux.aare.setup.ShellSetupService

object AdbWifiMain {
    const val ACTION = "net.prototux.aare.ADB_WIFI"
    @JvmStatic fun main(args: Array<String>) = serve(args, ACTION) { net.prototux.aare.transport.wireless.ShellWifiService(it) }
}

object AdbBluetoothMain {
    const val ACTION = "net.prototux.aare.ADB_BT"
    @JvmStatic fun main(args: Array<String>) = serve(args, ACTION) { net.prototux.aare.car.ShellBluetoothService(it) }
}

object AdbSetupMain {
    const val ACTION = "net.prototux.aare.ADB_SETUP"
    @JvmStatic fun main(args: Array<String>) = serve(args, ACTION) { ShellSetupService(it) }
}

private fun serve(args: Array<String>, action: String, create: (Context) -> android.os.IBinder) {
        if (android.os.Process.myUid() != 2000) return
        val pkg = args.firstOrNull() ?: return
        val token = RootHandover.readToken() ?: return
        net.prototux.aare.privileged.HiddenApi.exempt("Landroid/app/ActivityThread;")
        Looper.prepareMainLooper()
        val at = Class.forName("android.app.ActivityThread")
        val thread = at.getMethod("systemMain").invoke(null)
        val system = at.getMethod("getSystemContext").invoke(thread) as Context
        val service = create(system.createPackageContext(pkg, 0))
        if (!RootHandover.handBack(system, action, pkg, token, service)) return
        RootHandover.exitWithApp()
        Looper.loop()
}
