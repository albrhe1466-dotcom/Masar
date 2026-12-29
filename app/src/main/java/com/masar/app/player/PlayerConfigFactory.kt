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
     * Conservative 700 kbps initial estimate forces adaptive HLS streams to grab a fast
     * 360p/540p first segment in under 1 second, then ramp up smoothly to 720p / 1080p HD.
     */
    fun buildBandwidthMeter(context: Context): DefaultBandwidthMeter {
        return DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(700_000L)
            .build()
    }

    fun buildLoadControl(profile: BufferProfile): LoadControl {
        return when (profile) {
            BufferProfile.FAST_START -> DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 2_500,
                    /* maxBufferMs = */ 15_000,
                    /* bufferForPlaybackMs = */ 450,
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
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(videoQuality.maxWidth, videoQuality.maxHeight)
                    .setExceedVideoConstraintsIfNecessary(true)
                    .setExceedRendererCapabilitiesIfNecessary(true)
                    .setForceHighestSupportedBitrate(false)
            )
        }
    }

    fun applyVideoQuality(selector: DefaultTrackSelector, videoQuality: VideoQuality) {
        selector.setParameters(
            selector.buildUponParameters()
                .setMaxVideoSize(videoQuality.maxWidth, videoQuality.maxHeight)
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
        )
    }
}
