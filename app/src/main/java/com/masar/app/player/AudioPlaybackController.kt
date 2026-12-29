package com.masar.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.RadioStation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class AudioSourceType {
    NONE,
    RADIO,
    PODCAST
}

data class AudioPlaybackState(
    val sourceType: AudioSourceType = AudioSourceType.NONE,
    val itemId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val countryCode: String = "sa",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isLive: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val errorArabic: String? = null
) {
    val hasActiveItem: Boolean get() = sourceType != AudioSourceType.NONE && title.isNotBlank()
}

class AudioPlaybackController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var watchdogJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                watchdogJob?.cancel()
                _state.update { it.copy(errorArabic = null, isBuffering = false) }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update { it.copy(isBuffering = true) }
                }
                Player.STATE_READY -> {
                    watchdogJob?.cancel()
                    val dur = (controller?.duration ?: 0L).coerceAtLeast(0L)
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            errorArabic = null,
                            durationMs = if (it.isLive) 0L else dur
                        )
                    }
                }
                Player.STATE_ENDED -> {
                    watchdogJob?.cancel()
                    _state.update { it.copy(isPlaying = false, isBuffering = false) }
                }
                Player.STATE_IDLE -> {
                    _state.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            watchdogJob?.cancel()
            val message = if (_state.value.sourceType == AudioSourceType.RADIO) {
                "تعذر الاتصال بهذه الإذاعة حالياً، جرّب إعادة المحاولة أو إذاعة أخرى"
            } else {
                "تعذر تشغيل هذه الحلقة حالياً، تأكد من الاتصال بالإنترنت"
            }
            _state.update { it.copy(isPlaying = false, isBuffering = false, errorArabic = message) }
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val current = controller
        if (current != null) {
            action(current)
            return
        }
        if (controllerFuture == null) {
            val token = SessionToken(context, ComponentName(context, MasarMediaPlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching {
                        val mc = future.get()
                        mc.addListener(playerListener)
                        controller = mc
                        startProgressLoop()
                        action(mc)
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
        } else {
            controllerFuture?.addListener(
                {
                    controller?.let(action)
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    fun playRadioStation(station: RadioStation) {
        _state.value = AudioPlaybackState(
            sourceType = AudioSourceType.RADIO,
            itemId = station.uuid,
            title = station.nameArabic,
            subtitle = station.tagsArabic.ifBlank { "بث إذاعي مباشر" },
            artworkUrl = station.logoUrl,
            streamUrl = station.streamUrl,
            countryCode = station.countryCode,
            isPlaying = false,
            isBuffering = true,
            isLive = true,
            playbackSpeed = 1.0f,
            errorArabic = null
        )

        withController { mc ->
            val metadata = MediaMetadata.Builder()
                .setTitle(station.nameArabic)
                .setArtist(station.tagsArabic.ifBlank { "راديو مسار مباشر" })
                .apply {
                    if (station.logoUrl.startsWith("http")) {
                        setArtworkUri(Uri.parse(station.logoUrl))
                    }
                }
                .build()
            val item = MediaItem.Builder()
                .setMediaId(station.uuid)
                .setUri(station.streamUrl)
                .setMediaMetadata(metadata)
                .build()
            mc.setPlaybackSpeed(1.0f)
            mc.setMediaItem(item)
            mc.prepare()
            mc.play()
            startRadioWatchdog()
        }
    }

    fun playPodcastEpisode(episode: PodcastEpisode) {
        val localFile = episode.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val playableUri = if (localFile != null) Uri.fromFile(localFile) else Uri.parse(episode.audioUrl)

        _state.value = AudioPlaybackState(
            sourceType = AudioSourceType.PODCAST,
            itemId = episode.id,
            title = episode.title,
            subtitle = if (localFile != null) "${episode.showTitle} • محفوظ بدون إنترنت" else episode.showTitle,
            artworkUrl = episode.artworkUrl,
            streamUrl = playableUri.toString(),
            isPlaying = false,
            isBuffering = localFile == null,
            isLive = false,
            durationMs = episode.durationSeconds * 1000L,
            playbackSpeed = _state.value.playbackSpeed,
            errorArabic = null
        )

        withController { mc ->
            val metadata = MediaMetadata.Builder()
                .setTitle(episode.title)
                .setArtist(episode.showTitle)
                .apply {
                    if (episode.artworkUrl.startsWith("http")) {
                        setArtworkUri(Uri.parse(episode.artworkUrl))
                    }
                }
                .build()
            val item = MediaItem.Builder()
                .setMediaId(episode.id)
                .setUri(playableUri)
                .setMediaMetadata(metadata)
                .build()
            mc.setMediaItem(item)
            mc.setPlaybackSpeed(_state.value.playbackSpeed)
            mc.prepare()
            mc.play()
            watchdogJob?.cancel()
        }
    }

    fun togglePlayPause() {
        withController { mc ->
            if (mc.isPlaying) {
                mc.pause()
            } else {
                if (mc.playbackState == Player.STATE_IDLE && _state.value.streamUrl.isNotBlank()) {
                    mc.prepare()
                }
                mc.play()
                if (_state.value.isLive) startRadioWatchdog()
            }
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun stop() {
        watchdogJob?.cancel()
        controller?.stop()
        controller?.clearMediaItems()
        _state.value = AudioPlaybackState()
    }

    fun seekTo(positionMs: Long) {
        if (_state.value.isLive) return
        withController { mc ->
            val target = positionMs.coerceAtLeast(0L)
            mc.seekTo(target)
            _state.update { it.copy(positionMs = target) }
        }
    }

    fun skipBy(deltaMs: Long) {
        if (_state.value.isLive) return
        val current = controller?.currentPosition ?: _state.value.positionMs
        val max = (controller?.duration ?: _state.value.durationMs).coerceAtLeast(0L)
        val next = (current + deltaMs).coerceIn(0L, if (max > 0L) max else Long.MAX_VALUE)
        seekTo(next)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        controller?.setPlaybackSpeed(clamped)
    }

    fun retryCurrent() {
        val current = _state.value
        if (current.streamUrl.isBlank()) return
        _state.update { it.copy(errorArabic = null, isBuffering = true) }
        withController { mc ->
            mc.prepare()
            mc.play()
            if (current.isLive) startRadioWatchdog()
        }
    }

    private fun startRadioWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = scope.launch {
            delay(12_000L)
            val s = _state.value
            if (s.sourceType == AudioSourceType.RADIO && s.isBuffering && !s.isPlaying) {
                controller?.pause()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        errorArabic = "استغرق الاتصال بالإذاعة وقتاً طويلاً، جرّب إذاعة أخرى"
                    )
                }
            }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && _state.value.hasActiveItem && !_state.value.isLive) {
                    val dur = mc.duration.coerceAtLeast(0L)
                    _state.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = if (dur > 0L) dur else it.durationMs
                        )
                    }
                }
                delay(500L)
            }
        }
    }
}
