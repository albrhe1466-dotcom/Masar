package com.masar.app.data.repository

import com.masar.app.data.local.MasarDao
import com.masar.app.data.local.TvChannelEntity
import com.masar.app.data.remote.IptvService
import com.masar.app.data.remote.M3uParser
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.TvChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class LiveTvRepository(
    private val dao: MasarDao,
    private val iptvService: IptvService
) {
    private val cacheTtlMs = 20 * 60 * 1000L // 20 minutes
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

            try {
                val url = "https://iptv-org.github.io/iptv/countries/$code.m3u"
                val m3uText = iptvService.fetchPlaylist(url)
                val parsed = M3uParser.parse(m3uText, code)
                if (parsed.isNotEmpty()) {
                    val entities = parsed.mapIndexed { index, ch ->
                        TvChannelEntity(
                            id = ch.id,
                            countryCode = ch.countryCode,
                            nameArabic = ch.nameArabic,
                            streamUrl = ch.streamUrl,
                            logoUrl = ch.logoUrl,
                            categoryArabic = ch.categoryArabic,
                            qualityTag = ch.qualityTag,
                            fallbackUrlsSerialized = ch.fallbackUrls.joinToString("\n"),
                            userAgent = ch.userAgent,
                            referrer = ch.referrer,
                            sortOrder = index,
                            updatedAtMillis = now
                        )
                    }
                    dao.replaceTvChannelsForCountry(code, entities)
                    Result.success(parsed)
                } else if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(IllegalStateException("لا توجد قنوات متاحة حالياً"))
                }
            } catch (e: Exception) {
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(e)
                }
            }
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
