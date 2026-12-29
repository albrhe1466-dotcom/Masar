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
        // Saudi Arabia (sa)
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/89/1713955813943-768/rss-feed.rss",
            title = "فنجان", author = "ثمانية",
            description = "حوارات عميقة مع عبدالرحمن أبومالح حول المجتمع والثقافة والأعمال",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/fa/cf/81/facf8123-54f3-caeb-8779-dc090bad60c1/mza_3145696609880249843.jpg/600x600bb.jpg",
            countryCode = "sa", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/87/1713892895500-429/rss-feed.rss",
            title = "سقراط", author = "ثمانية",
            description = "لقاءات مع قيادات التحول والمشاريع الكبرى مع عمر الجريسي",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/af/83/c1/af83c182-c1fe-2b22-ae7a-19a7119ceef5/mza_11011506470849485523.jpg/600x600bb.jpg",
            countryCode = "sa", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/82/1713788770433-974/rss-feed.rss",
            title = "مرتدة", author = "ثمانية",
            description = "تحليلات ومناقشات كرة القدم السعودية والعالمية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/5f/dc/d2/5fdcd25a-a597-6884-62a8-532d8044d494/mza_11874703145376413529.jpg/600x600bb.jpg",
            countryCode = "sa", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/71/1711997528372-292/rss-feed.rss",
            title = "سوالف بزنس", author = "ثمانية",
            description = "قصص وتجارب رواد الأعمال في العالم العربي مع مشهور الدبيان",
            artworkUrl = "", countryCode = "sa", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://files.hosting.thmanyah.com/podcasts/53/1709207109848-733/rss-feed.rss",
            title = "أشياء غيرتنا", author = "ثمانية",
            description = "قصص عن الأشياء التي غيّرت تفاصيل حياتنا اليومية",
            artworkUrl = "", countryCode = "sa", isCustom = false, updatedAtMillis = 0L
        ),

        // Morocco (ma) — curated Moroccan Arabic shows
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/5f95ef20/podcast/rss",
            title = "يحكى أنهن... عن المرأة في تاريخ المغرب", author = "فاطمة الزهراء لعبار",
            description = "قصص وشخصيات نسائية تركت أثراً في تاريخ المغرب وثقافته",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/2b/fd/81/2bfd8197-ff57-1542-cf8a-d8b4d5e833bd/mza_4768942081405769843.jpg/600x600bb.jpg",
            countryCode = "ma", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/116143dd8/podcast/rss",
            title = "بودكاست غين", author = "الصالون المغربي",
            description = "حوارات ثقافية وفكرية مغربية هادئة",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/d2/d8/8d/d2d88d70-5547-5bbd-3914-9b2b8efb79ca/mza_12946418015552493706.jpg/600x600bb.jpg",
            countryCode = "ma", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/10176567c/podcast/rss",
            title = "أحكي عن تراثي", author = "مؤسسة صون التراث بالرباط",
            description = "رحلات صوتية في التراث المغربي الأصيل والمدن العتيقة",
            artworkUrl = "", countryCode = "ma", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://feeds.transistor.fm/aswat-d943c7f5-5e12-42d8-9cdd-26b2ba569889",
            title = "أصوات", author = "معهد العالم العربي",
            description = "قصص وحوارات من المغرب والعالم العربي",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/be/ef/d8/beefd8c9-5dbd-16a3-613f-c0746fe87b2c/mza_16881507082647937096.jpg/600x600bb.jpg",
            countryCode = "ma", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://www.spreaker.com/show/6955177/episodes/feed",
            title = "فصل بودكاست", author = "فصل",
            description = "مواضيع اجتماعية وثقافية قريبة من الحياة اليومية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/56/56/80/56568073-9fd0-b339-3974-1af9adc25c9a/mza_17587361442916784355.jpg/600x600bb.jpg",
            countryCode = "ma", isCustom = false, updatedAtMillis = 0L
        ),

        // UAE (ae)
        PodcastShowEntity(
            feedUrl = "https://media.albayan.ae/podcasts/global_women_forum/global_women_forum.xml",
            title = "حوارات دبي", author = "صحيفة البيان",
            description = "حوارات ومبادرات ملهمة من الإمارات",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts125/v4/e7/56/47/e7564775-74ed-0b81-52ef-9973d7ae8b1d/mza_6540976596229428994.jpg/600x600bb.jpg",
            countryCode = "ae", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://www.omnycontent.com/d/playlist/93ede1a5-f219-4562-a4af-b0c100d3da54/f939c71c-0ed7-4e75-95d5-b1a701186caa/db09f41f-4c42-4edb-846d-b1a70119cc47/podcast.rss",
            title = "بسط", author = "محمد فتوح",
            description = "تبسيط المعرفة والأفكار بأسلوب عربي مشوّق",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/80/f0/cf/80f0cf62-2241-0257-e38d-fda17fe83648/mza_11384528610745631899.jpg/600x600bb.jpg",
            countryCode = "ae", isCustom = false, updatedAtMillis = 0L
        ),

        // Qatar (qa)
        PodcastShowEntity(
            feedUrl = "https://www.omnycontent.com/d/playlist/9c074afa-3313-47e8-b802-a9f900789975/e54931fc-28a8-4b63-85fa-ab05007b29a8/13f1f6de-b3cf-436f-adce-ab0500824437/podcast.rss",
            title = "بعد أمس", author = "أثير",
            description = "قراءة يومية هادئة وعميقة لأبرز أحداث المنطقة والعالم",
            artworkUrl = "", countryCode = "qa", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://www.omnycontent.com/d/playlist/9c074afa-3313-47e8-b802-a9f900789975/3eff11f3-e4ef-4a6f-9716-aa0f008bb0e8/0fd96dfb-9a95-4297-9405-aa0f008cba64/podcast.rss",
            title = "رموز", author = "أثير",
            description = "سير شخصيات عربية مؤثرة في الأدب والتاريخ والفكر",
            artworkUrl = "", countryCode = "qa", isCustom = false, updatedAtMillis = 0L
        ),

        // Bahrain (bh)
        PodcastShowEntity(
            feedUrl = "https://feeds.blubrry.com/feeds/BACApodcasts.xml",
            title = "بودكاست هيئة البحرين للثقافة", author = "البحرين للثقافة والآثار",
            description = "ندوات وحكايات حول التاريخ والثقافة البحرينية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts115/v4/de/f8/06/def80695-7e79-296c-ee97-a61b59f3322a/mza_17458468706205974055.jpg/600x600bb.jpg",
            countryCode = "bh", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://rss.adhari.com/feed.xml",
            title = "رونغ سايد", author = "إذاعة البحرين",
            description = "حوارات خفيفة ومتنوعة من البحرين",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/c8/5e/d5/c85ed5f0-6bfd-88a0-de2f-396b8b3c1725/mza_6482007689923587221.jpg/600x600bb.jpg",
            countryCode = "bh", isCustom = false, updatedAtMillis = 0L
        ),

        // Oman (om)
        PodcastShowEntity(
            feedUrl = "https://rss.buzzsprout.com/2403509.rss",
            title = "عُمان عبر الزمان", author = "الصمود",
            description = "محطات تاريخية وثقافية من سلطنة عُمان",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/47/b8/76/47b87625-13a0-4c8b-8f2f-f075c7a17b07/mza_6800921009472343702.jpg/600x600bb.jpg",
            countryCode = "om", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://feeds.soundcloud.com/users/soundcloud:users:761635843/sounds.rss",
            title = "الرؤية بودكاست", author = "صحيفة الرؤية",
            description = "مناقشات اقتصادية واجتماعية عُمانية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts125/v4/03/fa/d7/03fad7d0-81d2-a3b9-1981-70297b21da29/mza_12518005009846222219.jpg/600x600bb.jpg",
            countryCode = "om", isCustom = false, updatedAtMillis = 0L
        ),

        // Kuwait (kw)
        PodcastShowEntity(
            feedUrl = "https://feeds.simplecast.com/_rXD2gwQ",
            title = "بدون ورق", author = "فيصل العقل",
            description = "حوارات عفوية وثرية مع شخصيات عربية ملهمة",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/e7/00/53/e7005374-4ab0-51a5-cc5c-5e031edeb6e3/mza_17250193512233458278.jpg/600x600bb.jpg",
            countryCode = "kw", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/117e64df4/podcast/rss",
            title = "استثنائي مع يوسف الحداد", author = "بودكاست كويتي",
            description = "قصص وتجارب شبابية ملهمة من الكويت",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/52/ea/50/52ea5077-39a3-3338-3c2a-760a7e3d645c/mza_11043442420416297612.jpg/600x600bb.jpg",
            countryCode = "kw", isCustom = false, updatedAtMillis = 0L
        ),

        // Yemen (ye)
        PodcastShowEntity(
            feedUrl = "https://www.omnycontent.com/d/playlist/93ede1a5-f219-4562-a4af-b0c100d3da54/07678c92-ae4a-46fd-a752-b11c011f6f69/7469548f-7403-4c72-8245-b11c0120a355/podcast.rss",
            title = "اليمن بودكاست", author = "أسامة عادل",
            description = "قراءة في الشأن اليمني والتاريخ والثقافة",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts122/v4/c2/68/94/c26894b9-09f5-54c7-f16a-4f49c72cd705/mza_10030179187001193890.jpg/600x600bb.jpg",
            countryCode = "ye", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/61a1fc28/podcast/rss",
            title = "خطوات يمن", author = "عبده بغيل",
            description = "حوارات مع مبادرين وشباب يمنيين",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/80/cf/b6/80cfb67a-46ee-3800-0c80-f9b2dab97c65/mza_10453977083415487698.jpg/600x600bb.jpg",
            countryCode = "ye", isCustom = false, updatedAtMillis = 0L
        ),

        // Algeria (dz)
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/5ca485b0/podcast/rss",
            title = "بودكاست سويعة", author = "سويعة",
            description = "حوارات مغاربية خفيفة وعميقة",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts122/v4/40/f9/aa/40f9aab4-6b46-c3f7-886e-bf9d2dfe4423/mza_9234506939932383511.jpg/600x600bb.jpg",
            countryCode = "dz", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/32c1f96c/podcast/rss",
            title = "قهوة وبودكاست جزائري", author = "أسماء بن موسى",
            description = "قصص وتطوير ذات باللهجة الجزائرية والعربية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/ed/50/1b/ed501b15-5bcc-5c07-9ef7-ed049bd5125f/mza_14151322411023308449.jpg/600x600bb.jpg",
            countryCode = "dz", isCustom = false, updatedAtMillis = 0L
        ),

        // Tunisia (tn)
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/267c80a0/podcast/rss",
            title = "بودكاست الإذاعة التونسية", author = "الإذاعة التونسية",
            description = "برامج وحوارات إذاعية من تونس",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts123/v4/ed/d5/1e/edd51e4b-fbb0-11c7-a188-5b3f76eea768/mza_9488471389695819506.jpg/600x600bb.jpg",
            countryCode = "tn", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/56a2a020/podcast/rss",
            title = "زاوية بودكاست", author = "زاوية",
            description = "مواضيع اجتماعية وثقافية تونسية وعربية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts112/v4/0d/f7/eb/0df7eb56-7d8a-5ff1-eb73-f6df3b47c0ef/mza_2097164703530778258.jpg/600x600bb.jpg",
            countryCode = "tn", isCustom = false, updatedAtMillis = 0L
        ),

        // Egypt (eg)
        PodcastShowEntity(
            feedUrl = "https://feeds.soundcloud.com/users/soundcloud:users:92059239/sounds.rss",
            title = "أبجورة", author = "بودكاست أبجورة",
            description = "تأملات ومقالات مسموعة بأسلوب دافئ وممتع",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts115/v4/63/0e/12/630e1229-d3bd-a1c6-ab36-ec21854e26cc/mza_15223005214352073060.jpg/600x600bb.jpg",
            countryCode = "eg", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://anchor.fm/s/de1b51f0/podcast/rss",
            title = "بودكاست كورة", author = "موفق وإياد",
            description = "أخبار وتحليلات الدوريات العربية والعالمية",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts126/v4/93/39/26/93392648-4913-1f3e-ff1d-2bda4e7d76d8/mza_7827946967778601962.jpg/600x600bb.jpg",
            countryCode = "eg", isCustom = false, updatedAtMillis = 0L
        ),
        PodcastShowEntity(
            feedUrl = "https://feeds.castos.com/k90k5",
            title = "جدليات", author = "تكوين",
            description = "حوارات فكرية وثقافية من القاهرة",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/84/bc/87/84bc87c7-d6cd-e895-8473-03231af18803/mza_12784626846417486404.jpg/600x600bb.jpg",
            countryCode = "eg", isCustom = false, updatedAtMillis = 0L
        )
    )

    fun observeShows(): Flow<List<PodcastShow>> =
        dao.observePodcastShows().map { list -> list.map { it.toDomain() } }

    fun observeShowsByCountry(countryCode: String): Flow<List<PodcastShow>> =
        dao.observePodcastShowsByCountry(countryCode.lowercase()).map { list -> list.map { it.toDomain() } }

    fun observeEpisodesForShow(feedUrl: String): Flow<List<PodcastEpisode>> =
        dao.observeEpisodesForShow(feedUrl).map { list -> list.map { it.toDomain() } }

    fun observeDownloadedEpisodes(): Flow<List<PodcastEpisode>> =
        dao.observeDownloadedEpisodes().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        dao.insertPodcastShowsIgnore(curatedShows)
    }

    suspend fun refreshShowEpisodes(
        feedUrl: String,
        countryCode: String = "sa",
        isCustom: Boolean = false
    ): Result<List<PodcastEpisode>> =
        withContext(Dispatchers.IO) {
            try {
                val xml = rawFetcher.fetchPlaylist(feedUrl)
                val parsed = RssFeedParser.parse(xml, feedUrl, isCustom = isCustom)
                val existing = dao.getEpisodesForShow(feedUrl).associateBy { it.id }

                val currentShow = dao.getPodcastShow(feedUrl)
                dao.upsertPodcastShow(
                    PodcastShowEntity(
                        feedUrl = feedUrl,
                        title = parsed.show.title.ifBlank { currentShow?.title ?: "بودكاست" },
                        author = parsed.show.author.ifBlank { currentShow?.author ?: "بودكاست" },
                        description = parsed.show.description.ifBlank { currentShow?.description.orEmpty() },
                        artworkUrl = parsed.show.artworkUrl.ifBlank { currentShow?.artworkUrl.orEmpty() },
                        countryCode = currentShow?.countryCode ?: countryCode.lowercase(),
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

    suspend fun searchArabicPodcasts(query: String, countryCode: String): Result<List<PodcastShow>> =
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
                        countryCode = countryCode.lowercase(),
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
                countryCode = show.countryCode.lowercase(),
                isCustom = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun addCustomRssFeed(url: String, countryCode: String): Result<PodcastShow> = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال رابط صحيح يبدأ بـ http أو https"))
        }
        try {
            val xml = rawFetcher.fetchPlaylist(trimmed)
            val parsed = RssFeedParser.parse(xml, trimmed, isCustom = true)
            val showWithCountry = parsed.show.copy(countryCode = countryCode.lowercase())
            subscribeShow(showWithCountry)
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
            Result.success(showWithCountry)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
