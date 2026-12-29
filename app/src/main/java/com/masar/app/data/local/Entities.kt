package com.masar.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.PodcastShow
import com.masar.app.domain.model.RadioStation
import com.masar.app.domain.model.StreamSource
import com.masar.app.domain.model.TvChannel

@Entity(tableName = "tv_channels")
data class TvChannelEntity(
    @PrimaryKey val id: String,
    val countryCode: String,
    val nameArabic: String,
    val streamUrl: String,
    val logoUrl: String,
    val categoryArabic: String,
    val qualityTag: String,
    val alternateSourcesSerialized: String = "",
    val userAgent: String = "",
    val referrer: String = "",
    val sortOrder: Int,
    val updatedAtMillis: Long
) {
    fun toDomain() = TvChannel(
        id = id,
        countryCode = countryCode,
        nameArabic = nameArabic,
        streamUrl = streamUrl,
        logoUrl = logoUrl,
        categoryArabic = categoryArabic,
        qualityTag = qualityTag,
        alternateSources = decodeStreamSources(alternateSourcesSerialized),
        userAgent = userAgent,
        referrer = referrer
    )

    companion object {
        fun encodeStreamSources(sources: List<StreamSource>): String =
            sources.joinToString("\n") { s ->
                "${s.url}\t${s.userAgent.replace("\t", " ").replace("\n", " ")}\t${s.referrer.replace("\t", " ").replace("\n", " ")}"
            }

        fun decodeStreamSources(raw: String): List<StreamSource> {
            if (raw.isBlank()) return emptyList()
            return raw.lineSequence()
                .mapNotNull { line ->
                    val parts = line.split("\t")
                    val url = parts.getOrNull(0)?.trim().orEmpty()
                    if (!url.startsWith("http")) return@mapNotNull null
                    StreamSource(
                        url = url,
                        userAgent = parts.getOrNull(1)?.trim().orEmpty(),
                        referrer = parts.getOrNull(2)?.trim().orEmpty()
                    )
                }
                .toList()
        }
    }
}

@Entity(tableName = "radio_stations")
data class RadioStationEntity(
    @PrimaryKey val uuid: String,
    val countryCode: String,
    val nameArabic: String,
    val streamUrl: String,
    val logoUrl: String,
    val tagsArabic: String,
    val bitrate: Int,
    val sortOrder: Int,
    val updatedAtMillis: Long
) {
    fun toDomain() = RadioStation(
        uuid = uuid,
        countryCode = countryCode,
        nameArabic = nameArabic,
        streamUrl = streamUrl,
        logoUrl = logoUrl,
        tagsArabic = tagsArabic,
        bitrate = bitrate
    )
}

@Entity(tableName = "podcast_shows")
data class PodcastShowEntity(
    @PrimaryKey val feedUrl: String,
    val title: String,
    val author: String,
    val description: String,
    val artworkUrl: String,
    val countryCode: String = "sa",
    val isCustom: Boolean,
    val updatedAtMillis: Long
) {
    fun toDomain() = PodcastShow(
        feedUrl = feedUrl,
        title = title,
        author = author,
        description = description,
        artworkUrl = artworkUrl,
        countryCode = countryCode,
        isCustom = isCustom
    )
}

@Entity(tableName = "podcast_episodes")
data class PodcastEpisodeEntity(
    @PrimaryKey val id: String,
    val showFeedUrl: String,
    val showTitle: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val artworkUrl: String,
    val durationSeconds: Long,
    val publishedAtMillis: Long,
    val localFilePath: String?,
    val isDownloaded: Boolean
) {
    fun toDomain() = PodcastEpisode(
        id = id,
        showFeedUrl = showFeedUrl,
        showTitle = showTitle,
        title = title,
        description = description,
        audioUrl = audioUrl,
        artworkUrl = artworkUrl,
        durationSeconds = durationSeconds,
        publishedAtMillis = publishedAtMillis,
        localFilePath = localFilePath,
        isDownloaded = isDownloaded
    )
}
