package com.masar.app.data.remote

import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.TvChannel
import java.security.MessageDigest

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(content: String, countryCode: String): List<TvChannel> {
        val result = ArrayList<TvChannel>()
        val seenUrls = HashSet<String>()
        val lines = content.lineSequence()

        var pendingAttrs: Map<String, String>? = null
        var pendingTitle: String? = null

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
            } else if (line.startsWith("#")) {
                // Skip #EXTM3U, #EXTVLCOPT, #KODIPROP etc., preserving pending #EXTINF
                continue
            } else if (line.startsWith("http://", ignoreCase = true) ||
                line.startsWith("https://", ignoreCase = true)
            ) {
                val attrs = pendingAttrs
                val rawTitle = pendingTitle.orEmpty()
                pendingAttrs = null
                pendingTitle = null

                if (attrs == null) continue
                if (!seenUrls.add(line)) continue
                if (ArabicMediaNormalizer.shouldExcludeChannel(rawTitle)) continue

                val tvgId = attrs["tvg-id"].orEmpty()
                val logoUrl = attrs["tvg-logo"].orEmpty().trim()
                val groupTitle = attrs["group-title"].orEmpty().trim()
                val normalizedName = ArabicMediaNormalizer.normalizeTvChannelName(rawTitle)
                val categoryArabic = ArabicMediaNormalizer.normalizeCategory(groupTitle)
                val qualityTag = ArabicMediaNormalizer.extractQualityTag(rawTitle)
                val id = stableId("$countryCode|$tvgId|$line")

                result.add(
                    TvChannel(
                        id = id,
                        countryCode = countryCode.lowercase(),
                        nameArabic = normalizedName,
                        streamUrl = line,
                        logoUrl = if (logoUrl.startsWith("http")) logoUrl else "",
                        categoryArabic = categoryArabic,
                        qualityTag = qualityTag
                    )
                )
            }
        }
        return result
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
