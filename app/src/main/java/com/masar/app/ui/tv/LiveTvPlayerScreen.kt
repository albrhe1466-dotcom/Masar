package com.masar.app.ui.tv

import android.app.Activity
import android.view.WindowManager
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.TvChannel
import com.masar.app.domain.model.VideoQuality
import com.masar.app.player.PlayerConfigFactory
import com.masar.app.ui.components.LiveBadge
import com.masar.app.ui.components.MediaLogoImage
import com.masar.app.ui.components.pressScaleClickable
import com.masar.app.ui.theme.MasarColors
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
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var errorArabic by remember { mutableStateOf<String?>(null) }

    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(1f) }
    var isSeekable by remember { mutableStateOf(false) }

    val trackSelector = remember { PlayerConfigFactory.buildTrackSelector(context, videoQuality) }

    val exoPlayer = remember(bufferProfile) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(PlayerConfigFactory.buildMediaSourceFactory(context, okHttpClient))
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

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorArabic = null
                    isSeekable = exoPlayer.isCurrentMediaItemSeekable
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    isBuffering = false
                    errorArabic = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                errorArabic = "تعذر تشغيل البث المباشر لهذه القناة حالياً"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load channel stream + 10s fast timeout watchdog
    LaunchedEffect(currentChannel.id, currentChannel.streamUrl) {
        errorArabic = null
        isBuffering = true
        onChannelChanged(currentChannel)
        val item = MediaItem.fromUri(currentChannel.streamUrl)
        exoPlayer.setMediaItem(item)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        delay(10_000L)
        if (isBuffering && !isPlaying && errorArabic == null) {
            isBuffering = false
            exoPlayer.pause()
            errorArabic = "البث بطيء أو غير متاح حالياً، يمكنك إعادة المحاولة أو الانتقال للقناة التالية"
        }
    }

    // Timeline update loop
    LaunchedEffect(exoPlayer) {
        while (isActive) {
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                isSeekable = exoPlayer.isCurrentMediaItemSeekable
                scrubFraction = if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else 1f
            }
            delay(400L)
        }
    }

    // Auto-hide controls after 4.5s while playing
    LaunchedEffect(showControls, isPlaying, showDrawer, isScrubbing) {
        if (showControls && isPlaying && !showDrawer && !isScrubbing) {
            delay(4_500L)
            showControls = false
        }
    }

    BackHandler {
        if (showDrawer) showDrawer = false else onBack()
    }

    fun playNextChannel() {
        val idx = playlist.indexOfFirst { it.id == currentChannel.id }
        val next = if (idx >= 0 && playlist.size > 1) {
            playlist[(idx + 1) % playlist.size]
        } else currentChannel
        currentChannel = next
        errorArabic = null
    }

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
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                }
            },
            update = { view -> view.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering indicator
        if (isBuffering && errorArabic == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = MasarColors.BeigeWarm,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "جاري الاتصال بالبث المباشر...",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        // Error overlay with Arabic retry & next channel
        if (errorArabic != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = errorArabic.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                errorArabic = null
                                isBuffering = true
                                exoPlayer.prepare()
                                exoPlayer.play()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MasarColors.EmeraldPrimary),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("إعادة المحاولة")
                        }
                        if (playlist.size > 1) {
                            OutlinedButton(
                                onClick = { playNextChannel() },
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text("القناة التالية", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Top & bottom interactive controls overlay
        AnimatedVisibility(
            visible = showControls || errorArabic != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(0.82f), Color.Transparent))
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

                // Bottom interactive timeline ("timeline stick") + buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.90f)))
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    // Timeline seek bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val behindLiveMs = if (durationMs > 0L) {
                            (durationMs - (scrubFraction * durationMs).toLong()).coerceAtLeast(0L)
                        } else 0L
                        Text(
                            text = if (!isSeekable || behindLiveMs < 4_000L) "مباشر الآن"
                            else "-${formatClock(behindLiveMs)}",
                            color = if (behindLiveMs < 4_000L) MasarColors.BeigeLight else Color.White,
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
                            // Play / Pause
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MasarColors.EmeraldPrimary)
                                    .pressScaleClickable {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            // Rewind 10s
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

                            // Jump back to Live edge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .pressScaleClickable {
                                        exoPlayer.seekToDefaultPosition()
                                        exoPlayer.play()
                                    }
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

                        // Channel switcher drawer button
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

        // Smooth floating bottom channel-switcher drawer
        AnimatedVisibility(
            visible = showDrawer,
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
