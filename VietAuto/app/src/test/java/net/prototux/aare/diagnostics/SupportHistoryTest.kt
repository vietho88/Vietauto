package net.prototux.aare.diagnostics

import java.io.EOFException
import java.net.SocketTimeoutException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class SupportHistoryTest {
    private var saved = ""
    private var synchronous = false
    private fun open() = SupportHistory(saved, 5) { rows, sync ->
        saved = rows
        synchronous = sync
        true
    }

    private fun SupportHistory.report() = preview("0.4.1-vf6", 36)

    @Test fun crashFlushesThePrecedingSwitchAndDelegatesEvenIfWritingFails() {
        val journal = open()
        journal.record(SupportEvent.SWITCH_REQUESTED)
        assertFalse(synchronous)
        val error = IllegalStateException("user=secret")
        var calls = 0
        val previous = Thread.UncaughtExceptionHandler { t, e ->
            calls++
            assertSame(Thread.currentThread(), t)
            assertSame(error, e)
            assertTrue(synchronous)
            val report = open().report()
            assertTrue(report.contains("APP_CRASH STATE"))
            assertTrue(report.contains("SWITCH_REQUESTED"))
            assertFalse(report.contains("secret"))
        }
        SupportCrashHandler(journal, previous).uncaughtException(Thread.currentThread(), error)
        val fail = SupportHistory("", 5) { _, _ -> throw IllegalStateException("disk unavailable") }
        SupportCrashHandler(fail, previous).uncaughtException(Thread.currentThread(), error)
        assertEquals(2, calls)
    }

    @Test fun previewIsFrozenAcrossReconnectAndHasOnlyTypedData() {
        val history = open()
        val secret = "com.private.app 192.168.1.1 password=secret"
        val root = SecurityException(secret)
        root.stackTrace = arrayOf(
            StackTraceElement("other.untrusted", secret, "CarSession.kt", 123),
            StackTraceElement("net.prototux.aare.car.CarSession", secret, secret, 123),
            StackTraceElement("net.prototux.aare.launch.LaunchSession", secret, "LaunchSession.kt", 54),
        )
        history.record(SupportEvent.SWITCH_FAILED, RuntimeException(secret, root))
        val preview = history.report()
        history.record(SupportEvent.LINK_LOST, EOFException(secret))
        history.record(SupportEvent.WIRELESS_RETRY)
        history.record(SupportEvent.WIRELESS_FAILED, SocketTimeoutException(secret))
        val next = open().report()
        assertTrue(preview.contains("SWITCH_FAILED PERMISSION LaunchSession.kt:54"))
        assertFalse(preview.contains("LINK_LOST"))
        assertTrue(next.contains("LINK_LOST EOF"))
        assertTrue(next.contains("WIRELESS_FAILED TIMEOUT"))
        assertTrue(next.indexOf("WIRELESS_RETRY") < next.indexOf("LINK_LOST"))
        for (part in listOf("com.private", "192.168", "secret", "CarSession", "net.prototux")) {
            assertFalse(saved.contains(part))
            assertFalse(next.contains(part))
        }
    }

    @Test fun corruptedRowsAreNotSharedOrRewritten() {
        saved = "garbage\n1750000000000|5|SWITCH_FAILED|OTHER|password.kt|123\n" +
            "1750000000000|5|secret|NONE||0\n1750000000000|5|SWITCH_FAILED|malformed||0"
        val log = open()
        assertEquals("", log.report())
        log.record(SupportEvent.SESSION_ENDED)
        assertEquals(1, saved.lines().size)
        assertTrue(open().report().contains("SESSION_ENDED"))
    }

    @Test fun concurrentCapturesStayBoundedAcrossRestartsAndClear() {
        val journal = open()
        journal.record(SupportEvent.PICKER_OPENED)
        val worker = Executors.newFixedThreadPool(3)
        try {
            val writes = List(3) { worker.submit { repeat(SupportHistory.LIMIT) { journal.record(SupportEvent.LAUNCH_STARTED) } } }
            writes.forEach { it.get(5, TimeUnit.SECONDS) }
        } finally {
            worker.shutdownNow()
        }
        val restored = open()
        assertEquals(SupportHistory.LIMIT, saved.lines().size)
        assertFalse(restored.report().contains("PICKER_OPENED"))
        assertEquals(SupportHistory.LIMIT + 1, restored.report().lines().size)
        assertTrue(restored.clear())
        assertTrue(synchronous)
        assertEquals("", saved)
        assertEquals("", restored.report())
        assertEquals("", open().report())
    }
}
