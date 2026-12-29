package com.masar.app.data.repository

import android.content.Context
import com.masar.app.data.local.MasarDao
import com.masar.app.data.local.TvChannelEntity
import com.masar.app.data.remote.IptvService
import com.masar.app.data.remote.M3uParser
import com.masar.app.data.remote.StreamHealthChecker
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.TvChannel
import com.masar.app.util.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class OfflineException : IllegalStateException("لا يوجد اتصال بالإنترنت")

class LiveTvRepository(
    private val context: Context,
    private val dao: MasarDao,
    private val iptvService: IptvService,
    private val healthChecker: StreamHealthChecker
) {
    private val cacheTtlMs = 20 * 60 * 1000L
    private val prefetchSemaphore = Semaphore(3)

    fun observeChannels(countryCode: String): Flow<List<TvChannel>> =
        dao.observeTvChannels(countryCode.lowercase()).map { list -> list.map { it.toDomain() } }

    suspend fun getChannelById(id: String): TvChannel? = withContext(Dispatchers.IO) {
        dao.getTvChannelById(id)?.toDomain()
    }

    suspend fun getChannelsSnapshot(countryCode: String): List<TvChannel> =
        withContext(Dispatchers.IO) {
            dao.getTvChannels(countryCode.lowercase()).map { it.toDomain() }
        }

    suspend fun refreshCountry(countryCode: String, force: Boolean = false): Result<List<TvChannel>> =
        withContext(Dispatchers.IO) {
            val code = SupportedCountries.fromCode(countryCode).code
            val now = System.currentTimeMillis()
            val lastUpdated = dao.getTvLastUpdated(code)
            val cached = dao.getTvChannels(code)

            if (!force && cached.isNotEmpty() && lastUpdated != null && (now - lastUpdated) < cacheTtlMs) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }

            if (!NetworkMonitor.isOnline(context)) {
                return@withContext if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(OfflineException())
                }
            }

            try {
                val url = "https://iptv-org.github.io/iptv/countries/$code.m3u"
                val parsed = runCatching {
                    val m3uText = iptvService.fetchPlaylist(url)
                    M3uParser.parse(m3uText, code)
                }.getOrDefault(emptyList())

                val extras = VerifiedCuratedChannels.extrasForCountry(code)
                val mergedCandidates = mergeDeduplicated(parsed, extras)

                // Deep-probe master -> variant -> segment bytes so broken channels are never shown
                val verified = healthChecker.filterVerifiedChannels(mergedCandidates)
                val finalChannels = if (verified.isNotEmpty()) verified else extras

                if (finalChannels.isNotEmpty()) {
                    val entities = finalChannels.mapIndexed { index, ch ->
                        TvChannelEntity(
                            id = ch.id,
                            countryCode = ch.countryCode,
                            nameArabic = ch.nameArabic,
                            streamUrl = ch.streamUrl,
                            logoUrl = ch.logoUrl,
                            categoryArabic = ch.categoryArabic,
                            qualityTag = ch.qualityTag,
                            alternateSourcesSerialized = TvChannelEntity.encodeStreamSources(ch.alternateSources),
                            userAgent = ch.userAgent,
                            referrer = ch.referrer,
                            sortOrder = index,
                            updatedAtMillis = now
                        )
                    }
                    dao.replaceTvChannelsForCountry(code, entities)
                    Result.success(finalChannels)
                } else if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(OfflineException())
                }
            } catch (_: Exception) {
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(OfflineException())
                }
            }
        }

    private fun mergeDeduplicated(primary: List<TvChannel>, extras: List<TvChannel>): List<TvChannel> {
        val out = ArrayList<TvChannel>()
        val seenUrls = HashSet<String>()
        val seenNames = HashSet<String>()
        for (ch in primary + extras) {
            if (seenUrls.add(ch.streamUrl) && seenNames.add(ch.nameArabic)) {
                out.add(ch)
            }
        }
        return out
    }

    suspend fun prefetchCountries(priorityCountryCode: String) = coroutineScope {
        val priority = SupportedCountries.fromCode(priorityCountryCode).code
        runCatching { refreshCountry(priority, force = false) }
        val remaining = SupportedCountries.all.map { it.code }.filter { it != priority }
        remaining.map { code ->
            async(Dispatchers.IO) {
                prefetchSemaphore.withPermit {
                    runCatching { refreshCountry(code, force = false) }
                }
            }
        }.awaitAll()
    }
}
