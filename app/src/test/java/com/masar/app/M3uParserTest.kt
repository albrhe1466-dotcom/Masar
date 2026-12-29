package com.masar.app

import com.masar.app.data.remote.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parsesValidChannelsAndSkipsDuplicatesAndVlcOpt() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="AlSaudiya.sa@SD" tvg-logo="https://example.com/sa.png" group-title="General",Al Saudiya (1080p)
            #EXTVLCOPT:http-user-agent=TestAgent
            https://stream.example.com/saudiya.m3u8
            #EXTINF:-1 tvg-id="AlSaudiyaDup.sa@SD" tvg-logo="https://example.com/sa2.png" group-title="General",Al Saudiya (720p)
            https://stream.example.com/saudiya.m3u8
            #EXTINF:-1 tvg-id="KsaSports1.sa@SD" tvg-logo="https://example.com/sp1.png" group-title="Sports",KSA Sports 1 (1080p)
            https://stream.example.com/sports1.m3u8
            #EXTINF:-1 tvg-id="Bad.sa" tvg-logo="" group-title="General",BTL TV (Netherlands) (1080p)
            https://stream.example.com/btl.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(sample, "sa")
        assertEquals(2, channels.size)
        assertEquals("السعودية", channels[0].nameArabic)
        assertEquals("https://example.com/sa.png", channels[0].logoUrl)
        assertEquals("عامة", channels[0].categoryArabic)
        assertEquals("الرياضية السعودية ١", channels[1].nameArabic)
        assertEquals("رياضة", channels[1].categoryArabic)
        assertTrue(channels.none { it.nameArabic.contains("BTL", ignoreCase = true) })
    }
}
