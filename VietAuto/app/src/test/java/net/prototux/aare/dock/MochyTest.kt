package net.prototux.aare.dock

import org.junit.Test

class MochyTest {
    @Test fun dockRecognizesMochyAndKeepsExistingMusicSources() {
        check(dockMusicSource("com.mochy.mochymusic"))
        check(dockMusicSource("com.google.android.apps.youtube.music"))
        check(dockMusicSource("com.spotify.music"))
        check(!dockMusicSource("com.ss.android.ugc.trill"))
        check(!dockMusicSource("com.mochy.mochymusic.other"))
    }
}
