package com.bennybar.luli_for_reddit.feature.media

import org.junit.Assert.assertEquals
import org.junit.Test

class CommentVideoStillTest {
    // Trimmed from a real comment video's DASHPlaylist.mpd (#385).
    private val manifest = """
        <AdaptationSet contentType="video" id="0" maxHeight="1920" maxWidth="860">
          <Representation bandwidth="83054" codecs="avc1.4d401e" height="392" id="0" mimeType="video/mp4" width="176">
            <BaseURL>CMAF_220.mp4</BaseURL>
          </Representation>
          <Representation bandwidth="842842" codecs="avc1.4d401f" height="1280" id="4" mimeType="video/mp4" width="574">
            <BaseURL>CMAF_720.mp4</BaseURL>
          </Representation>
        </AdaptationSet>
        <AdaptationSet contentType="audio" id="1">
          <Representation audioSamplingRate="48000" bandwidth="4068" codecs="mp4a.40.2" id="6" mimeType="audio/mp4">
            <BaseURL>CMAF_AUDIO_64.mp4</BaseURL>
          </Representation>
        </AdaptationSet>
    """.trimIndent()

    @Test fun readsVideoRepresentationsOnly() {
        assertEquals(
            listOf(DashRepresentation(176, 392, "CMAF_220.mp4"), DashRepresentation(574, 1280, "CMAF_720.mp4")),
            dashVideoRepresentations(manifest),
        )
    }

    @Test fun nothingInAnEmptyManifest() {
        assertEquals(emptyList<DashRepresentation>(), dashVideoRepresentations("<MPD></MPD>"))
    }
}
