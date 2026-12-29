package com.masar.app.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.StreamSource
import com.masar.app.domain.model.VideoQuality
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
object PlayerConfigFactory {

    const val DEFAULT_BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    fun buildRenderersFactory(context: Context): DefaultRenderersFactory {
        return DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
    }

    /**
     * High initial bitrate estimate forces adaptive HLS streams to start on crisp
     * 1080p HD or 720p immediately instead of blurry 240p/360p!
     */
    fun buildBandwidthMeter(
        context: Context,
        videoQuality: VideoQuality = VideoQuality.HD_1080P
    ): DefaultBandwidthMeter {
        val initialBps = when (videoQuality) {
            VideoQuality.HD_1080P -> 8_000_000L
            VideoQuality.HD_720P -> 4_000_000L
        }
        return DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(initialBps)
            .build()
    }

    fun buildLoadControl(profile: BufferProfile): LoadControl {
        return when (profile) {
            BufferProfile.FAST_START -> DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 3_000,
                    /* maxBufferMs = */ 18_000,
                    /* bufferForPlaybackMs = */ 500,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_200
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            BufferProfile.HIGH_STABILITY -> DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 12_000,
                    /* maxBufferMs = */ 40_000,
                    /* bufferForPlaybackMs = */ 2_000,
                    /* bufferForPlaybackAfterRebufferMs = */ 4_500
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        }
    }

    fun buildMediaSourceFactory(context: Context, okHttpClient: OkHttpClient): DefaultMediaSourceFactory {
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(DEFAULT_BROWSER_UA)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        return DefaultMediaSourceFactory(dataSourceFactory)
    }

    fun buildChannelMediaSource(
        context: Context,
        okHttpClient: OkHttpClient,
        source: StreamSource
    ): MediaSource {
        val ua = source.userAgent.ifBlank { DEFAULT_BROWSER_UA }
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(ua)
        if (source.referrer.isNotBlank()) {
            httpFactory.setDefaultRequestProperties(mapOf("Referer" to source.referrer))
        }
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaItem = MediaItem.fromUri(source.url)
        val lower = source.url.lowercase()

        return if (lower.contains(".m3u8") || lower.contains("/hls")) {
            HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(false)
                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(4))
                .createMediaSource(mediaItem)
        } else {
            DefaultMediaSourceFactory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(4))
                .createMediaSource(mediaItem)
        }
    }

    fun buildTrackSelector(context: Context, videoQuality: VideoQuality): DefaultTrackSelector {
        return DefaultTrackSelector(context).apply {
            applyVideoQuality(this, videoQuality)
        }
    }

    fun applyVideoQuality(selector: DefaultTrackSelector, videoQuality: VideoQuality) {
        val (minW, minH) = when (videoQuality) {
            VideoQuality.HD_1080P -> 1280 to 720
            VideoQuality.HD_720P -> 960 to 540
        }
        selector.setParameters(
            selector.buildUponParameters()
                .setMinVideoSize(minW, minH)
                .setMaxVideoSize(videoQuality.maxWidth, videoQuality.maxHeight)
                .setForceHighestSupportedBitrate(true)
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
        )
    }
}
