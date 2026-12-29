package com.masar.app.data.remote

import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.StreamSource
import com.masar.app.domain.model.TvChannel
import java.security.MessageDigest

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val rawIpHttpRegex = Regex("""^http://\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}(:\d+)?/""", RegexOption.IGNORE_CASE)

    private val deadHosts = listOf(
        "m3u8-byte.alwaysdata.net",
        "livesstream.work.gd"
    )

    private val audioOnlyRadioPatterns = listOf(
        "al riyadh radio",
        "alkhuzama radio",
        "jeddah radio",
        "nidae alislam radio",
        "panorama fm",
        "rotana fm",
        "saudia radio",
        "mbc loud",
        "mbc mood",
        "pulse95 radio",
        "sharjah radio",
        "watar radio",
        "el radio 9090 fm",
        "mosaique fm",
        "asharq radio",
        "holy quran radio"
    )

    private val reliableCdnHosts = listOf(
        "edgenextcdn.net",
        "cloudfront.net",
        "akamaized.net",
        "cdn-redge.media",
        "easybroadcast.io",
        "itworkscdn.net",
        "kwikmotion.com",
        "live-news.asharq.com",
        "live.alarabiya.net",
        "hibridcdn.net",
        "infomaniak.com",
        "cdnsun.net",
        "creacast.com",
        "amagi.tv"
    )

    private data class ParsedCandidate(
        val channel: TvChannel,
        val score: Int
    )

    fun parse(content: String, countryCode: String): List<TvChannel> {
        val candidates = ArrayList<ParsedCandidate>()
        val seenUrls = HashSet<String>()
        val lines = content.lineSequence()

        var pendingAttrs: Map<String, String>? = null
        var pendingTitle: String? = null
        var pendingReferrer = ""
        var pendingUserAgent = ""

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val attrs = HashMap<String, String>()
                val commaIdx = findTitleComma(line)
                val metaPart = if (commaIdx >= 0) line.substring(0, commaIdx) else line
                pendingTitle = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                    line.substring(commaIdx + 1).trim()
                } else {
                    ""
                }
                for (match in attrRegex.findAll(metaPart)) {
                    attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                }
                pendingAttrs = attrs
                pendingReferrer = attrs["http-referrer"].orEmpty().trim()
                pendingUserAgent = attrs["http-user-agent"].orEmpty().trim()
            } else if (line.startsWith("#EXTVLCOPT:", ignoreCase = true)) {
                val opt = line.substringAfter(":", "").trim()
                when {
                    opt.startsWith("http-referrer=", ignoreCase = true) -> {
                        val v = opt.substringAfter("=", "").trim()
                        if (v.isNotEmpty()) pendingReferrer = v
                    }
                    opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                        val v = opt.substringAfter("=", "").trim()
                        if (v.isNotEmpty()) pendingUserAgent = v
                    }
                }
            } else if (line.startsWith("#")) {
                continue
            } else if (line.startsWith("http://", ignoreCase = true) ||
                line.startsWith("https://", ignoreCase = true)
            ) {
                val attrs = pendingAttrs
                val rawTitle = pendingTitle.orEmpty()
                val referrer = pendingReferrer
                val userAgent = pendingUserAgent

                pendingAttrs = null
                pendingTitle = null
                pendingReferrer = ""
                pendingUserAgent = ""

                if (attrs == null) continue
                if (!seenUrls.add(line)) continue
                if (ArabicMediaNormalizer.shouldExcludeChannel(rawTitle)) continue
                if (isAudioOnlyRadio(rawTitle)) continue
                if (isDeadHost(line)) continue

                val tvgId = attrs["tvg-id"].orEmpty()
                val logoUrl = attrs["tvg-logo"].orEmpty().trim()
                val groupTitle = attrs["group-title"].orEmpty().trim()
                val normalizedName = ArabicMediaNormalizer.normalizeTvChannelName(rawTitle)
                val categoryArabic = ArabicMediaNormalizer.normalizeCategory(groupTitle)
                val qualityTag = ArabicMediaNormalizer.extractQualityTag(rawTitle)
                val id = stableId("$countryCode|$tvgId|$line")
                val score = scoreStream(line, rawTitle)

                candidates.add(
                    ParsedCandidate(
                        channel = TvChannel(
                            id = id,
                            countryCode = countryCode.lowercase(),
                            nameArabic = normalizedName,
                            streamUrl = line,
                            logoUrl = if (logoUrl.startsWith("http")) logoUrl else "",
                            categoryArabic = categoryArabic,
                            qualityTag = qualityTag,
                            userAgent = userAgent,
                            referrer = referrer
                        ),
                        score = score
                    )
                )
            }
        }

        // Group same-channel alternates keeping exact per-mirror headers
        val grouped = LinkedHashMap<String, MutableList<ParsedCandidate>>()
        for (c in candidates) {
            val key = baseChannelGroupKey(c.channel.nameArabic)
            grouped.getOrPut(key) { ArrayList() }.add(c)
        }

        val scoredPrimaries = ArrayList<ParsedCandidate>()
        for ((_, group) in grouped) {
            val sorted = group.sortedByDescending { it.score }
            val primary = sorted.first()
            val alternates = sorted.drop(1)
                .map { StreamSource(it.channel.streamUrl, it.channel.userAgent, it.channel.referrer) }
                .filter { it.url != primary.channel.streamUrl }
                .distinctBy { it.url }
            val bestLogo = primary.channel.logoUrl.ifBlank {
                sorted.firstOrNull { it.channel.logoUrl.isNotBlank() }?.channel?.logoUrl.orEmpty()
            }
            val merged = primary.channel.copy(
                logoUrl = bestLogo,
                alternateSources = alternates
            )
            scoredPrimaries.add(ParsedCandidate(merged, primary.score))
        }

        return scoredPrimaries.sortedByDescending { it.score }.map { it.channel }
    }

    private fun baseChannelGroupKey(normalizedName: String): String {
        val compact = normalizedName.replace(" ", "")
        return when {
            compact.startsWith("دوزيم") -> "2m_group"
            else -> normalizedName
        }
    }

    private fun isAudioOnlyRadio(rawTitle: String): Boolean {
        val lower = rawTitle.lowercase()
        return audioOnlyRadioPatterns.any { lower.contains(it) }
    }

    private fun isDeadHost(url: String): Boolean {
        val lower = url.lowercase()
        return deadHosts.any { lower.contains(it) }
    }

    private fun scoreStream(url: String, rawTitle: String): Int {
        var score = 0
        val lowerUrl = url.lowercase()
        val lowerTitle = rawTitle.lowercase()

        if (lowerUrl.startsWith("https://")) score += 50
        if (reliableCdnHosts.any { lowerUrl.contains(it) }) score += 40
        if (rawIpHttpRegex.containsMatchIn(lowerUrl)) score -= 45
        if (lowerTitle.contains("[geo-blocked]")) score -= 30
        if (lowerTitle.contains("[not 24/7]")) score -= 25
        if (lowerTitle.contains("1080p")) score += 10
        else if (lowerTitle.contains("720p")) score += 6
        else if (lowerTitle.contains("540p") || lowerTitle.contains("576p")) score += 3
        if (lowerUrl.contains("playlist.m3u8") || lowerUrl.contains("manifest.m3u8")) score += 4

        return score
    }

    private fun findTitleComma(line: String): Int {
        var inQuotes = false
        for (i in line.indices) {
            when (line[i]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) return i
            }
        }
        return -1
    }

    private fun stableId(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
