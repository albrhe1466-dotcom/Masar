package com.masar.app.data.repository

import com.masar.app.data.local.MasarDao
import com.masar.app.data.local.PodcastEpisodeEntity
import com.masar.app.data.local.PodcastShowEntity
import com.masar.app.data.remote.IptvService
import com.masar.app.data.remote.ItunesPodcastService
import com.masar.app.data.remote.RssFeedParser
import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.PodcastEpisode
import com.masar.app.domain.model.PodcastShow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class PodcastRepository(
    private val dao: MasarDao,
    private val rawFetcher: IptvService,
    private val itunesService: ItunesPodcastService
) {
    private val curatedShows = listOf(
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/89/1713955813943-768/rss-feed.rss",
            title = "فنجان",
            author = "ثمانية",
            description = "حوارات عميقة مع عبدالرحمن أبومالح حول المجتمع والثقافة والأعمال",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/fa/cf/81/facf8123-54f3-caeb-8779-dc090bad60c1/mza_3145696609880249843.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/87/1713892895500-429/rss-feed.rss",
            title = "سقراط",
            author = "ثمانية",
            description = "لقاءات مع قيادات التحول والمشاريع الكبرى مع عمر الجريسي",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/af/83/c1/af83c182-c1fe-2b22-ae7a-19a7119ceef5/mza_11011506470849485523.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/82/1713788770433-974/rss-feed.rss",
            title = "مرتدة",
            author = "ثمانية",
            description = "تحليلات ومناقشات كرة القدم السعودية والعالمية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/5f/dc/d2/5fdcd25a-a597-6884-62a8-532d8044d494/mza_11874703145376413529.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/71/1711997528372-292/rss-feed.rss",
            title = "سوالف بزنس",
            author = "ثمانية",
            description = "قصص وتجارب رواد الأعمال في العالم العربي مع مشهور الدبيان",
            artworkUrl = "",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/53/1709207109848-733/rss-feed.rss",
            title = "أشياء غيرتنا",
            author = "ثمانية",
            description = "قصص عن الأشياء التي غيّرت تفاصيل حياتنا اليومية",
            artworkUrl = "",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://feeds.simplecast.com/_rXD2gwQ",
            title = "بدون ورق",
            author = "فيصل العقل",
            description = "حوارات عفوية وثرية مع شخصيات عربية ملهمة",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/e7/00/53/e7005374-4ab0-51a5-cc5c-5e031edeb6e3/mza_17250193512233458278.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://www.omnycontent.com/d/playlist/9c074afa-3313-47e8-b802-a9f900789975/e54931fc-28a8-4b63-85fa-ab05007b29a8/13f1f6de-b3cf-436f-adce-ab0500824437/podcast.rss",
            title = "بعد أمس",
            author = "أثير",
            description = "قراءة يومية هادئة وعميقة لأبرز أحداث المنطقة والعالم",
            artworkUrl = "",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://feeds.soundcloud.com/users/soundcloud:users:92059239/sounds.rss",
            title = "أبجورة",
            author = "بودكاست أبجورة",
            description = "تأملات ومقالات مسموعة بأسلوب دافئ وممتع",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts115/v4/63/0e/12/630e1229-d3bd-a1c6-ab36-ec21854e26cc/mza_15223005214352073060.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://www.omnycontent.com/d/playlist/93ede1a5-f219-4562-a4af-b0c100d3da54/f939c71c-0ed7-4e75-95d5-b1a701186caa/db09f41f-4c42-4edb-846d-b1a70119cc47/podcast.rss",
            title = "بسط",
            author = "محمد فتوح",
            description = "تبسيط المعرفة والأفكار بأسلوب عربي مشوّق",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/80/f0/cf/80f0cf62-2241-0257-e38d-fda17fe83648/mza_11384528610745631899.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/de1b51f0/podcast/rss",
            title = "بودكاست كورة",
            author = "موفق وإياد",
            description = "أخبار وتحليلات الدوريات العربية والعالمية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/93/39/26/93392648-4913-1f3e-ff1d-2bda4e7d76d8/mza_7827946967778601962.jpg/600x600bb.jpg",
            isCustom = false,
            updatedAtMillis = 0L
        )
    )

    fun observeShows(): Flow<List<PodcastShow>> =
        dao.observePodcastShows().map { list -> list.map { it.toDomain() } }

    fun observeEpisodesForShow(feedUrl: String): Flow<List<PodcastEpisode>> =
        dao.observeEpisodesForShow(feedUrl).map { list -> list.map { it.toDomain() } }

    fun observeDownloadedEpisodes(): Flow<List<PodcastEpisode>> =
        dao.observeDownloadedEpisodes().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getPodcastShowCount() == 0) {
            dao.insertPodcastShowsIgnore(curatedShows)
        }
    }

    suspend fun refreshShowEpisodes(feedUrl: String, isCustom: Boolean = false): Result<List<PodcastEpisode>> =
        withContext(Dispatchers.IO) {
            try {
                val xml = rawFetcher.fetchPlaylist(feedUrl)
                val parsed = RssFeedParser.parse(xml, feedUrl, isCustom = isCustom)
                val existing = dao.getEpisodesForShow(feedUrl).associateBy { it.id }

                // Update show artwork automatically from RSS <itunes:image>
                val currentShow = dao.getPodcastShow(feedUrl)
                dao.upsertPodcastShow(
                    PodcastShowEntity(
                        feedUrl = feedUrl,
                        title = parsed.show.title.ifBlank { currentShow?.title ?: "بودكاست" },
                        author = parsed.show.author.ifBlank { currentShow?.author ?: "بودكاست" },
                        description = parsed.show.description.ifBlank { currentShow?.description.orEmpty() },
                        artworkUrl = parsed.show.artworkUrl.ifBlank { currentShow?.artworkUrl.orEmpty() },
                        isCustom = isCustom || (currentShow?.isCustom == true),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )

                val mergedEntities = parsed.episodes.map { ep ->
                    val prev = existing[ep.id]
                    PodcastEpisodeEntity(
                        id = ep.id,
                        showFeedUrl = ep.showFeedUrl,
                        showTitle = ep.showTitle,
                        title = ep.title,
                        description = ep.description,
                        audioUrl = ep.audioUrl,
                        artworkUrl = ep.artworkUrl.ifBlank { currentShow?.artworkUrl.orEmpty() },
                        durationSeconds = ep.durationSeconds,
                        publishedAtMillis = ep.publishedAtMillis,
                        localFilePath = prev?.localFilePath,
                        isDownloaded = prev?.isDownloaded ?: false
                    )
                }

                if (mergedEntities.isNotEmpty()) {
                    dao.insertEpisodes(mergedEntities)
                }
                Result.success(mergedEntities.map { it.toDomain() })
            } catch (e: Exception) {
                val fallback = dao.getEpisodesForShow(feedUrl).map { it.toDomain() }
                if (fallback.isNotEmpty()) Result.success(fallback) else Result.failure(e)
            }
        }

    suspend fun searchArabicPodcasts(query: String): Result<List<PodcastShow>> =
        withContext(Dispatchers.IO) {
            try {
                val response = itunesService.searchPodcasts(query.trim())
                val shows = response.results.orEmpty().mapNotNull { dto ->
                    val feed = dto.feedUrl?.trim()?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
                    val art = dto.artworkUrl600?.takeIf { it.startsWith("http") }
                        ?: dto.artworkUrl100?.takeIf { it.startsWith("http") }
                        ?: ""
                    PodcastShow(
                        feedUrl = feed,
                        title = ArabicMediaNormalizer.normalizePodcastLabel(dto.collectionName).ifBlank { "بودكاست عربي" },
                        author = ArabicMediaNormalizer.normalizePodcastLabel(dto.artistName).ifBlank { "بودكاست" },
                        description = "",
                        artworkUrl = art,
                        isCustom = true
                    )
                }
                Result.success(shows)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun subscribeShow(show: PodcastShow) = withContext(Dispatchers.IO) {
        dao.upsertPodcastShow(
            PodcastShowEntity(
                feedUrl = show.feedUrl,
                title = show.title,
                author = show.author,
                description = show.description,
                artworkUrl = show.artworkUrl,
                isCustom = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun addCustomRssFeed(url: String): Result<PodcastShow> = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال رابط صحيح يبدأ بـ http أو https"))
        }
        try {
            val xml = rawFetcher.fetchPlaylist(trimmed)
            val parsed = RssFeedParser.parse(xml, trimmed, isCustom = true)
            subscribeShow(parsed.show)
            val entities = parsed.episodes.map { ep ->
                PodcastEpisodeEntity(
                    id = ep.id,
                    showFeedUrl = ep.showFeedUrl,
                    showTitle = ep.showTitle,
                    title = ep.title,
                    description = ep.description,
                    audioUrl = ep.audioUrl,
                    artworkUrl = ep.artworkUrl,
                    durationSeconds = ep.durationSeconds,
                    publishedAtMillis = ep.publishedAtMillis,
                    localFilePath = null,
                    isDownloaded = false
                )
            }
            if (entities.isNotEmpty()) dao.insertEpisodes(entities)
            Result.success(parsed.show)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
