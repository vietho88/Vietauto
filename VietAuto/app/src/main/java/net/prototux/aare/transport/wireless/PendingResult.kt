package net.prototux.aare.transport.wireless

import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Single result passed from a network callback to a bounded worker wait, including Android 6. */
internal class PendingResult<T : Any> {
    private val finished = CountDownLatch(1)
    private var value: T? = null
    private var failure: Throwable? = null
    val isDone: Boolean get() = finished.count == 0L

    @Synchronized fun complete(result: T): Boolean {
        if (isDone) return false
        value = result
        finished.countDown()
        return true
    }

    @Synchronized fun completeExceptionally(error: Throwable): Boolean {
        if (isDone) return false
        failure = error
        finished.countDown()
        return true
    }

    fun get(timeout: Long, unit: TimeUnit): T {
        if (!finished.await(timeout, unit)) throw TimeoutException("Network result timed out")
        failure?.let { throw ExecutionException(it) }
        return checkNotNull(value)
    }
}
