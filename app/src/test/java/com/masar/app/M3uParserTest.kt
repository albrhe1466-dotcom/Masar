package com.masar.app

import com.masar.app.data.remote.M3uParser
import com.masar.app.data.repository.VerifiedCuratedChannels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parsesValidChannelsSkipsDuplicatesRadioAndDeadHosts() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="AlSaudiya.sa@SD" tvg-logo="https://example.com/sa.png" group-title="General",Al Saudiya (1080p)
            #EXTVLCOPT:http-user-agent=TestAgent
            https://stream.example.com/saudiya.m3u8
            #EXTINF:-1 tvg-id="AlSaudiyaDup.sa@SD" tvg-logo="https://example.com/sa2.png" group-title="General",Al Saudiya (720p)
            https://stream.example.com/saudiya.m3u8
            #EXTINF:-1 tvg-id="KsaSports1.sa@SD" tvg-logo="https://example.com/sp1.png" group-title="Sports",KSA Sports 1 (1080p)
            https://stream.example.com/sports1.m3u8
            #EXTINF:-1 tvg-id="Radio.sa" tvg-logo="" group-title="Radio",Panorama FM (1080p)
            https://stream.example.com/panorama.m3u8
            #EXTINF:-1 tvg-id="Bad.sa" tvg-logo="" group-title="General",BTL TV (Netherlands) (1080p)
            https://stream.example.com/btl.m3u8
            #EXTINF:-1 tvg-id="Dead.sa" tvg-logo="" group-title="General",Al Ekhbariya (1080p)
            https://m3u8-byte.alwaysdata.net/live/4.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(sample, "sa")
        assertEquals(2, channels.size)
        assertEquals("السعودية", channels[0].nameArabic)
        assertEquals("TestAgent", channels[0].userAgent)
        assertEquals("الرياضية السعودية ١", channels[1].nameArabic)
        assertTrue(channels.none { it.nameArabic.contains("بانوراما") })
        assertTrue(channels.none { it.streamUrl.contains("m3u8-byte.alwaysdata.net") })
    }

    @Test
    fun prioritizesHttpsCdnAndPreservesPerMirrorHeaders() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="2M.ma@SD" tvg-logo="https://i.imgur.com/PJYTfHi.png" group-title="General",2M (576p)
            http://185.9.2.18/chid_218/index.m3u8
            #EXTINF:-1 tvg-id="2MMonde.ma@SD" tvg-logo="https://i.imgur.com/MvpntzA.png" http-referrer="http://www.radio2m.ma/" group-title="General",2M Monde (360p)
            #EXTVLCOPT:http-referrer=http://www.radio2m.ma/
            #EXTVLCOPT:http-user-agent=CustomUA/1.0
            https://cdn-globecast.akamaized.net/live/eds/2m_monde/hls_video_ts/2m_monde.m3u8
            #EXTINF:-1 tvg-id="2MMonde.ma@HD" tvg-logo="https://i.imgur.com/MvpntzA.png" group-title="General",2M Monde HD (540p)
            https://r.eu.cdn-redge.media/livehls/oeu/mt/live/2m_monde/live.livx/playlist.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(sample, "ma")
        assertEquals(1, channels.size)
        val main = channels.first()
        assertTrue(main.streamUrl.startsWith("https://"))
        assertEquals(2, main.alternateSources.size)
        val akamai = main.alternateSources.firstOrNull { it.url.contains("akamaized") }
        assertTrue(akamai != null && akamai.referrer == "http://www.radio2m.ma/" && akamai.userAgent == "CustomUA/1.0")
    }

    @Test
    fun moroccoIncludesVerifiedMoviesAndSeries() {
        val extras = VerifiedCuratedChannels.extrasForCountry("ma")
        assertTrue(extras.any { it.categoryArabic == "مسلسلات" })
        assertTrue(extras.any { it.categoryArabic == "أفلام" })
        assertTrue(extras.size >= 10)
    }

    @Test
    fun preloadedCatalogCoversAll11CountriesForTvAndRadio() {
        val expected = listOf("sa", "ae", "qa", "bh", "om", "kw", "ye", "ma", "dz", "tn", "eg")
        val tv = com.masar.app.data.repository.PreloadedMediaCatalog.tvChannels()
        val radio = com.masar.app.data.repository.PreloadedMediaCatalog.radioStations()
        for (cc in expected) {
            assertTrue("Missing preloaded TV for $cc", tv.any { it.countryCode == cc })
            assertTrue("Missing preloaded Radio for $cc", radio.any { it.countryCode == cc })
        }
        assertTrue(tv.all { it.streamUrl.startsWith("http") && !it.streamUrl.contains("m3u8-byte.alwaysdata.net") })
        assertTrue(radio.all { it.streamUrl.startsWith("http") })
    }
}
