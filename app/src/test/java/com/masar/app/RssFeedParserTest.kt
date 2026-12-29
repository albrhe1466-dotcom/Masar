package com.masar.app

import com.masar.app.data.remote.RssFeedParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RssFeedParserTest {

    @Test
    fun parsesItunesImageAndEpisodeEnclosureAndDurations() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
              <channel>
                <title>فنجان</title>
                <itunes:author>ثمانية</itunes:author>
                <description>حوارات عربية</description>
                <itunes:image href="https://example.com/show.jpg" />
                <item>
                  <guid>ep-1</guid>
                  <title>الحلقة الأولى</title>
                  <description>وصف &amp; تفاصيل</description>
                  <itunes:duration>01:02:03</itunes:duration>
                  <pubDate>Mon, 20 Oct 2025 10:00:00 +0000</pubDate>
                  <enclosure url="https://example.com/ep1.mp3" type="audio/mpeg" />
                </item>
                <item>
                  <guid>ep-2</guid>
                  <title>الحلقة الثانية</title>
                  <itunes:duration>1850</itunes:duration>
                  <enclosure url="https://example.com/ep2.m4a" type="audio/mp4" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = RssFeedParser.parse(xml, "https://example.com/feed.rss")
        assertEquals("فنجان", parsed.show.title)
        assertEquals("ثمانية", parsed.show.author)
        assertEquals("https://example.com/show.jpg", parsed.show.artworkUrl)
        assertEquals(2, parsed.episodes.size)
        assertEquals(3723L, parsed.episodes[0].durationSeconds)
        assertEquals("https://example.com/show.jpg", parsed.episodes[0].artworkUrl)
        assertEquals(1850L, parsed.episodes[1].durationSeconds)
        assertTrue(parsed.episodes[0].publishedAtMillis > 0L)
    }
}
