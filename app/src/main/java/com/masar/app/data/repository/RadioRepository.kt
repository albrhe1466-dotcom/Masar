package com.masar.app.data.repository

import com.masar.app.data.local.MasarDao
import com.masar.app.data.local.RadioStationEntity
import com.masar.app.data.remote.RadioBrowserService
import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.RadioStation
import com.masar.app.domain.model.SupportedCountries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RadioRepository(
    private val dao: MasarDao,
    private val radioService: RadioBrowserService
) {
    // HTTPS first, then HTTP fallbacks for older Android 7 car ROMs with wrong system clocks
    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "http://de1.api.radio-browser.info",
        "http://nl1.api.radio-browser.info"
    )
    private val cacheTtlMs = 20 * 60 * 1000L

    fun observeStations(countryCode: String): Flow<List<RadioStation>> =
        dao.observeRadioStations(countryCode.lowercase()).map { list -> list.map { it.toDomain() } }

    suspend fun getStationById(uuid: String): RadioStation? = withContext(Dispatchers.IO) {
        dao.getRadioStationById(uuid)?.toDomain()
    }

    suspend fun getStationsSnapshot(countryCode: String): List<RadioStation> =
        withContext(Dispatchers.IO) {
            dao.getRadioStations(countryCode.lowercase()).map { it.toDomain() }
        }

    /** Instant 0ms local seeding so Radio works immediately on car head units. */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        dao.insertRadioStationsIgnore(PreloadedMediaCatalog.radioStations())
    }

    suspend fun refreshCountry(countryCode: String, force: Boolean = false): Result<List<RadioStation>> =
        withContext(Dispatchers.IO) {
            val country = SupportedCountries.fromCode(countryCode)
            val code = country.code
            val now = System.currentTimeMillis()

            dao.insertRadioStationsIgnore(
                PreloadedMediaCatalog.radioStations().filter { it.countryCode == code }
            )

            val lastUpdated = dao.getRadioLastUpdated(code) ?: 0L
            val cached = dao.getRadioStations(code)

            if (!force && cached.isNotEmpty() && lastUpdated > 0L && (now - lastUpdated) < cacheTtlMs) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }

            for (mirror in mirrors) {
                try {
                    val url = "$mirror/json/stations/bycountrycodeexact/${country.isoUpper}" +
                        "?limit=45&hidebroken=true&order=clickcount&reverse=true"
                    val dtos = radioService.getStationsByCountry(url)
                    val seeds = PreloadedMediaCatalog.radioStations().filter { it.countryCode == code }.map { it.toDomain() }
                    val seenUrls = HashSet<String>()
                    val seenNames = HashSet<String>()
                    val merged = ArrayList<RadioStation>()

                    for (s in seeds) {
                        if (seenUrls.add(s.streamUrl) && seenNames.add(s.nameArabic)) merged.add(s)
                    }

                    for (dto in dtos) {
                        val streamUrl = dto.urlResolved?.takeIf { it.startsWith("http") }
                            ?: dto.url?.takeIf { it.startsWith("http") }
                            ?: continue
                        if (!seenUrls.add(streamUrl)) continue
                        val uuid = dto.stationUuid?.takeIf { it.isNotBlank() }
                            ?: streamUrl.hashCode().toString()
                        val nameArabic = ArabicMediaNormalizer.normalizeRadioStationName(dto.name.orEmpty())
                        if (!seenNames.add(nameArabic)) continue
                        val tagArabic = ArabicMediaNormalizer.normalizeCategory(dto.tags)
                        val logoUrl = dto.favicon?.trim().orEmpty().takeIf { it.startsWith("http") }.orEmpty()
                        merged.add(
                            RadioStation(
                                uuid = uuid,
                                countryCode = code,
                                nameArabic = nameArabic,
                                streamUrl = streamUrl,
                                logoUrl = logoUrl,
                                tagsArabic = tagArabic,
                                bitrate = dto.bitrate ?: 0
                            )
                        )
                    }

                    if (merged.isNotEmpty()) {
                        val entities = merged.mapIndexed { idx, s ->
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
                        return@withContext Result.success(merged)
                    }
                } catch (_: Exception) {
                    // Try next mirror (including HTTP fallback for old car ROMs)
                }
            }

            if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDomain() })
            } else {
                Result.failure(OfflineException())
            }
        }
}
