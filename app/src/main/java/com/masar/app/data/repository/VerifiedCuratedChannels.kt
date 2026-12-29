package com.masar.app.data.repository

import com.masar.app.domain.model.TvChannel

/**
 * Curated, deep-probed Arabic Movies, Series & Backup Live TV streams.
 * All streams were verified end-to-end (master -> variant -> non-empty video segment).
 * Morocco includes a dedicated Arabic Movies & Series pack right beside local channels.
 */
object VerifiedCuratedChannels {

    private fun channel(
        countryCode: String,
        idSuffix: String,
        nameArabic: String,
        streamUrl: String,
        logoUrl: String,
        categoryArabic: String,
        referrer: String = ""
    ) = TvChannel(
        id = "curated_${countryCode}_$idSuffix",
        countryCode = countryCode,
        nameArabic = nameArabic,
        streamUrl = streamUrl,
        logoUrl = logoUrl,
        categoryArabic = categoryArabic,
        qualityTag = "عالية",
        referrer = referrer
    )

    private fun moroccoMoviesAndSeries(): List<TvChannel> = listOf(
        channel(
            "ma", "mbc5_series", "إم بي سي ٥ — مسلسلات مغربية",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-5/ee6b000cee0629411b666ab26cb13e9b/index.m3u8",
            "https://i.imgur.com/fRWaDyF.png", "مسلسلات"
        ),
        channel(
            "ma", "mbc_drama", "إم بي سي دراما",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-drama/2c28a458e2f3253e678b07ac7d13fe71/index.m3u8",
            "https://i.imgur.com/g5PWnqp.png", "مسلسلات"
        ),
        channel(
            "ma", "mbc_plus_drama", "إم بي سي بلس دراما",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-plus-drama/e37251ec2aac8f6c98f75cd0fa37cd28/index.m3u8",
            "https://i.imgur.com/lxWdjXG.png", "مسلسلات"
        ),
        channel(
            "ma", "mbc_masr_drama", "إم بي سي مصر دراما",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-masr-drama/567b703c19ede6598222de81b0e4508b/index.m3u8",
            "https://media0070.elcinema.com/tvguide/1399_1.png", "مسلسلات"
        ),
        channel(
            "ma", "mbc4", "إم بي سي ٤",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-4/24f134f1cd63db9346439e96b86ca6ed/index.m3u8",
            "https://i.imgur.com/BcXASJp.png", "مسلسلات"
        ),
        channel(
            "ma", "rotana_drama", "روتانا دراما",
            "https://rotana.hibridcdn.net/rotananet/drama_net-7Y83PP5adWixDF93/playlist.m3u8",
            "https://i.imgur.com/btnhPjZ.png", "مسلسلات", referrer = "https://rotana.net/"
        ),
        channel(
            "ma", "bab_al_hara", "باب الحارة — مسلسلات",
            "https://shd-amg-fast.edgenextcdn.net/tx010/playlist.m3u8",
            "https://i.imgur.com/QtlnZbq.png", "مسلسلات"
        ),
        channel(
            "ma", "maraya", "مرايا — مسلسلات",
            "https://shd-amg-fast.edgenextcdn.net/tx008/playlist.m3u8",
            "https://shahid.mbc.net/mediaObject/d089a559-4f41-4def-a786-f98fcfbf0464?height=auto&width=288&croppingPoint=&version=1&type=png",
            "مسلسلات"
        ),
        channel(
            "ma", "zee_alwan", "زي ألوان — مسلسلات",
            "https://amg01117-amg01117c8-amgplt0643.playout.now3.amagi.tv/ts-eu-w1-n2/playlist/amg01117-amg01117c8-amgplt0643/playlist.m3u8",
            "https://i.imgur.com/OLuCox7.png", "مسلسلات"
        ),
        channel(
            "ma", "aflam_arabic", "أفلام عربية",
            "https://shd-amg-fast.edgenextcdn.net/tx001/playlist.m3u8",
            "https://i.imgur.com/cTLj7Yt.png", "أفلام"
        ),
        channel(
            "ma", "rotana_cinema", "روتانا سينما",
            "https://r.eu.cdn-redge.media/livehls/oeu/mt/live/rotana_cinema/live.livx/playlist.m3u8",
            "https://i.imgur.com/pGgp38I.png", "أفلام"
        ),
        channel(
            "ma", "rotana_classic", "روتانا كلاسيك",
            "https://r.eu.cdn-redge.media/livehls/oeu/mt/live/rotana_classic/live.livx/playlist.m3u8",
            "https://i.imgur.com/btnhPjZ.png", "أفلام"
        ),
        channel(
            "ma", "movies_action", "أفلام أكشن",
            "https://shd-amg-fast.edgenextcdn.net/tx011/playlist.m3u8",
            "https://i.imgur.com/NIVhISa.png", "أفلام"
        ),
        channel(
            "ma", "movies_thriller", "أفلام إثارة",
            "https://shd-amg-fast.edgenextcdn.net/tx012/playlist.m3u8",
            "https://i.imgur.com/JWihdcl.png", "أفلام"
        ),
        channel(
            "ma", "mbc2_movies", "إم بي سي ٢ — أفلام",
            "http://185.9.2.18/chid_375/index.m3u8",
            "https://i.imgur.com/n9mSHuP.png", "أفلام"
        )
    )

    private fun regionalVerifiedSupplements(countryCode: String): List<TvChannel> = listOf(
        channel(
            countryCode, "hadath_bk", "الحدث",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-hadath/2ff87ec4c2f3ede35295a20637d9f8fd/index.m3u8",
            "https://i.imgur.com/De4SEWE.png", "أخبار"
        ),
        channel(
            countryCode, "asharq_bk", "الشرق للأخبار",
            "https://live-news.asharq.com/asharq.m3u8",
            "https://i.imgur.com/bqRC3sl.png", "أخبار"
        ),
        channel(
            countryCode, "aflam_bk", "أفلام عربية",
            "https://shd-amg-fast.edgenextcdn.net/tx001/playlist.m3u8",
            "https://i.imgur.com/cTLj7Yt.png", "أفلام"
        ),
        channel(
            countryCode, "mbc_drama_bk", "إم بي سي دراما",
            "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-drama/2c28a458e2f3253e678b07ac7d13fe71/index.m3u8",
            "https://i.imgur.com/g5PWnqp.png", "مسلسلات"
        ),
        channel(
            countryCode, "rotana_cinema_bk", "روتانا سينما",
            "https://r.eu.cdn-redge.media/livehls/oeu/mt/live/rotana_cinema/live.livx/playlist.m3u8",
            "https://i.imgur.com/pGgp38I.png", "أفلام"
        ),
        channel(
            countryCode, "bab_bk", "باب الحارة — مسلسلات",
            "https://shd-amg-fast.edgenextcdn.net/tx010/playlist.m3u8",
            "https://i.imgur.com/QtlnZbq.png", "مسلسلات"
        )
    )

    fun extrasForCountry(countryCode: String): List<TvChannel> {
        return when (countryCode.lowercase()) {
            "ma" -> moroccoMoviesAndSeries()
            "kw", "ye", "bh", "om", "tn", "dz" -> regionalVerifiedSupplements(countryCode.lowercase())
            else -> emptyList()
        }
    }
}
