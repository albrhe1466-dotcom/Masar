package com.masar.app.data.remote

import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.PodcastShow
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import java.security.MessageDigest
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

data class ParsedPodcastFeed(
    val show: PodcastShow,
    val episodes: List<PodcastEpisode>
)

object RssFeedParser {

    fun parse(xml: String, feedUrl: String, isCustom: Boolean = false, maxEpisodes: Int = 40): ParsedPodcastFeed {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
        }
        val cleanedXml = xml.trimStart('\uFEFF', ' ', '\n', '\r')
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(cleanedXml)))
        val channelNode = doc.getElementsByTagName("channel").item(0) as? Element
            ?: return ParsedPodcastFeed(
                show = PodcastShow(
                    feedUrl = feedUrl,
                    title = "بودكاست عربي",
                    author = "بودكاست",
                    description = "",
                    artworkUrl = "",
                    isCustom = isCustom
                ),
                episodes = emptyList()
            )

        val showTitle = childText(channelNode, "title")
        val showAuthor = childText(channelNode, "itunes:author")
            .ifBlank { childText(channelNode, "author") }
        val showDescription = childText(channelNode, "description")
            .ifBlank { childText(channelNode, "itunes:summary") }
        var showArtwork = childAttr(channelNode, "itunes:image", "href")
        if (!showArtwork.startsWith("http")) {
            val imageEl = childElement(channelNode, "image")
            val urlText = if (imageEl != null) childText(imageEl, "url") else ""
            showArtwork = if (urlText.startsWith("http")) urlText else ""
        }

        val normalizedShowTitle = ArabicMediaNormalizer.normalizePodcastLabel(showTitle)
            .ifBlank { "بودكاست عربي" }

        val episodes = ArrayList<PodcastEpisode>()
        val children = channelNode.childNodes
        for (i in 0 until children.length) {
            if (episodes.size >= maxEpisodes) break
            val node = children.item(i)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            if (!node.nodeName.equals("item", ignoreCase = true)) continue
            val itemEl = node as Element

            val audioUrl = childAttr(itemEl, "enclosure", "url").trim()
            if (!audioUrl.startsWith("http")) continue

            val guid = childText(itemEl, "guid")
            val itemTitle = childText(itemEl, "title")
            val itemDesc = childText(itemEl, "description")
                .ifBlank { childText(itemEl, "itunes:summary") }
            val itemArt = childAttr(itemEl, "itunes:image", "href")
                .takeIf { it.startsWith("http") }
                ?: showArtwork
            val durationSec = parseDurationSeconds(childText(itemEl, "itunes:duration"))
            val pubMillis = parsePubDateMillis(childText(itemEl, "pubDate"))

            val idKey = guid.ifBlank { "$feedUrl|$audioUrl" }
            episodes.add(
                PodcastEpisode(
                    id = hashId(idKey),
                    showFeedUrl = feedUrl,
                    showTitle = normalizedShowTitle,
                    title = ArabicMediaNormalizer.normalizePodcastLabel(itemTitle)
                        .ifBlank { "حلقة بودكاست" },
                    description = ArabicMediaNormalizer.normalizePodcastLabel(itemDesc).take(320),
                    audioUrl = audioUrl,
                    artworkUrl = itemArt,
                    durationSeconds = durationSec,
                    publishedAtMillis = pubMillis
                )
            )
        }

        val show = PodcastShow(
            feedUrl = feedUrl,
            title = normalizedShowTitle,
            author = ArabicMediaNormalizer.normalizePodcastLabel(showAuthor).ifBlank { "بودكاست" },
            description = ArabicMediaNormalizer.normalizePodcastLabel(showDescription).take(320),
            artworkUrl = showArtwork,
            isCustom = isCustom
        )
        return ParsedPodcastFeed(show = show, episodes = episodes)
    }

    private fun childElement(parent: Element, name: String): Element? {
        val target = name.lowercase(Locale.ROOT)
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && node.nodeName.lowercase(Locale.ROOT) == target) {
                return node as Element
            }
        }
        return null
    }

    private fun childText(parent: Element, name: String): String =
        childElement(parent, name)?.textContent?.trim().orEmpty()

    private fun childAttr(parent: Element, name: String, attr: String): String =
        childElement(parent, name)?.getAttribute(attr)?.trim().orEmpty()

    fun parseDurationSeconds(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        if (clean.all { it.isDigit() }) {
            return clean.toLongOrNull() ?: 0L
        }
        val parts = clean.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            2 -> parts[0] * 60L + parts[1]
            1 -> parts[0]
            else -> 0L
        }
    }

    fun parsePubDateMillis(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        return try {
            ZonedDateTime.parse(clean, DateTimeFormatter.RFC_1123_DATE_TIME)
                .toInstant()
                .toEpochMilli()
        } catch (_: Exception) {
            try {
                ZonedDateTime.parse(clean).toInstant().toEpochMilli()
            } catch (_: Exception) {
                0L
            }
        }
    }

    private fun hashId(key: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(key.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
