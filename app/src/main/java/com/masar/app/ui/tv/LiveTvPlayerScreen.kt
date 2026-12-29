package com.masar.app.ui.tv

import android.app.Activity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.masar.app.R
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.StreamSource
import com.masar.app.domain.model.TvChannel
import com.masar.app.domain.model.VideoQuality
import com.masar.app.player.PlayerConfigFactory
import com.masar.app.ui.components.LiveBadge
import com.masar.app.ui.components.MediaLogoImage
import com.masar.app.ui.components.pressScaleClickable
import com.masar.app.ui.theme.MasarColors
import com.masar.app.util.NetworkMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
@Composable
fun LiveTvPlayerScreen(
    initialChannel: TvChannel,
    playlist: List<TvChannel>,
    okHttpClient: OkHttpClient,
    videoQuality: VideoQuality,
    bufferProfile: BufferProfile,
    keepScreenOn: Boolean,
    onChannelChanged: (TvChannel) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var currentChannel by remember { mutableStateOf(initialChannel) }
    var showControls by remember { mutableStateOf(true) }
    var showDrawer by remember { mutableStateOf(false) }

    val candidateSources = remember(currentChannel.id) {
        (listOf(StreamSource(currentChannel.streamUrl, currentChannel.userAgent, currentChannel.referrer)) +
            currentChannel.alternateSources).distinctBy { it.url }
    }
    var candidateIndex by remember(currentChannel.id) { mutableIntStateOf(0) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val visitedIds = remember { mutableStateListOf<String>() }

    var hasRenderedFirstFrame by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(!NetworkMonitor.isOnline(context)) }
    var switchNoticeArabic by remember { mutableStateOf<String?>(null) }

    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(1f) }
    var isSeekable by remember { mutableStateOf(false) }

    val trackSelector = remember { PlayerConfigFactory.buildTrackSelector(context, videoQuality) }
    val bandwidthMeter = remember { PlayerConfigFactory.buildBandwidthMeter(context) }

    val exoPlayer = remember(bufferProfile) {
        ExoPlayer.Builder(context, PlayerConfigFactory.buildRenderersFactory(context))
            .setTrackSelector(trackSelector)
            .setBandwidthMeter(bandwidthMeter)
            .setLoadControl(PlayerConfigFactory.buildLoadControl(bufferProfile))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    // Observe real-time connectivity so offline state is strictly accurate
    LaunchedEffect(Unit) {
        NetworkMonitor.observeOnline(context).collect { online ->
            val wasOffline = isOffline
            isOffline = !online
            if (online && wasOffline) {
                candidateIndex = 0
                retryNonce += 1
            } else if (!online) {
                exoPlayer.pause()
            }
        }
    }

    LaunchedEffect(videoQuality) {
        PlayerConfigFactory.applyVideoQuality(trackSelector, videoQuality)
    }

    // Keep screen on during Live TV if enabled
    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Auto-clear subtle switch notice pill
    LaunchedEffect(switchNoticeArabic) {
        if (switchNoticeArabic != null) {
            delay(2_600L)
            switchNoticeArabic = null
        }
    }

    fun advanceSilently() {
        if (!NetworkMonitor.isOnline(context)) {
            isOffline = true
            isBuffering = false
            exoPlayer.pause()
            return
        }

        // First try next mirror of the exact same channel with its own headers
        if (candidateIndex + 1 < candidateSources.size) {
            hasRenderedFirstFrame = false
            isBuffering = true
            candidateIndex += 1
            return
        }

        // All mirrors failed while ONLINE -> silently jump to next unvisited channel (zero error popups!)
        if (!visitedIds.contains(currentChannel.id)) visitedIds.add(currentChannel.id)
        val nextChannel = playlist.firstOrNull { !visitedIds.contains(it.id) }
            ?: run {
                visitedIds.clear()
                playlist.firstOrNull { it.id != currentChannel.id }
            }

        if (nextChannel != null) {
            switchNoticeArabic = "تم الانتقال تلقائياً إلى: ${nextChannel.nameArabic}"
            currentChannel = nextChannel
        } else {
            // Only one channel in playlist: quietly retry
            candidateIndex = 0
            retryNonce += 1
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                isBuffering = false
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        if (!isPausedByUser && !isOffline) isBuffering = true
                    }
                    Player.STATE_READY -> {
                        isSeekable = exoPlayer.isCurrentMediaItemSeekable
                        if (hasRenderedFirstFrame) {
                            isBuffering = false
                        }
                    }
                    Player.STATE_ENDED -> {
                        isPlaying = false
                        isBuffering = false
                        if (!isPausedByUser && !isOffline) advanceSilently()
                    }
                    Player.STATE_IDLE -> {
                        isBuffering = false
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing && hasRenderedFirstFrame) {
                    isBuffering = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                advanceSilently()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load active candidate source with explicit HlsMediaSource & 12s first-frame watchdog
    LaunchedEffect(currentChannel.id, candidateIndex, retryNonce, isOffline) {
        if (isOffline) {
            isBuffering = false
            return@LaunchedEffect
        }
        val source = candidateSources.getOrNull(candidateIndex) ?: return@LaunchedEffect
        hasRenderedFirstFrame = false
        isBuffering = true
        isPausedByUser = false
        onChannelChanged(currentChannel)

        val mediaSource = PlayerConfigFactory.buildChannelMediaSource(
            context = context,
            okHttpClient = okHttpClient,
            source = source
        )
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        delay(12_000L)
        if (!hasRenderedFirstFrame && !isPausedByUser && !isOffline) {
            advanceSilently()
        }
    }

    // Clean live timeline update loop
    LaunchedEffect(exoPlayer) {
        while (isActive) {
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                isSeekable = exoPlayer.isCurrentMediaItemSeekable
                val behindMs = (durationMs - positionMs).coerceAtLeast(0L)
                val nearLiveEdge = !isPausedByUser && (!isSeekable || durationMs <= 0L || behindMs < 35_000L)
                scrubFraction = if (nearLiveEdge) {
                    1f
                } else {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                }
            }
            delay(400L)
        }
    }

    // Auto-hide controls after 4.5s while playing live
    LaunchedEffect(showControls, isPlaying, isPausedByUser, hasRenderedFirstFrame, showDrawer, isScrubbing) {
        if (showControls && isPlaying && hasRenderedFirstFrame && !isPausedByUser && !showDrawer && !isScrubbing) {
            delay(4_500L)
            showControls = false
        }
    }

    BackHandler {
        if (showDrawer) showDrawer = false else onBack()
    }

    fun togglePause() {
        if (isPausedByUser || !exoPlayer.isPlaying) {
            isPausedByUser = false
            exoPlayer.play()
        } else {
            isPausedByUser = true
            exoPlayer.pause()
            showControls = true
        }
    }

    fun jumpToLive() {
        isPausedByUser = false
        scrubFraction = 1f
        exoPlayer.seekToDefaultPosition()
        exoPlayer.play()
    }

    val behindLiveMs = if (durationMs > 0L) {
        (durationMs - (scrubFraction * durationMs).toLong()).coerceAtLeast(0L)
    } else 0L
    val isLiveNow = !isPausedByUser && !isScrubbing && (!isSeekable || durationMs <= 0L || behindLiveMs < 35_000L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showDrawer) showDrawer = false else showControls = !showControls
            }
    ) {
        // TextureView-backed PlayerView with explicit MATCH_PARENT params
        AndroidView(
            factory = { ctx ->
                val view = LayoutInflater.from(ctx).inflate(R.layout.view_masar_player, null, false) as PlayerView
                view.layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                view.player = exoPlayer
                view
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Loading spinner until the FIRST actual video frame renders (never shows error popup online!)
        if (!isOffline && (isBuffering || !hasRenderedFirstFrame) && !isPausedByUser) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (hasRenderedFirstFrame) 0.25f else 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = MasarColors.BeigeWarm,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "جاري تشغيل البث المباشر...",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Centered Pause / Resume indicator
        if (!isOffline && isPausedByUser) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.38f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.pressScaleClickable { togglePause() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(MasarColors.EmeraldPrimary.copy(alpha = 0.94f))
                            .border(2.dp, MasarColors.BeigeWarm, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "متابعة البث",
                            tint = Color.White,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "متوقف مؤقتاً — اضغط للمتابعة",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // STRICTLY ONLY error state shown in Masar: No Internet Connection
        if (isOffline) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MasarColors.BeigeWarm,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "لا يوجد اتصال بالإنترنت",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "يرجى التحقق من الشبكة ثم المحاولة مرة أخرى",
                        color = MasarColors.DarkTextSecondary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = {
                            val online = NetworkMonitor.isOnline(context)
                            isOffline = !online
                            if (online) {
                                candidateIndex = 0
                                retryNonce += 1
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MasarColors.EmeraldPrimary),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("إعادة المحاولة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Subtle auto-switch toast pill
        AnimatedVisibility(
            visible = switchNoticeArabic != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 74.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MasarColors.EmeraldDeep.copy(alpha = 0.94f))
                    .border(1.dp, MasarColors.BeigeWarm.copy(0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = switchNoticeArabic.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Top & bottom interactive controls overlay
        AnimatedVisibility(
            visible = showControls || isPausedByUser || isOffline,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(0.84f), Color.Transparent))
                        )
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .pressScaleClickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MediaLogoImage(
                        url = currentChannel.logoUrl,
                        contentDescription = currentChannel.nameArabic,
                        modifier = Modifier.size(44.dp),
                        cornerRadius = 10.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentChannel.nameArabic,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiveBadge(compact = true)
                            Text(
                                text = currentChannel.categoryArabic,
                                color = MasarColors.BeigeLight,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (!isOffline) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.92f)))
                            )
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    isLiveNow -> "مباشر الآن"
                                    isPausedByUser -> "متوقف مؤقتاً"
                                    else -> "تأخير ${formatClock(behindLiveMs)}"
                                },
                                color = if (isLiveNow) MasarColors.BeigeLight else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(10.dp))
                            Slider(
                                value = scrubFraction,
                                onValueChange = { value ->
                                    if (isSeekable && durationMs > 0L) {
                                        isScrubbing = true
                                        scrubFraction = value
                                    }
                                },
                                onValueChangeFinished = {
                                    if (isSeekable && durationMs > 0L) {
                                        val target = (scrubFraction * durationMs).toLong()
                                        exoPlayer.seekTo(target)
                                        positionMs = target
                                    }
                                    isScrubbing = false
                                },
                                enabled = isSeekable && durationMs > 0L,
                                colors = SliderDefaults.colors(
                                    thumbColor = MasarColors.BeigeWarm,
                                    activeTrackColor = MasarColors.EmeraldBright,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MasarColors.EmeraldPrimary)
                                        .pressScaleClickable { togglePause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPausedByUser || !isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = if (isPausedByUser || !isPlaying) "تشغيل" else "إيقاف مؤقت",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (isSeekable) {
                                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay10,
                                        contentDescription = "العودة ١٠ ثوانٍ",
                                        tint = if (isSeekable) Color.White else Color.White.copy(0.4f),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .pressScaleClickable { jumpToLive() }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "العودة للبث المباشر",
                                        color = MasarColors.BeigeLight,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MasarColors.EmeraldDeep)
                                    .border(1.dp, MasarColors.BeigeWarm.copy(0.45f), RoundedCornerShape(50))
                                    .pressScaleClickable { showDrawer = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "القنوات", tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "القنوات",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smooth floating bottom channel-switcher drawer
        AnimatedVisibility(
            visible = showDrawer && !isOffline,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xF2121614), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .border(
                        1.dp,
                        MasarColors.BeigeWarm.copy(0.28f),
                        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "تبديل القناة بسرعة",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showDrawer = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlist, key = { it.id }) { ch ->
                        val active = ch.id == currentChannel.id
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) MasarColors.EmeraldDeep else Color(0xFF1D2220)
                                )
                                .border(
                                    if (active) 1.5.dp else 1.dp,
                                    if (active) MasarColors.BeigeWarm else Color.White.copy(0.12f),
                                    RoundedCornerShape(16.dp)
                                )
                                .pressScaleClickable {
                                    visitedIds.clear()
                                    currentChannel = ch
                                    showDrawer = false
                                }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MediaLogoImage(
                                url = ch.logoUrl,
                                contentDescription = ch.nameArabic,
                                modifier = Modifier.size(62.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = ch.nameArabic,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
