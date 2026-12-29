package com.masar.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masar.app.di.MasarContainer
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.TvChannel
import com.masar.app.domain.model.UserSettings
import com.masar.app.ui.components.MasarBottomBar
import com.masar.app.ui.components.MasarTab
import com.masar.app.ui.components.MiniAudioPlayerBar
import com.masar.app.ui.podcast.FullAudioPlayerSheet
import com.masar.app.ui.podcast.PodcastScreen
import com.masar.app.ui.podcast.PodcastViewModel
import com.masar.app.ui.radio.RadioScreen
import com.masar.app.ui.radio.RadioViewModel
import com.masar.app.ui.settings.SettingsScreen
import com.masar.app.ui.settings.SettingsViewModel
import com.masar.app.ui.splash.SplashScreen
import com.masar.app.ui.theme.MasarTheme
import com.masar.app.ui.tv.LiveTvPlayerScreen
import com.masar.app.ui.tv.LiveTvScreen
import com.masar.app.ui.tv.LiveTvViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun MasarApp(container: MasarContainer) {
    val context = LocalContext.current
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val audioState by container.audioController.state.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(MasarTab.HOME) }
    var activeTvSession by remember { mutableStateOf<Pair<TvChannel, List<TvChannel>>?>(null) }
    var showFullAudioSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* playback proceeds either way */ }

    fun ensureNotificationPermissionForBackgroundAudio() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val tvViewModel = remember {
        LiveTvViewModel(container.liveTvRepository, container.preferences, SupportedCountries.SAUDI_ARABIA.code)
    }
    val radioViewModel = remember {
        RadioViewModel(
            container.radioRepository,
            container.preferences,
            container.audioController,
            container.fmController,
            SupportedCountries.SAUDI_ARABIA.code
        )
    }
    val podcastViewModel = remember {
        PodcastViewModel(
            container.podcastRepository,
            container.podcastDownloader,
            container.audioController,
            SupportedCountries.SAUDI_ARABIA.code
        )
    }
    val settingsViewModel = remember {
        SettingsViewModel(container.preferences, container.podcastDownloader, container.updateChecker)
    }

    // Silent pre-fetch during animated splash screen + apply saved default country & Auto-Play
    LaunchedEffect(Unit) {
        val initialSettings = container.preferences.settings.first()
        val defaultCountry = SupportedCountries.fromCode(initialSettings.defaultCountryCode)
        tvViewModel.selectCountry(defaultCountry)
        radioViewModel.selectCountry(defaultCountry)
        podcastViewModel.selectCountry(defaultCountry)

        // Instant 0ms local seed for ALL 11 countries (zero shimmer, zero connection storm on car screens!)
        container.liveTvRepository.ensureSeeded()
        container.radioRepository.ensureSeeded()
        container.podcastRepository.ensureSeeded()

        // Silently enrich ONLY the active default country in the background
        launch { container.liveTvRepository.refreshCountry(defaultCountry.code, force = false) }
        launch { container.radioRepository.refreshCountry(defaultCountry.code, force = false) }

        delay(1_450L)
        showSplash = false

        if (initialSettings.autoPlayEnabled && initialSettings.lastPlayedId.isNotBlank()) {
            when (initialSettings.lastPlayedType) {
                "tv" -> {
                    val ch = container.liveTvRepository.getChannelById(initialSettings.lastPlayedId)
                    if (ch != null) {
                        val list = container.liveTvRepository.getChannelsSnapshot(ch.countryCode).ifEmpty { listOf(ch) }
                        activeTvSession = ch to list
                    }
                }
                "radio" -> {
                    val st = container.radioRepository.getStationById(initialSettings.lastPlayedId)
                    if (st != null) {
                        container.audioController.playRadioStation(st)
                    }
                }
            }
        }
    }

    val tvState by tvViewModel.uiState.collectAsStateWithLifecycle()
    val radioState by radioViewModel.uiState.collectAsStateWithLifecycle()
    val fmState by radioViewModel.fmState.collectAsStateWithLifecycle()
    val podcastState by podcastViewModel.uiState.collectAsStateWithLifecycle()
    val downloadProgress by podcastViewModel.downloadProgress.collectAsStateWithLifecycle()
    val storageStats by settingsViewModel.storageStats.collectAsStateWithLifecycle()
    val updateStatus by settingsViewModel.updateStatus.collectAsStateWithLifecycle()

    MasarTheme(themeMode = settings.themeMode, fontScale = settings.fontScale) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (!showSplash && activeTvSession == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_tab_transition"
                        ) { tab ->
                            when (tab) {
                                MasarTab.HOME -> LiveTvScreen(
                                    uiState = tvState,
                                    onCountrySelected = tvViewModel::selectCountry,
                                    onCategorySelected = tvViewModel::selectCategory,
                                    onChannelClicked = { channel, list ->
                                        container.audioController.pause()
                                        tvViewModel.markChannelPlayed(channel)
                                        activeTvSession = channel to list
                                    },
                                    onRetry = tvViewModel::retry
                                )

                                MasarTab.PODCASTS -> PodcastScreen(
                                    uiState = podcastState,
                                    downloadProgress = downloadProgress,
                                    onCountrySelected = podcastViewModel::selectCountry,
                                    onFilterSelected = podcastViewModel::setFilter,
                                    onShowClicked = podcastViewModel::openShow,
                                    onCloseShow = podcastViewModel::closeShow,
                                    onSearchQueryChanged = podcastViewModel::onSearchQueryChanged,
                                    onExecuteSearch = podcastViewModel::executeSearch,
                                    onSubscribeAndOpen = podcastViewModel::subscribeAndOpen,
                                    onEpisodePlay = { ep ->
                                        ensureNotificationPermissionForBackgroundAudio()
                                        podcastViewModel.playEpisode(ep)
                                    },
                                    onEpisodeDownloadToggle = podcastViewModel::toggleDownload,
                                    onOpenAddFeedDialog = { podcastViewModel.setAddRssDialogVisible(true) },
                                    onDismissAddFeedDialog = { podcastViewModel.setAddRssDialogVisible(false) },
                                    onSubmitCustomFeed = podcastViewModel::addCustomFeed
                                )

                                MasarTab.RADIO -> RadioScreen(
                                    uiState = radioState,
                                    audioState = audioState,
                                    fmState = fmState,
                                    onModeChanged = radioViewModel::setMode,
                                    onCountrySelected = radioViewModel::selectCountry,
                                    onStationClicked = { st ->
                                        ensureNotificationPermissionForBackgroundAudio()
                                        radioViewModel.playStation(st)
                                    },
                                    onTogglePlayPause = container.audioController::togglePlayPause,
                                    onNext = { radioViewModel.playNextStation(audioState.itemId) },
                                    onPrev = { radioViewModel.playPreviousStation(audioState.itemId) },
                                    onRetryAudio = container.audioController::retryCurrent,
                                    onRetryList = radioViewModel::retry,
                                    onFmTune = radioViewModel.fmController::tuneTo,
                                    onFmStep = radioViewModel.fmController::step,
                                    onFmSeek = { fwd -> radioViewModel.fmController.seek(radioState.fmPresets, fwd) },
                                    onFmPresetClick = { preset ->
                                        ensureNotificationPermissionForBackgroundAudio()
                                        radioViewModel.tunePreset(preset)
                                    },
                                    onLaunchVendorFm = { radioViewModel.fmController.launchVendorFmApp() }
                                )

                                MasarTab.SETTINGS -> {
                                    LaunchedEffect(Unit) { settingsViewModel.refreshStorageStats() }
                                    SettingsScreen(
                                        settings = settings,
                                        storageStats = storageStats,
                                        updateStatus = updateStatus,
                                        onVideoQualityChanged = settingsViewModel::setVideoQuality,
                                        onFontScaleChanged = settingsViewModel::setFontScale,
                                        onThemeModeChanged = settingsViewModel::setThemeMode,
                                        onAutoPlayChanged = settingsViewModel::setAutoPlay,
                                        onClearCache = settingsViewModel::clearCache,
                                        onBufferProfileChanged = settingsViewModel::setBufferProfile,
                                        onKeepScreenOnChanged = settingsViewModel::setKeepScreenOn,
                                        onDefaultCountryChanged = { code ->
                                            settingsViewModel.setDefaultCountry(code)
                                            val c = SupportedCountries.fromCode(code)
                                            tvViewModel.selectCountry(c)
                                            radioViewModel.selectCountry(c)
                                            podcastViewModel.selectCountry(c)
                                        },
                                        onCheckUpdates = settingsViewModel::checkForUpdates
                                    )
                                }
                            }
                        }

                        // Docked mini audio player above bottom bar
                        MiniAudioPlayerBar(
                            state = audioState,
                            onTogglePlayPause = container.audioController::togglePlayPause,
                            onClose = container.audioController::stop,
                            onOpenFull = { showFullAudioSheet = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        )
                    }

                    MasarBottomBar(
                        currentTab = currentTab,
                        onTabSelected = { tab -> currentTab = tab }
                    )
                }
            }

            // Exclusive full-screen Live TV Player (prevents SurfaceView/overlay bleed)
            val session = activeTvSession
            if (session != null) {
                LiveTvPlayerScreen(
                    initialChannel = session.first,
                    playlist = session.second,
                    okHttpClient = container.streamOkHttpClient,
                    videoQuality = settings.videoQuality,
                    bufferProfile = settings.bufferProfile,
                    keepScreenOn = settings.keepScreenOn,
                    onChannelChanged = tvViewModel::markChannelPlayed,
                    onBack = { activeTvSession = null }
                )
            }

            // Expandable full audio player sheet for Podcasts & Radio
            if (showFullAudioSheet && audioState.hasActiveItem) {
                FullAudioPlayerSheet(
                    state = audioState,
                    onDismiss = { showFullAudioSheet = false },
                    onTogglePlayPause = container.audioController::togglePlayPause,
                    onSeekTo = container.audioController::seekTo,
                    onSkipBy = container.audioController::skipBy,
                    onSpeedChanged = container.audioController::setPlaybackSpeed
                )
            }

            // Sleek animated Splash Screen fading out over Home
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SplashScreen()
            }
        }
    }
}
