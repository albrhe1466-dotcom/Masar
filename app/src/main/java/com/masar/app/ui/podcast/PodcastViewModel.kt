package com.masar.app.ui.podcast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masar.app.data.repository.PodcastDownloader
import com.masar.app.data.repository.PodcastRepository
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.PodcastShow
import com.masar.app.player.AudioPlaybackController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PodcastTabFilter(val labelArabic: String) {
    SHOWS("البرامج"),
    DOWNLOADED("المحفوظات بدون إنترنت")
}

data class PodcastUiState(
    val filter: PodcastTabFilter = PodcastTabFilter.SHOWS,
    val shows: List<PodcastShow> = emptyList(),
    val selectedShow: PodcastShow? = null,
    val episodes: List<PodcastEpisode> = emptyList(),
    val downloadedEpisodes: List<PodcastEpisode> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<PodcastShow> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingEpisodes: Boolean = false,
    val showAddRssDialog: Boolean = false,
    val rssMessageArabic: String? = null,
    val errorArabic: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PodcastViewModel(
    private val repository: PodcastRepository,
    private val downloader: PodcastDownloader,
    private val audioController: AudioPlaybackController
) : ViewModel() {

    private val _selectedFeedUrl = MutableStateFlow<String?>(null)
    private val _uiState = MutableStateFlow(PodcastUiState())
    val uiState: StateFlow<PodcastUiState> = _uiState.asStateFlow()
    val downloadProgress: StateFlow<Map<String, Float>> = downloader.downloadProgress

    private val activeDownloads = HashMap<String, Job>()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.observeShows().collect { shows ->
                _uiState.update { it.copy(shows = shows) }
            }
        }
        viewModelScope.launch {
            repository.observeDownloadedEpisodes().collect { saved ->
                _uiState.update { it.copy(downloadedEpisodes = saved) }
            }
        }
        viewModelScope.launch {
            _selectedFeedUrl.flatMapLatest { feedUrl ->
                if (feedUrl.isNullOrBlank()) flowOf(emptyList())
                else repository.observeEpisodesForShow(feedUrl)
            }.collect { episodes ->
                _uiState.update {
                    it.copy(
                        episodes = episodes,
                        isLoadingEpisodes = if (episodes.isNotEmpty()) false else it.isLoadingEpisodes
                    )
                }
            }
        }
    }

    fun setFilter(filter: PodcastTabFilter) {
        _uiState.update { it.copy(filter = filter, selectedShow = null) }
        _selectedFeedUrl.value = null
    }

    fun openShow(show: PodcastShow) {
        _selectedFeedUrl.value = show.feedUrl
        _uiState.update {
            it.copy(
                selectedShow = show,
                isLoadingEpisodes = true,
                errorArabic = null
            )
        }
        viewModelScope.launch {
            val result = repository.refreshShowEpisodes(show.feedUrl, isCustom = show.isCustom)
            result.onFailure {
                if (_uiState.value.episodes.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoadingEpisodes = false,
                            errorArabic = "تعذر تحميل حلقات هذا البرنامج حالياً، تأكد من الاتصال بالإنترنت"
                        )
                    }
                }
            }.onSuccess {
                _uiState.update { it.copy(isLoadingEpisodes = false) }
            }
        }
    }

    fun closeShow() {
        _selectedFeedUrl.value = null
        _uiState.update { it.copy(selectedShow = null, episodes = emptyList(), errorArabic = null) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
        }
    }

    fun executeSearch() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, errorArabic = null) }
            val result = repository.searchArabicPodcasts(q)
            result.onSuccess { list ->
                _uiState.update { it.copy(searchResults = list, isSearching = false) }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        errorArabic = "تعذر البحث حالياً، تأكد من الاتصال بالإنترنت"
                    )
                }
            }
        }
    }

    fun subscribeAndOpen(show: PodcastShow) {
        viewModelScope.launch {
            repository.subscribeShow(show)
            _uiState.update { it.copy(searchQuery = "", searchResults = emptyList()) }
            openShow(show)
        }
    }

    fun setAddRssDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showAddRssDialog = visible, rssMessageArabic = null) }
    }

    fun addCustomFeed(url: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(rssMessageArabic = "جاري جلب البرنامج...") }
            val result = repository.addCustomRssFeed(url)
            result.onSuccess { show ->
                _uiState.update { it.copy(showAddRssDialog = false, rssMessageArabic = null) }
                openShow(show)
            }.onFailure {
                _uiState.update {
                    it.copy(rssMessageArabic = "تعذر قراءة الرابط، تأكد أنه رابط تغذية بودكاست صالح")
                }
            }
        }
    }

    fun playEpisode(episode: PodcastEpisode) {
        audioController.playPodcastEpisode(episode)
    }

    fun toggleDownload(episode: PodcastEpisode) {
        if (episode.isDownloaded) {
            viewModelScope.launch { downloader.deleteDownload(episode) }
            return
        }
        val running = activeDownloads[episode.id]
        if (running != null && running.isActive) {
            running.cancel()
            activeDownloads.remove(episode.id)
            return
        }
        activeDownloads[episode.id] = viewModelScope.launch {
            downloader.downloadEpisode(episode)
            activeDownloads.remove(episode.id)
        }
    }
}
