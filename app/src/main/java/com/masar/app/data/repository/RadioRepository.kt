package com.masar.app.data.repository

import com.masar.app.data.local.MasarDao
import com.masar.app.data.local.RadioStationEntity
import com.masar.app.data.remote.RadioBrowserService
import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.RadioStation
import com.masar.app.domain.model.SupportedCountries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class RadioRepository(
    private val dao: MasarDao,
    private val radioService: RadioBrowserService
) {
    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )
    private val cacheTtlMs = 20 * 60 * 1000L
    private val prefetchSemaphore = Semaphore(3)

    fun observeStations(countryCode: String): Flow<List<RadioStation>> =
        dao.observeRadioStations(countryCode.lowercase()).map { list -> list.map { it.toDomain() } }

    suspend fun getStationById(uuid: String): RadioStation? = withContext(Dispatchers.IO) {
        dao.getRadioStationById(uuid)?.toDomain()
    }

    suspend fun getStationsSnapshot(countryCode: String): List<RadioStation> =
        withContext(Dispatchers.IO) {
            dao.getRadioStations(countryCode.lowercase()).map { it.toDomain() }
        }

    suspend fun refreshCountry(countryCode: String, force: Boolean = false): Result<List<RadioStation>> =
        withContext(Dispatchers.IO) {
            val country = SupportedCountries.fromCode(countryCode)
            val code = country.code
            val now = System.currentTimeMillis()
            val lastUpdated = dao.getRadioLastUpdated(code)
            val cached = dao.getRadioStations(code)

            if (!force && cached.isNotEmpty() && lastUpdated != null && (now - lastUpdated) < cacheTtlMs) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }

            var lastError: Exception? = null
            for (mirror in mirrors) {
                try {
                    val url = "$mirror/json/stations/bycountrycodeexact/${country.isoUpper}" +
                        "?limit=60&hidebroken=true&order=clickcount&reverse=true"
                    val dtos = radioService.getStationsByCountry(url)
                    val seenUrls = HashSet<String>()
                    val stations = dtos.mapNotNull { dto ->
                        val streamUrl = dto.urlResolved?.takeIf { it.startsWith("http") }
                            ?: dto.url?.takeIf { it.startsWith("http") }
                            ?: return@mapNotNull null
                        if (!seenUrls.add(streamUrl)) return@mapNotNull null
                        val uuid = dto.stationUuid?.takeIf { it.isNotBlank() }
                            ?: streamUrl.hashCode().toString()
                        val nameArabic = ArabicMediaNormalizer.normalizeRadioStationName(dto.name.orEmpty())
                        val tagArabic = ArabicMediaNormalizer.normalizeCategory(dto.tags)
                        val logoUrl = dto.favicon?.trim().orEmpty().takeIf { it.startsWith("http") }.orEmpty()
                        RadioStation(
                            uuid = uuid,
                            countryCode = code,
                            nameArabic = nameArabic,
                            streamUrl = streamUrl,
                            logoUrl = logoUrl,
                            tagsArabic = tagArabic,
                            bitrate = dto.bitrate ?: 0
                        )
                    }

                    if (stations.isNotEmpty()) {
                        val entities = stations.mapIndexed { idx, s ->
                            RadioStationEntity(
                                uuid = s.uuid,
                                countryCode = s.countryCode,
                                nameArabic = s.nameArabic,
                                streamUrl = s.streamUrl,
                                logoUrl = s.logoUrl,
                                tagsArabic = s.tagsArabic,
                                bitrate = s.bitrate,
                                sortOrder = idx,
                                updatedAtMillis = now
                            )
                        }
                        dao.replaceRadioStationsForCountry(code, entities)
                        return@withContext Result.success(stations)
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }

            if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDomain() })
            } else {
                Result.failure(lastError ?: IllegalStateException("تعذر تحميل الإذاعات حالياً"))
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
