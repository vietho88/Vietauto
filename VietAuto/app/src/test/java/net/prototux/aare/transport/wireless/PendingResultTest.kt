package net.prototux.aare.transport.wireless

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.*

class PendingResultTest {
    @Test fun firstCompletionWins() {
        val result = PendingResult<String>()
        assertFalse(result.isDone)
        assertTrue(result.complete("first"))
        assertFalse(result.complete("second"))
        assertFalse(result.completeExceptionally(IllegalStateException()))
        assertTrue(result.isDone)
        assertEquals("first", result.get(0, TimeUnit.MILLISECONDS))
    }

    @Test(expected = TimeoutException::class) fun pendingWaitIsBounded() {
        PendingResult<String>().get(1, TimeUnit.MILLISECONDS)
    }

    @Test fun failureKeepsItsCause() {
        val result = PendingResult<String>()
        val error = IllegalStateException("network lost")
        result.completeExceptionally(error)
        try { result.get(1, TimeUnit.SECONDS); fail("must fail") }
        catch (actual: ExecutionException) { assertSame(error, actual.cause) }
    }

    @Test fun callbackCanCompleteAnAlreadyWaitingWorker() {
        val result = PendingResult<String>()
        val worker = Executors.newSingleThreadExecutor()
        try {
            val started = CountDownLatch(1)
            val future = worker.submit<String> { started.countDown(); result.get(2, TimeUnit.SECONDS) }
            assertTrue(started.await(1, TimeUnit.SECONDS))
            result.complete("connected")
            assertEquals("connected", future.get(2, TimeUnit.SECONDS))
        } finally { worker.shutdownNow() }
    }
}
