package com.masar.app.data.repository

import android.content.Context
import com.masar.app.data.local.MasarDao
import com.masar.app.data.local.TvChannelEntity
import com.masar.app.data.remote.IptvService
import com.masar.app.data.remote.M3uParser
import com.masar.app.data.remote.StreamHealthChecker
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.TvChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OfflineException : IllegalStateException("لا يوجد اتصال بالإنترنت")

class LiveTvRepository(
    @Suppress("unused") private val context: Context,
    private val dao: MasarDao,
    private val iptvService: IptvService,
    @Suppress("unused") private val healthChecker: StreamHealthChecker
) {
    private val cacheTtlMs = 20 * 60 * 1000L

    fun observeChannels(countryCode: String): Flow<List<TvChannel>> =
        dao.observeTvChannels(countryCode.lowercase()).map { list -> list.map { it.toDomain() } }

    suspend fun getChannelById(id: String): TvChannel? = withContext(Dispatchers.IO) {
        dao.getTvChannelById(id)?.toDomain()
    }

    suspend fun getChannelsSnapshot(countryCode: String): List<TvChannel> =
        withContext(Dispatchers.IO) {
            dao.getTvChannels(countryCode.lowercase()).map { it.toDomain() }
        }

    /** Instant 0ms local seeding so car head units NEVER sit on a blank shimmer screen. */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        dao.insertTvChannelsIgnore(PreloadedMediaCatalog.tvChannels())
    }

    /**
     * Single lightweight playlist fetch (no 500-connection startup storm!).
     * Never wipes pre-seeded working channels if the network or TLS fails on an older car ROM.
     */
    suspend fun refreshCountry(countryCode: String, force: Boolean = false): Result<List<TvChannel>> =
        withContext(Dispatchers.IO) {
            val code = SupportedCountries.fromCode(countryCode).code
            val now = System.currentTimeMillis()

            // Guarantee verified pre-seeded channels exist for this country immediately
            dao.insertTvChannelsIgnore(PreloadedMediaCatalog.tvChannelsForCountry(code))

            val lastUpdated = dao.getTvLastUpdated(code) ?: 0L
            val cached = dao.getTvChannels(code)

            if (!force && cached.isNotEmpty() && lastUpdated > 0L && (now - lastUpdated) < cacheTtlMs) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }

            try {
                val url = "https://iptv-org.github.io/iptv/countries/$code.m3u"
                val m3uText = iptvService.fetchPlaylist(url)
                val parsed = M3uParser.parse(m3uText, code)
                val seeds = PreloadedMediaCatalog.tvChannelsForCountry(code).map { it.toDomain() }
                val extras = VerifiedCuratedChannels.extrasForCountry(code)
                val merged = mergeDeduplicated(seeds, parsed + extras)

                if (merged.isNotEmpty()) {
                    val entities = merged.mapIndexed { index, ch ->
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
                    Result.success(merged)
                } else {
                    Result.success(cached.map { it.toDomain() })
                }
            } catch (_: Exception) {
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(OfflineException())
                }
            }
        }

    private fun mergeDeduplicated(primary: List<TvChannel>, secondary: List<TvChannel>): List<TvChannel> {
        val out = ArrayList<TvChannel>()
        val seenUrls = HashSet<String>()
        val seenNames = HashSet<String>()
        for (ch in primary + secondary) {
            if (seenUrls.add(ch.streamUrl) && seenNames.add(ch.nameArabic)) {
                out.add(ch)
            }
        }
        return out
    }
}
