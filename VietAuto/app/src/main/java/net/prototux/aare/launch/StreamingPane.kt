package net.prototux.aare.launch

import android.companion.virtual.VirtualDeviceManager
import android.content.Context
import android.hardware.display.VirtualDisplay
import android.hardware.display.VirtualDisplayConfig
import android.os.IBinder
import android.util.Log
import android.view.Surface
import androidx.annotation.RequiresApi
import java.util.concurrent.Executor

/** One shell-owned virtual device per active pane. Never borrow another app's association. */
@RequiresApi(34)
internal object StreamingPane {
    private const val NAME = "VietAuto VF6"
    private const val PROFILE = "android.app.role.COMPANION_DEVICE_APP_STREAMING"
    private val direct = Executor { it.run() }

    private fun association(): Int {
        check(android.os.Build.VERSION.SDK_INT >= 37)
        val user = android.os.Process.myUid() / 100000
        fun find(): Int? {
            val list = net.prototux.aare.privileged.runFixed(
                listOf("/system/bin/cmd", "companiondevice", "list", user.toString()), 2500, 262144)
            check(list.ok && list.output.length < 262140) { "Incomplete streaming association list" }
            return streamingAssociationId(list.output, user)
        }
        find()?.let { return it }
        val result = net.prototux.aare.privileged.runFixed(listOf(
            "/system/bin/cmd", "companiondevice", "associate", user.toString(),
            "com.android.shell", STREAMING_ENDPOINT, PROFILE, "true"), 2000)
        check(result.ok) { "Streaming association: ${result.outcome}" }
        return checkNotNull(find()) { "VietAuto endpoint unavailable" }
    }

    // Bind the manager to the helper's own attribution context on Android 17.
    private fun manager(context: Context): VirtualDeviceManager = runCatching {
        val binder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java)
            .invoke(null, "virtualdevice")
        val service = Class.forName("android.companion.virtual.IVirtualDeviceManager\$Stub")
            .getMethod("asInterface", IBinder::class.java).invoke(null, binder)
        val type = VirtualDeviceManager::class.java
        val ctor = type.constructors.first { it.parameterCount == 2 &&
            it.parameterTypes[0].isInstance(service) && it.parameterTypes[1] == Context::class.java }
        ctor.newInstance(service, context) as VirtualDeviceManager
    }.getOrElse { checkNotNull(context.getSystemService(VirtualDeviceManager::class.java)) }

    fun open(context: Context, surface: Surface, w: Int, h: Int, dpi: Int, flags: Int): Pair<VirtualDisplay, AutoCloseable>? =
        runCatching {
            val associationId = association()
            val builder = Class.forName("android.companion.virtual.VirtualDeviceParams\$Builder")
            val params = builder.getConstructor().newInstance()
            builder.getMethod("setName", String::class.java).invoke(params, NAME)
            val config = builder.getMethod("build").invoke(params)
            val manager = manager(context)
            val device = manager.javaClass.getMethod("createVirtualDevice", Int::class.javaPrimitiveType, config.javaClass)
                .invoke(manager, associationId, config) as AutoCloseable
            try {
                // The platform supplies DEVICE_DISPLAY_GROUP. Do not force OWN_DISPLAY_GROUP.
                val display = VirtualDisplayConfig.Builder("VietAuto app", w, h, dpi.coerceAtLeast(120))
                    .setSurface(surface)
                    .setFlags(flags)
                    .build()
                val vd = device.javaClass.getMethod("createVirtualDisplay", VirtualDisplayConfig::class.java,
                    Executor::class.java, VirtualDisplay.Callback::class.java)
                    .invoke(device, display, direct, null) as VirtualDisplay
                vd to device
            } catch (failure: Throwable) {
                runCatching { device.close() }
                throw failure
            }
        }.onFailure {
            Log.w("AareLaunchHost", "VirtualDevice unavailable, using regular display", it)
        }.getOrNull()
}
