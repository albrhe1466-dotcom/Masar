package com.masar.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.PodcastShow
import com.masar.app.domain.model.RadioStation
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
    val fallbackUrlsSerialized: String = "",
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
        fallbackUrls = fallbackUrlsSerialized
            .split("\n")
            .map { it.trim() }
            .filter { it.startsWith("http") },
        userAgent = userAgent,
        referrer = referrer
    )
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
    val isCustom: Boolean,
    val updatedAtMillis: Long
) {
    fun toDomain() = PodcastShow(
        feedUrl = feedUrl,
        title = title,
        author = author,
        description = description,
        artworkUrl = artworkUrl,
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
