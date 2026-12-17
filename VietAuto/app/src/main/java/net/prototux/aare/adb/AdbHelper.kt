package net.prototux.aare.adb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.os.IInterface
import io.github.muntashirakon.adb.AdbStream
import net.prototux.aare.privileged.HelperTransport
import net.prototux.aare.privileged.watchBinder
import net.prototux.aare.root.RootHandover
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Launches only an app-owned helper; a one-use stdin token authenticates the returned Binder. */
internal class AdbHelperTransport<T : IInterface>(
    private val context: Context,
    private val mainClass: String,
    private val action: String,
    private val asInterface: (IBinder) -> T,
) : HelperTransport<T> {
    private val stream = AtomicReference<AdbStream?>()
    private val cancelled = AtomicBoolean(false)
    override fun bind(sink: HelperTransport.Sink<T>) {
        val token = RootHandover.newToken()
        val received = CountDownLatch(1)
        val binder = AtomicReference<IBinder?>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (!RootHandover.matches(token, intent?.getStringExtra(RootHandover.EXTRA_TOKEN))) return
                binder.set(intent?.getBundleExtra(RootHandover.EXTRA_BUNDLE)?.getBinder(RootHandover.EXTRA_BINDER))
                received.countDown()
            }
        }
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_EXPORTED)
        else @Suppress("UnspecifiedRegisterReceiverFlag") context.registerReceiver(receiver, IntentFilter(action))
        try {
            val command = RootHandover.command(context.applicationInfo.sourceDir, mainClass, listOf(context.packageName))
            // exec: is a raw, bidirectional stream. A terminal can echo or translate stdin.
            val client = AdbClient.get(context)
            val channel = try {
                client.openStream("exec:$command")
            } catch (failure: Exception) {
                if (lostTransport(failure)) AdbBridge.transportLost(context, client)
                throw failure
            }
            stream.set(channel)
            if (cancelled.get()) { unbind(); return }
            // ADB's output must be consumed or a full remote pipe can stall the helper.
            thread(name = "vietauto-adb-helper-output", isDaemon = true) {
                val buffer = ByteArray(4096)
                runCatching { while (channel.read(buffer, 0, buffer.size) > 0) Unit }
            }
            val secret = "$token\n".toByteArray(Charsets.UTF_8)
            channel.write(secret, 0, secret.size)
            channel.flush()
            if (!received.await(8, TimeUnit.SECONDS)) { unbind(); sink.connected(null); return }
            val result = binder.get()?.takeIf { it.pingBinder() }
            if (!cancelled.get()) sink.connected(result?.let(asInterface))
            if (result == null) unbind()
        } catch (error: Exception) {
            unbind()
            throw error
        } finally { runCatching { context.unregisterReceiver(receiver) } }
    }
    override fun watch(service: T, onDeath: () -> Unit): (() -> Unit)? = watchBinder(service.asBinder(), onDeath)
    override fun unbind() { cancelled.set(true); stream.getAndSet(null)?.let { runCatching { it.close() } } }
}
