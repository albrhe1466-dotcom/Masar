package com.masar.app.data.remote

import com.masar.app.data.remote.dto.GithubReleaseDto
import com.masar.app.data.remote.dto.ItunesSearchResponseDto
import com.masar.app.data.remote.dto.RadioBrowserStationDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface IptvService {
    @GET
    suspend fun fetchPlaylist(@Url url: String): String
}

interface RadioBrowserService {
    @GET
    suspend fun getStationsByCountry(@Url fullUrl: String): List<RadioBrowserStationDto>
}

interface ItunesPodcastService {
    @GET("search?media=podcast&limit=20")
    suspend fun searchPodcasts(@Query("term") term: String): ItunesSearchResponseDto
}

interface GithubReleaseService {
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GithubReleaseDto
}
