package net.prototux.aare.launch

import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.CompanionDeviceManager
import android.companion.virtual.VirtualDeviceManager
import android.content.Context
import android.content.IntentSender
import android.hardware.display.VirtualDisplay
import android.hardware.display.VirtualDisplayConfig
import android.os.IBinder
import android.util.Log
import android.view.Surface
import androidx.annotation.RequiresApi
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/** One shell-owned virtual device per active pane. Never borrow another app's association. */
@RequiresApi(34)
internal object StreamingPane {
    private const val NAME = "VietAuto VF6"
    private const val PROFILE = "android.app.role.COMPANION_DEVICE_APP_STREAMING"
    private val direct = Executor { it.run() }

    private fun association(context: Context): Int {
        val manager = checkNotNull(context.getSystemService(CompanionDeviceManager::class.java))
        fun ours(info: AssociationInfo) = info.isSelfManaged &&
            info.deviceProfile == PROFILE && info.displayName?.toString() == NAME
        manager.myAssociations.firstOrNull(::ours)?.let { return it.id }
        val request = AssociationRequest.Builder().setSelfManaged(true)
            .setDisplayName(NAME).setDeviceProfile(PROFILE).build()
        val ready = CountDownLatch(1)
        var id: Int? = null
        manager.associate(request, direct, object : CompanionDeviceManager.Callback() {
            override fun onAssociationCreated(info: AssociationInfo) {
                if (ours(info)) id = info.id
                ready.countDown()
            }
            override fun onAssociationPending(sender: IntentSender) {
                runCatching { context.startIntentSender(sender, null, android.content.Intent.FLAG_ACTIVITY_NEW_TASK,
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK, 0) }
                ready.countDown()
            }
            override fun onFailure(error: CharSequence?) { ready.countDown() }
        })
        check(ready.await(1500, TimeUnit.MILLISECONDS)) { "association timeout" }
        return checkNotNull(id) { "association pending or refused" }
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
            val associationId = association(context)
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
            Log.w("AareLaunchHost", "VirtualDevice unavailable, using regular display", it.cause ?: it)
        }.getOrNull()
}
