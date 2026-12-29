package com.masar.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masar.app.data.local.UserPreferencesRepository
import com.masar.app.data.repository.PodcastDownloader
import com.masar.app.data.repository.UpdateChecker
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.ThemeMode
import com.masar.app.domain.model.UpdateStatus
import com.masar.app.domain.model.VideoQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StorageStats(
    val downloadedPodcastsBytes: Long = 0L,
    val tempCacheBytes: Long = 0L,
    val clearedNoticeArabic: String? = null
)

class SettingsViewModel(
    private val preferences: UserPreferencesRepository,
    private val downloader: PodcastDownloader,
    private val updateChecker: UpdateChecker
) : ViewModel() {

    val settings = preferences.settings

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _updateStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val updateStatus: StateFlow<UpdateStatus> = _updateStatus.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun setVideoQuality(quality: VideoQuality) {
        viewModelScope.launch { preferences.setVideoQuality(quality) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { preferences.setFontScale(scale) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAutoPlay(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoPlay(enabled) }
    }

    fun setBufferProfile(profile: BufferProfile) {
        viewModelScope.launch { preferences.setBufferProfile(profile) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferences.setKeepScreenOn(enabled) }
    }

    fun setDefaultCountry(countryCode: String) {
        viewModelScope.launch { preferences.setDefaultCountry(countryCode) }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val podcasts = downloader.getDownloadedSizeBytes()
            val cache = downloader.getTemporaryCacheSizeBytes()
            _storageStats.value = StorageStats(podcasts, cache, null)
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            downloader.clearTemporaryCache()
            val podcasts = downloader.getDownloadedSizeBytes()
            val cache = downloader.getTemporaryCacheSizeBytes()
            _storageStats.value = StorageStats(
                downloadedPodcastsBytes = podcasts,
                tempCacheBytes = cache,
                clearedNoticeArabic = "تم مسح الذاكرة المؤقتة بنجاح"
            )
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _updateStatus.value = UpdateStatus.Checking
            _updateStatus.value = updateChecker.checkForUpdates()
        }
    }
}
