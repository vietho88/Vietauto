package net.prototux.aare

enum class DriveMode(val label: String) {
    LITE("Lite"), FULL("Full"), AUTO("Tự động");

    fun lite(launcherReady: Boolean) = this == LITE || (this == AUTO && !launcherReady)

    companion object {
        fun restore(value: String?) = entries.firstOrNull { it.name == value } ?: FULL
    }
}

internal const val TUBE_PACKAGE = "io.github.biolend83.tubehaus"

internal fun tubeVisible(driving: Boolean, locked: Boolean, foreground: String?) =
    !driving && !locked && foreground == TUBE_PACKAGE

internal fun tubeServerValid(url: String): Boolean = runCatching {
    val uri = java.net.URI(url)
    uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null &&
        uri.port in -1..65535 && uri.port != 0
}.getOrDefault(false)
