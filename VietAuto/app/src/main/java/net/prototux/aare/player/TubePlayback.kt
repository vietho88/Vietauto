package net.prototux.aare.player

import java.net.URI
import java.net.URL
import net.prototux.aare.tubeServerValid

private val videoId = Regex("[A-Za-z0-9_-]{11}")

internal fun sameTubeOrigin(base: URL, other: URL) =
    base.protocol == "https" && other.protocol == "https" && other.userInfo == null &&
        base.host.equals(other.host, true) && base.portOrDefault() == other.portOrDefault()

private fun URL.portOrDefault() = if (port < 0) defaultPort else port

internal fun tubeServerValidForItem(server: String, playlist: String) =
    tubeServerValid(server) && sameTubeOrigin(URL(server), URL(playlist))

/** Only the ID is taken from shared text. The server is always chosen in VietAuto. */
internal fun tubePlaylist(server: String, text: String): String? {
    if (!tubeServerValid(server)) return null
    val base = URI(server)
    val input = text.trim()
    val id = if (videoId.matches(input)) input else {
        val link = Regex("https://[^\\s]+").find(input)?.value ?: return null
        val url = runCatching { URI(link) }.getOrNull() ?: return null
        if (url.userInfo != null || url.host == null) return null
        val host = url.host.lowercase()
        val path = url.rawPath.orEmpty()
        when {
            host == "youtu.be" -> path.removePrefix("/")
            host !in setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com") &&
                !(host.equals(base.host, true) && url.port == base.port) -> return null
            path.startsWith("/shorts/") -> path.removePrefix("/shorts/")
            path == "/watch" -> url.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.drop(2)
            else -> null
        }
    }
    if (id == null || !videoId.matches(id)) return null
    return base.resolve("/api/p/hls/$id.m3u8").toASCIIString()
}
