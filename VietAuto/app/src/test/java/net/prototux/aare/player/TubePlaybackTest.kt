package net.prototux.aare.player

import java.net.URL
import org.junit.Assert.*
import org.junit.Test

class TubePlaybackTest {
    private val server = "https://tube.example:8443/y/?test=1"
    private val id = "Abc_def-123"
    private val playlist = "https://tube.example:8443/api/p/hls/$id.m3u8"

    @Test fun resolvesOnlyTheIdOnTheConfiguredServer() {
        for (text in listOf(id, "https://tube.example:8443/watch?v=$id&list=PL",
            "https://youtu.be/$id?t=5", "https://www.youtube.com/shorts/$id",
            "Video https://m.youtube.com/watch?list=A&v=$id")) {
            assertEquals(playlist, tubePlaylist(server, text))
        }
    }

    @Test fun invalidInputsCannotSelectAnotherSource() {
        for (text in listOf("", "https://tube.example/watch?v=$id", "https://other.test/watch?v=$id",
            "https://youtu.be/$id/extra", "https://youtu.be/../$id", "https://youtu.be/%2F$id",
            "https://a@youtube.com/watch?v=$id", "file:///watch?v=$id", "short")) {
            assertNull(tubePlaylist(server, text))
        }
        assertNull(tubePlaylist("", id))
        assertNull(tubePlaylist("http://tube.example", id))
    }

    @Test fun sessionAndStreamsStayOnOneHttpsOrigin() {
        assertTrue(tubeServerValidForItem(server, playlist))
        assertFalse(tubeServerValidForItem("", playlist))
        assertFalse(tubeServerValidForItem("https://tube.example", playlist))
        val root = URL("https://tube.example")
        assertTrue(sameTubeOrigin(root, URL("https://tube.example:443/media")))
        for (link in listOf("http://tube.example", "https://tube.example:8443",
            "https://tube.example.other", "https://user@tube.example"))
            assertFalse(sameTubeOrigin(root, URL(link)))
    }
}
