package com.masar.app.data.repository

import android.content.Context
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.masar.app.data.local.MasarDao
import com.masar.app.domain.model.PodcastEpisode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class PodcastDownloader(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val dao: MasarDao
) {
    private val podcastsDir: File = File(context.filesDir, "podcasts").apply { mkdirs() }

    private val _progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _progress.asStateFlow()

    suspend fun downloadEpisode(episode: PodcastEpisode): Result<File> = withContext(Dispatchers.IO) {
        val safeName = episode.id.replace(Regex("[^a-zA-Z0-9_-]"), "")
        val ext = if (episode.audioUrl.lowercase().contains(".m4a")) "m4a" else "mp3"
        val destFile = File(podcastsDir, "$safeName.$ext")
        val tempFile = File(podcastsDir, "$safeName.$ext.part")

        _progress.update { it + (episode.id to 0.01f) }
        try {
            val request = Request.Builder()
                .url(episode.audioUrl)
                .header("User-Agent", "Masar/1.0.1 Android")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("فشل التنزيل (${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("ملف الصوت فارغ")
                val total = body.contentLength()
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                var lastReport = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 120L) {
                                lastReport = now
                                val fraction = if (total > 0L) {
                                    (downloaded.toFloat() / total.toFloat()).coerceIn(0.01f, 0.99f)
                                } else {
                                    0.5f
                                }
                                _progress.update { it + (episode.id to fraction) }
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            tempFile.renameTo(destFile)
            dao.updateEpisodeDownloadState(episode.id, true, destFile.absolutePath)
            _progress.update { it - episode.id }
            Result.success(destFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            _progress.update { it - episode.id }
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            _progress.update { it - episode.id }
            Result.failure(e)
        }
    }

    suspend fun deleteDownload(episode: PodcastEpisode) = withContext(Dispatchers.IO) {
        episode.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.updateEpisodeDownloadState(episode.id, false, null)
    }

    suspend fun getDownloadedSizeBytes(): Long = withContext(Dispatchers.IO) {
        directorySize(podcastsDir)
    }

    suspend fun getTemporaryCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        directorySize(context.cacheDir)
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun clearTemporaryCache() = withContext(Dispatchers.IO) {
        runCatching {
            val loader = Coil.imageLoader(context)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
        runCatching { dao.clearAllTvChannels() }
        runCatching { dao.clearAllRadioStations() }
        runCatching {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.name != "podcasts") {
                    file.deleteRecursively()
                }
            }
        }
    }

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) total += file.length()
        }
        return total
    }
}
