package net.prototux.aare.diagnostics

import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeoutException

/** Closed vocabulary only. Never put app names, connection strings or arbitrary log lines here. */
internal enum class SupportEvent {
    USB_CONNECTING, WIRELESS_CONNECTING, SERVER_CONNECTING, HEAD_UNIT_READY,
    VIDEO_STARTED, VIDEO_FAILED, ENCODER_FAILED, VIDEO_RESTARTED,
    PHONE_SCREEN_ON, PHONE_SCREEN_OFF, PHONE_SCREEN_DOZING,
    PROJECTION_OFF_FRAMES_PRESENT, PROJECTION_OFF_NO_FRAMES,
    PROJECTION_OFF_WRITES_PRESENT, PROJECTION_OFF_NO_WRITES,
    PROJECTION_OFF_VIDEO_ACK_PRESENT, PROJECTION_OFF_NO_VIDEO_ACK, PROJECTION_OFF_VIDEO_ACK_UNAVAILABLE,
    PROJECTION_SETTINGS_OFF_REFRESH_REQUESTED,
    PICKER_OPENED, SWITCH_REQUESTED, SWITCH_APPLIED, SWITCH_IGNORED, SWITCH_CANCELLED, SWITCH_FAILED,
    LAUNCH_STARTED, LAUNCH_READY, LAUNCH_FAILED, DISPLAY_LOST, LAUNCH_TIMEOUT,
    USER_STOPPED, SESSION_ENDED, LINK_LOST, CONNECTION_FAILED, TRUST_REFUSED, SERVICE_STOPPED,
    WIRELESS_FAILED, WIRELESS_RETRY, USB_RETRY, RETRIES_EXHAUSTED, APP_CRASH,
}

private enum class Failure {
    NONE, TIMEOUT, EOF, IO, PERMISSION, STATE, ARGUMENT, NULL, INDEX, MEMORY, IPC, OTHER;

    companion object {
        fun of(error: Throwable?): Failure = when (error) {
            null -> NONE
            is SocketTimeoutException, is TimeoutException -> TIMEOUT
            is EOFException -> EOF
            is IOException -> IO
            is SecurityException -> PERMISSION
            is IllegalStateException -> STATE
            is IllegalArgumentException -> ARGUMENT
            is NullPointerException -> NULL
            is IndexOutOfBoundsException -> INDEX
            is OutOfMemoryError -> MEMORY
            else -> when (error.javaClass.name) {
                "android.os.DeadObjectException", "android.os.RemoteException", "android.os.TransactionTooLargeException" -> IPC
                else -> OTHER
            }
        }
    }
}

// The only stack information retained is a known VietAuto source file and a line number.
// No Throwable, class name, message, method, arguments or arbitrary stack text is saved.
private val sources = setOf(
    "WorkspaceScreen.kt", "WorkspaceCarPicker.kt", "WorkspaceApps.kt", "WorkspaceAppPicker.kt",
    "WorkspaceGeometry.kt", "WorkspaceLayout.kt", "StandaloneAppScreen.kt", "MainActivity.kt",
    "LaunchSession.kt", "LaunchHostService.kt", "AppLauncher.kt", "CarSession.kt", "CarRuntime.kt",
    "ProjectionService.kt", "ProjectionDisplay.kt", "VideoEncoder.kt", "AapSession.kt",
)

private data class Entry(
    val time: Long, val build: Int, val event: SupportEvent, val failure: Failure,
    val source: String, val line: Int,
) {
    fun encode() = listOf(time, build, event.name, failure.name, source, line).joinToString("|")

    companion object {
        fun capture(time: Long, build: Int, event: SupportEvent, error: Throwable?): Entry {
            // Android often wraps a crash. Bound the traversal even if a cause points to itself.
            val causes = generateSequence(error) { it.cause }.take(5).toList().asReversed()
            val frame = causes.asSequence().flatMap { it.stackTrace.asSequence().take(32) }.firstOrNull {
                it.className.startsWith("net.prototux.aare.") && it.fileName in sources && it.lineNumber in 1..99999
            }
            return Entry(time, build, event, Failure.of(causes.firstOrNull()), frame?.fileName.orEmpty(), frame?.lineNumber ?: 0)
        }

        fun decode(row: String): Entry? {
            val parts = row.split('|')
            if (parts.size != 6) return null
            val time = parts[0].toLongOrNull()?.takeIf { it >= 0 } ?: return null
            val build = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
            val event = SupportEvent.entries.firstOrNull { it.name == parts[2] } ?: return null
            val failure = Failure.entries.firstOrNull { it.name == parts[3] } ?: return null
            val source = parts[4].takeIf { it.isEmpty() || it in sources } ?: return null
            val line = parts[5].toIntOrNull()?.takeIf { it in 0..99999 } ?: return null
            return Entry(time, build, event, failure, source, line)
        }
    }
}

/** Separate from the developer / connection logs: even restored data is parsed before sharing. */
internal class SupportHistory(
    saved: String,
    private val build: Int,
    private val persist: (rows: String, synchronous: Boolean) -> Boolean,
) {
    companion object {
        const val LIMIT = 64
    }

    private val rows = saved.takeLast(LIMIT * 128).lines().takeLast(LIMIT).mapNotNull(Entry::decode).toMutableList()

    @Synchronized
    fun record(event: SupportEvent, error: Throwable? = null) {
        val row = Entry.capture(System.currentTimeMillis(), build, event, error)
        if (rows.size == LIMIT) rows.removeAt(0)
        rows.add(row)
        persist(rows.joinToString("\n") { it.encode() }, event == SupportEvent.APP_CRASH)
    }

    @Synchronized
    fun clear(): Boolean {
        if (!persist("", true)) return false
        rows.clear()
        return true
    }

    /** A single immutable snapshot: arriving events cannot change what the user agreed to share. */
    @Synchronized
    fun preview(version: String, androidApi: Int): String {
        if (rows.isEmpty()) return ""
        val format = SimpleDateFormat("dd/MM HH:mm:ss.SSS", Locale.US)
        return buildString {
            append("VietAuto ").append(version).append(" | Android API ").append(androidApi)
            for (row in rows.asReversed()) {
                append('\n').append(format.format(Date(row.time))).append(" #").append(row.build)
                append(' ').append(row.event.name)
                if (row.failure != Failure.NONE) append(' ').append(row.failure.name)
                if (row.source.isNotEmpty()) append(' ').append(row.source).append(':').append(row.line)
            }
        }
    }
}

/** Persist the final event before Android handles the crash, even if another default handler is installed. */
internal class SupportCrashHandler(
    private val history: SupportHistory,
    private val previous: Thread.UncaughtExceptionHandler,
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            runCatching { history.record(SupportEvent.APP_CRASH, error) }
        } finally {
            previous.uncaughtException(thread, error)
        }
    }
}
