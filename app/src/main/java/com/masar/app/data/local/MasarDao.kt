package com.masar.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MasarDao {

    // TV Channels
    @Query("SELECT * FROM tv_channels WHERE countryCode = :countryCode ORDER BY sortOrder ASC")
    fun observeTvChannels(countryCode: String): Flow<List<TvChannelEntity>>

    @Query("SELECT * FROM tv_channels WHERE countryCode = :countryCode ORDER BY sortOrder ASC")
    suspend fun getTvChannels(countryCode: String): List<TvChannelEntity>

    @Query("SELECT MAX(updatedAtMillis) FROM tv_channels WHERE countryCode = :countryCode")
    suspend fun getTvLastUpdated(countryCode: String): Long?

    @Query("SELECT * FROM tv_channels WHERE id = :id LIMIT 1")
    suspend fun getTvChannelById(id: String): TvChannelEntity?

    @Query("DELETE FROM tv_channels WHERE countryCode = :countryCode")
    suspend fun deleteTvChannelsForCountry(countryCode: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTvChannels(items: List<TvChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTvChannelsIgnore(items: List<TvChannelEntity>)

    @Transaction
    suspend fun replaceTvChannelsForCountry(countryCode: String, items: List<TvChannelEntity>) {
        deleteTvChannelsForCountry(countryCode)
        insertTvChannels(items)
    }

    // Radio Stations
    @Query("SELECT * FROM radio_stations WHERE countryCode = :countryCode ORDER BY sortOrder ASC")
    fun observeRadioStations(countryCode: String): Flow<List<RadioStationEntity>>

    @Query("SELECT * FROM radio_stations WHERE countryCode = :countryCode ORDER BY sortOrder ASC")
    suspend fun getRadioStations(countryCode: String): List<RadioStationEntity>

    @Query("SELECT MAX(updatedAtMillis) FROM radio_stations WHERE countryCode = :countryCode")
    suspend fun getRadioLastUpdated(countryCode: String): Long?

    @Query("SELECT * FROM radio_stations WHERE uuid = :uuid LIMIT 1")
    suspend fun getRadioStationById(uuid: String): RadioStationEntity?

    @Query("DELETE FROM radio_stations WHERE countryCode = :countryCode")
    suspend fun deleteRadioStationsForCountry(countryCode: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRadioStations(items: List<RadioStationEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRadioStationsIgnore(items: List<RadioStationEntity>)

    @Transaction
    suspend fun replaceRadioStationsForCountry(countryCode: String, items: List<RadioStationEntity>) {
        deleteRadioStationsForCountry(countryCode)
        insertRadioStations(items)
    }

    // Podcast Shows
    @Query("SELECT * FROM podcast_shows ORDER BY isCustom DESC, rowid ASC")
    fun observePodcastShows(): Flow<List<PodcastShowEntity>>

    @Query("SELECT * FROM podcast_shows WHERE countryCode = :countryCode ORDER BY isCustom DESC, rowid ASC")
    fun observePodcastShowsByCountry(countryCode: String): Flow<List<PodcastShowEntity>>

    @Query("SELECT COUNT(*) FROM podcast_shows")
    suspend fun getPodcastShowCount(): Int

    @Query("SELECT * FROM podcast_shows WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getPodcastShow(feedUrl: String): PodcastShowEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPodcastShowsIgnore(shows: List<PodcastShowEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPodcastShow(show: PodcastShowEntity)

    @Query("DELETE FROM podcast_shows WHERE feedUrl = :feedUrl")
    suspend fun deletePodcastShow(feedUrl: String)

    // Podcast Episodes
    @Query("SELECT * FROM podcast_episodes WHERE showFeedUrl = :feedUrl ORDER BY publishedAtMillis DESC")
    fun observeEpisodesForShow(feedUrl: String): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE isDownloaded = 1 ORDER BY publishedAtMillis DESC")
    fun observeDownloadedEpisodes(): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE showFeedUrl = :feedUrl")
    suspend fun getEpisodesForShow(feedUrl: String): List<PodcastEpisodeEntity>

    @Query("SELECT * FROM podcast_episodes WHERE id = :id LIMIT 1")
    suspend fun getEpisodeById(id: String): PodcastEpisodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisodes(episodes: List<PodcastEpisodeEntity>)

    @Query("UPDATE podcast_episodes SET isDownloaded = :downloaded, localFilePath = :localPath WHERE id = :id")
    suspend fun updateEpisodeDownloadState(id: String, downloaded: Boolean, localPath: String?)

    @Query("DELETE FROM podcast_episodes WHERE showFeedUrl = :feedUrl AND isDownloaded = 0")
    suspend fun deleteNonDownloadedEpisodesForShow(feedUrl: String)

    // Cache clearing (preserves downloaded podcast episodes)
    @Query("DELETE FROM tv_channels")
    suspend fun clearAllTvChannels()

    @Query("DELETE FROM radio_stations")
    suspend fun clearAllRadioStations()
}
