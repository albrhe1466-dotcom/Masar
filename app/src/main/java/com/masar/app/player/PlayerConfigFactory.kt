package com.masar.app.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.VideoQuality
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
object PlayerConfigFactory {

    fun buildLoadControl(profile: BufferProfile): LoadControl {
        return when (profile) {
            BufferProfile.FAST_START -> DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 4_000,
                    /* maxBufferMs = */ 20_000,
                    /* bufferForPlaybackMs = */ 800,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_800
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            BufferProfile.HIGH_STABILITY -> DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 15_000,
                    /* maxBufferMs = */ 45_000,
                    /* bufferForPlaybackMs = */ 2_500,
                    /* bufferForPlaybackAfterRebufferMs = */ 5_000
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        }
    }

    fun buildMediaSourceFactory(context: Context, okHttpClient: OkHttpClient): DefaultMediaSourceFactory {
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("Masar/1.0.1 (Linux; Android)")
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        return DefaultMediaSourceFactory(dataSourceFactory)
    }

    fun buildTrackSelector(context: Context, videoQuality: VideoQuality): DefaultTrackSelector {
        return DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(videoQuality.maxWidth, videoQuality.maxHeight)
                    .setForceHighestSupportedBitrate(false)
            )
        }
    }

    fun applyVideoQuality(selector: DefaultTrackSelector, videoQuality: VideoQuality) {
        selector.setParameters(
            selector.buildUponParameters()
                .setMaxVideoSize(videoQuality.maxWidth, videoQuality.maxHeight)
        )
    }
}
