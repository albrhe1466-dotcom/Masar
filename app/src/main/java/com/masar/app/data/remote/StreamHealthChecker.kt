package com.masar.app.data.remote

import com.masar.app.domain.model.StreamSource
import com.masar.app.domain.model.TvChannel
import com.masar.app.player.PlayerConfigFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

class StreamHealthChecker(baseClient: OkHttpClient) {

    private val probeClient: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(3500, TimeUnit.MILLISECONDS)
        .readTimeout(3500, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(false)
        .build()

    private val semaphore = Semaphore(10)

    suspend fun filterVerifiedChannels(channels: List<TvChannel>): List<TvChannel> = coroutineScope {
        channels.map { ch ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    verifyChannel(ch)
                }
            }
        }.awaitAll().filterNotNull()
    }

    private suspend fun verifyChannel(channel: TvChannel): TvChannel? = withContext(Dispatchers.IO) {
        val allSources = buildList {
            add(StreamSource(channel.streamUrl, channel.userAgent, channel.referrer))
            addAll(channel.alternateSources)
        }.distinctBy { it.url }

        val working = ArrayList<StreamSource>()
        for (source in allSources) {
            if (isStreamPlayable(source)) {
                working.add(source)
                // Stop early once we have 2 verified mirrors for speed
                if (working.size >= 2) break
            }
        }
        if (working.isEmpty()) return@withContext null

        val primary = working.first()
        channel.copy(
            streamUrl = primary.url,
            userAgent = primary.userAgent,
            referrer = primary.referrer,
            alternateSources = working.drop(1)
        )
    }

    private fun isStreamPlayable(source: StreamSource): Boolean {
        return runCatching {
            val masterResult = fetchText(source.url, source) ?: return false
            val (masterFinalUrl, masterBody) = masterResult
            if (!masterBody.contains("#EXTM3U", ignoreCase = true)) return false

            var mediaUrl = masterFinalUrl
            var mediaBody = masterBody

            if (masterBody.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
                // Reject audio-only HLS manifests masquerading as TV channels
                val hasVideoCodec = masterBody.contains("RESOLUTION=", ignoreCase = true) ||
                    masterBody.contains("avc1", ignoreCase = true) ||
                    masterBody.contains("hev1", ignoreCase = true) ||
                    masterBody.contains("hvc1", ignoreCase = true)
                if (!hasVideoCodec && masterBody.contains("mp4a", ignoreCase = true)) {
                    return false
                }

                val variantLine = masterBody.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                    ?: return false

                mediaUrl = resolveUri(masterFinalUrl, variantLine)
                val variantResult = fetchText(mediaUrl, source) ?: return false
                mediaUrl = variantResult.first
                mediaBody = variantResult.second
                if (!mediaBody.contains("#EXTM3U", ignoreCase = true)) return false
            }

            val segLine = mediaBody.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return false

            val segUrl = resolveUri(mediaUrl, segLine)
            probeSegmentBytes(segUrl, source)
        }.getOrDefault(false)
    }

    private fun fetchText(url: String, source: StreamSource): Pair<String, String>? {
        val req = buildRequest(url, source)
        probeClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            return resp.request.url.toString() to body
        }
    }

    private fun probeSegmentBytes(url: String, source: StreamSource): Boolean {
        val req = buildRequest(url, source)
        probeClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 206) return false
            val stream = resp.body?.byteStream() ?: return false
            val buf = ByteArray(512)
            val read = stream.read(buf)
            return read > 0
        }
    }

    private fun buildRequest(url: String, source: StreamSource): Request {
        val ua = source.userAgent.ifBlank { PlayerConfigFactory.DEFAULT_BROWSER_UA }
        return Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .apply {
                if (source.referrer.isNotBlank()) header("Referer", source.referrer)
            }
            .build()
    }

    private fun resolveUri(baseUrl: String, relative: String): String {
        if (relative.startsWith("http://", ignoreCase = true) ||
            relative.startsWith("https://", ignoreCase = true)
        ) {
            return relative
        }
        return URI(baseUrl).resolve(relative).toString()
    }
}
