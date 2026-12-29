package com.masar.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RadioBrowserStationDto(
    @SerializedName("stationuuid") val stationUuid: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("url_resolved") val urlResolved: String? = null,
    @SerializedName("favicon") val favicon: String? = null,
    @SerializedName("tags") val tags: String? = null,
    @SerializedName("bitrate") val bitrate: Int? = null,
    @SerializedName("countrycode") val countryCode: String? = null,
    @SerializedName("hls") val hls: Int? = null
)

data class ItunesSearchResponseDto(
    @SerializedName("resultCount") val resultCount: Int? = null,
    @SerializedName("results") val results: List<ItunesPodcastDto>? = null
)

data class ItunesPodcastDto(
    @SerializedName("collectionId") val collectionId: Long? = null,
    @SerializedName("collectionName") val collectionName: String? = null,
    @SerializedName("artistName") val artistName: String? = null,
    @SerializedName("feedUrl") val feedUrl: String? = null,
    @SerializedName("artworkUrl600") val artworkUrl600: String? = null,
    @SerializedName("artworkUrl100") val artworkUrl100: String? = null,
    @SerializedName("primaryGenreName") val primaryGenreName: String? = null
)

data class GithubReleaseDto(
    @SerializedName("tag_name") val tagName: String? = null,
    @SerializedName("html_url") val htmlUrl: String? = null,
    @SerializedName("body") val body: String? = null,
    @SerializedName("assets") val assets: List<GithubAssetDto>? = null
)

data class GithubAssetDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("browser_download_url") val downloadUrl: String? = null
)
