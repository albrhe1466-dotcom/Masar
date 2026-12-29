package com.masar.app.data.repository

import com.masar.app.data.local.RadioStationEntity
import com.masar.app.data.local.TvChannelEntity
import com.masar.app.domain.model.StreamSource

/**
 * Verified, pre-seeded TV channels & live Radio stations for all 11 supported countries.
 * Gives Android car head units instant 0ms startup with ZERO stuck shimmer screens,
 * then silently enriches in the background when online.
 */
object PreloadedMediaCatalog {

    private fun tv(
        cc: String,
        idSuffix: String,
        name: String,
        url: String,
        logo: String,
        cat: String,
        sort: Int,
        referrer: String = "",
        alternates: List<StreamSource> = emptyList()
    ) = TvChannelEntity(
        id = "seed_tv_${cc}_$idSuffix",
        countryCode = cc,
        nameArabic = name,
        streamUrl = url,
        logoUrl = logo,
        categoryArabic = cat,
        qualityTag = "جودة عالية",
        alternateSourcesSerialized = TvChannelEntity.encodeStreamSources(alternates),
        userAgent = "",
        referrer = referrer,
        sortOrder = sort,
        updatedAtMillis = 0L
    )

    private fun radio(
        cc: String,
        idSuffix: String,
        name: String,
        url: String,
        logo: String,
        tag: String,
        sort: Int
    ) = RadioStationEntity(
        uuid = "seed_radio_${cc}_$idSuffix",
        countryCode = cc,
        nameArabic = name,
        streamUrl = url,
        logoUrl = logo,
        tagsArabic = tag,
        bitrate = 128,
        sortOrder = sort,
        updatedAtMillis = 0L
    )

    private const val HADATH_URL = "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-hadath/2ff87ec4c2f3ede35295a20637d9f8fd/index.m3u8"
    private const val HADATH_LOGO = "https://i.imgur.com/De4SEWE.png"
    private const val ASHARQ_URL = "https://live-news.asharq.com/asharq.m3u8"
    private const val ASHARQ_LOGO = "https://i.imgur.com/bqRC3sl.png"
    private const val AFLAM_URL = "https://shd-amg-fast.edgenextcdn.net/tx001/playlist.m3u8"
    private const val AFLAM_LOGO = "https://i.imgur.com/cTLj7Yt.png"
    private const val MBC5_URL = "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-5/ee6b000cee0629411b666ab26cb13e9b/index.m3u8"
    private const val MBC5_LOGO = "https://i.imgur.com/fRWaDyF.png"
    private const val MBC_DRAMA_URL = "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-drama/2c28a458e2f3253e678b07ac7d13fe71/index.m3u8"
    private const val MBC_DRAMA_LOGO = "https://i.imgur.com/g5PWnqp.png"
    private const val MBC_PLUS_DRAMA_URL = "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-plus-drama/e37251ec2aac8f6c98f75cd0fa37cd28/index.m3u8"
    private const val MBC_PLUS_DRAMA_LOGO = "https://i.imgur.com/lxWdjXG.png"
    private const val MBC_MASR_DRAMA_URL = "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-masr-drama/567b703c19ede6598222de81b0e4508b/index.m3u8"
    private const val MBC_MASR_DRAMA_LOGO = "https://media0070.elcinema.com/tvguide/1399_1.png"
    private const val MBC4_URL = "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-mbc-4/24f134f1cd63db9346439e96b86ca6ed/index.m3u8"
    private const val MBC4_LOGO = "https://i.imgur.com/BcXASJp.png"
    private const val ROTANA_CINEMA_URL = "https://r.eu.cdn-redge.media/livehls/oeu/mt/live/rotana_cinema/live.livx/playlist.m3u8"
    private const val ROTANA_CINEMA_LOGO = "https://i.imgur.com/pGgp38I.png"
    private const val ROTANA_CLASSIC_URL = "https://r.eu.cdn-redge.media/livehls/oeu/mt/live/rotana_classic/live.livx/playlist.m3u8"
    private const val ROTANA_CLASSIC_LOGO = "https://i.imgur.com/btnhPjZ.png"
    private const val ROTANA_DRAMA_URL = "https://rotana.hibridcdn.net/rotananet/drama_net-7Y83PP5adWixDF93/playlist.m3u8"
    private const val ROTANA_DRAMA_LOGO = "https://i.imgur.com/btnhPjZ.png"
    private const val BAB_URL = "https://shd-amg-fast.edgenextcdn.net/tx010/playlist.m3u8"
    private const val BAB_LOGO = "https://i.imgur.com/QtlnZbq.png"
    private const val MARAYA_URL = "https://shd-amg-fast.edgenextcdn.net/tx008/playlist.m3u8"
    private const val MARAYA_LOGO = "https://shahid.mbc.net/mediaObject/d089a559-4f41-4def-a786-f98fcfbf0464?height=auto&width=288&croppingPoint=&version=1&type=png"
    private const val ACTION_URL = "https://shd-amg-fast.edgenextcdn.net/tx011/playlist.m3u8"
    private const val ACTION_LOGO = "https://i.imgur.com/NIVhISa.png"
    private const val THRILLER_URL = "https://shd-amg-fast.edgenextcdn.net/tx012/playlist.m3u8"
    private const val THRILLER_LOGO = "https://i.imgur.com/JWihdcl.png"
    private const val ZEE_ALWAN_URL = "https://amg01117-amg01117c8-amgplt0643.playout.now3.amagi.tv/ts-eu-w1-n2/playlist/amg01117-amg01117c8-amgplt0643/playlist.m3u8"
    private const val ZEE_ALWAN_LOGO = "https://i.imgur.com/OLuCox7.png"
    private const val STORY_URL = "https://136044159.r.cdnsun.net/storychannel.m3u8"
    private const val STORY_LOGO = "https://i.imgur.com/ZBV6xph.png"

    fun tvChannels(): List<TvChannelEntity> = listOf(
        // Saudi Arabia (sa)
        tv("sa", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("sa", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("sa", "saudi_now", "السعودية الآن", "https://shd-gcp-live.edgenextcdn.net/live/bitmovin-ksa-now/71ed3aa814c643306c0a8bc4fcc7d17f/index.m3u8", "https://i.imgur.com/sEOjApe.png", "عامة", 2),
        tv("sa", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),
        tv("sa", "rotana_cinema", "روتانا سينما", ROTANA_CINEMA_URL, ROTANA_CINEMA_LOGO, "أفلام", 4),
        tv("sa", "rotana_drama", "روتانا دراما", ROTANA_DRAMA_URL, ROTANA_DRAMA_LOGO, "مسلسلات", 5, referrer = "https://rotana.net/"),
        tv("sa", "rotana_classic", "روتانا كلاسيك", ROTANA_CLASSIC_URL, ROTANA_CLASSIC_LOGO, "أفلام", 6),
        tv("sa", "rotana_kh", "روتانا خليجية", "https://rotana.hibridcdn.net/rotananet/khaleeji_net-7Y83PP5adWixDF93/playlist.m3u8", "https://i.imgur.com/7o4HgrP.png", "ترفيه", 7, referrer = "https://rotana.net/"),
        tv("sa", "bab", "باب الحارة", BAB_URL, BAB_LOGO, "مسلسلات", 8),
        tv("sa", "maraya", "مرايا", MARAYA_URL, MARAYA_LOGO, "مسلسلات", 9),
        tv("sa", "action", "أفلام أكشن", ACTION_URL, ACTION_LOGO, "أفلام", 10),
        tv("sa", "thriller", "أفلام إثارة", THRILLER_URL, THRILLER_LOGO, "أفلام", 11),
        tv("sa", "asharq_doc", "الشرق الوثائقية", "https://svs.itworkscdn.net/asharqdocumentarylive/asharqdocumentary.smil/playlist_dvr.m3u8", "https://i.imgur.com/v6VsFEt.png", "وثائقية", 12),
        tv("sa", "asharq_disc", "الشرق ديسكفري", "https://svs.itworkscdn.net/asharqdiscoverylive/asharqd.smil/playlist_dvr.m3u8", "https://i.imgur.com/Czxi7yk.png", "وثائقية", 13),

        // Morocco (ma) — Local Moroccan channels + Movies & Series pack
        tv(
            "ma", "2m", "دوزيم المغربية",
            "https://r.eu.cdn-redge.media/livehls/oeu/mt/live/2m_monde/live.livx/playlist.m3u8",
            "https://i.imgur.com/MvpntzA.png", "عامة", 0,
            alternates = listOf(
                StreamSource("https://d2qh3gh0k5vp3v.cloudfront.net/v1/master/3722c60a815c199d9c0ef36c5b73da68a62b09d1/cc-n6pess5lwbghr/2M_ES.m3u8"),
                StreamSource(
                    "https://cdn-globecast.akamaized.net/live/eds/2m_monde/hls_video_ts_tuhawxpiemz257adfc/2m_monde.m3u8",
                    userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:134.0) Gecko/20100101 Firefox/134.0",
                    referrer = "http://www.radio2m.ma/"
                ),
                StreamSource("http://185.9.2.18/chid_218/index.m3u8")
            )
        ),
        tv("ma", "mbc5_series", "إم بي سي ٥ — مسلسلات مغربية", MBC5_URL, MBC5_LOGO, "مسلسلات", 1),
        tv("ma", "medi1_ar", "ميدي ١ تي في", "https://cdn.live.easybroadcast.io/abr_corp/83_medi1tv-arabic_g90v4ec/playlist.m3u8", "https://i.imgur.com/3YsZPY6.jpeg", "أخبار", 2),
        tv("ma", "medi1_ma", "ميدي ١ المغرب", "https://cdn.live.easybroadcast.io/abr_corp/83_medi1tv-maghreb_jnbspmg/playlist.m3u8", "https://i.imgur.com/F5OFQsp.jpeg", "أخبار", 3),
        tv("ma", "medi1_af", "ميدي ١ أفريقيا", "https://cdn.live.easybroadcast.io/abr_corp/83_medi1tv-afrique_tm7tu45/playlist.m3u8", "https://i.imgur.com/a20DHnj.png", "أخبار", 4),
        tv("ma", "chada", "شدى تي في", "https://edge13.vedge.infomaniak.com/livecast/ik:chadatv/manifest.m3u8", "https://freebox.cdn.scw.iliad.fr/medium_Logo_chada_tv_2ee1412d38.png", "ترفيه", 5),
        tv("ma", "arryadia", "الرياضية المغربية", "http://149.100.11.252:8000/play/a065/index.m3u8", "https://i.imgur.com/XjzK3gZ.png", "رياضة", 6),
        tv("ma", "story", "ستوري", STORY_URL, STORY_LOGO, "ثقافة", 7),
        tv("ma", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 8),
        tv("ma", "mbc_plus_drama", "إم بي سي بلس دراما", MBC_PLUS_DRAMA_URL, MBC_PLUS_DRAMA_LOGO, "مسلسلات", 9),
        tv("ma", "mbc_masr_drama", "إم بي سي مصر دراما", MBC_MASR_DRAMA_URL, MBC_MASR_DRAMA_LOGO, "مسلسلات", 10),
        tv("ma", "mbc4", "إم بي سي ٤", MBC4_URL, MBC4_LOGO, "مسلسلات", 11),
        tv("ma", "rotana_drama", "روتانا دراما", ROTANA_DRAMA_URL, ROTANA_DRAMA_LOGO, "مسلسلات", 12, referrer = "https://rotana.net/"),
        tv("ma", "bab", "باب الحارة — مسلسلات", BAB_URL, BAB_LOGO, "مسلسلات", 13),
        tv("ma", "maraya", "مرايا — مسلسلات", MARAYA_URL, MARAYA_LOGO, "مسلسلات", 14),
        tv("ma", "zee_alwan", "زي ألوان — مسلسلات", ZEE_ALWAN_URL, ZEE_ALWAN_LOGO, "مسلسلات", 15),
        tv("ma", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 16),
        tv("ma", "rotana_cinema", "روتانا سينما", ROTANA_CINEMA_URL, ROTANA_CINEMA_LOGO, "أفلام", 17),
        tv("ma", "rotana_classic", "روتانا كلاسيك", ROTANA_CLASSIC_URL, ROTANA_CLASSIC_LOGO, "أفلام", 18),
        tv("ma", "action", "أفلام أكشن", ACTION_URL, ACTION_LOGO, "أفلام", 19),
        tv("ma", "thriller", "أفلام إثارة", THRILLER_URL, THRILLER_LOGO, "أفلام", 20),
        tv("ma", "mbc2", "إم بي سي ٢ — أفلام", "http://185.9.2.18/chid_375/index.m3u8", "https://i.imgur.com/n9mSHuP.png", "أفلام", 21),

        // UAE (ae)
        tv("ae", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("ae", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("ae", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 2),
        tv("ae", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),
        tv("ae", "rotana_cinema", "روتانا سينما", ROTANA_CINEMA_URL, ROTANA_CINEMA_LOGO, "أفلام", 4),

        // Qatar (qa)
        tv("qa", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("qa", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("qa", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 2),
        tv("qa", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),

        // Bahrain (bh)
        tv("bh", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("bh", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("bh", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 2),
        tv("bh", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),

        // Oman (om)
        tv("om", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("om", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("om", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 2),
        tv("om", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),

        // Kuwait (kw)
        tv("kw", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("kw", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("kw", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 2),
        tv("kw", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),
        tv("kw", "rotana_cinema", "روتانا سينما", ROTANA_CINEMA_URL, ROTANA_CINEMA_LOGO, "أفلام", 4),
        tv("kw", "bab", "باب الحارة — مسلسلات", BAB_URL, BAB_LOGO, "مسلسلات", 5),

        // Yemen (ye)
        tv("ye", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 0),
        tv("ye", "asharq", "الشرق للأخبار", ASHARQ_URL, ASHARQ_LOGO, "أخبار", 1),
        tv("ye", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 2),
        tv("ye", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 3),

        // Algeria (dz)
        tv("dz", "story", "ستوري", STORY_URL, STORY_LOGO, "ثقافة", 0),
        tv("dz", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 1),
        tv("dz", "mbc5", "إم بي سي ٥", MBC5_URL, MBC5_LOGO, "مسلسلات", 2),
        tv("dz", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),
        tv("dz", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 4),

        // Tunisia (tn)
        tv("tn", "story", "ستوري", STORY_URL, STORY_LOGO, "ثقافة", 0),
        tv("tn", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 1),
        tv("tn", "mbc5", "إم بي سي ٥", MBC5_URL, MBC5_LOGO, "مسلسلات", 2),
        tv("tn", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 3),
        tv("tn", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 4),

        // Egypt (eg)
        tv("eg", "mbc_masr_drama", "إم بي سي مصر دراما", MBC_MASR_DRAMA_URL, MBC_MASR_DRAMA_LOGO, "مسلسلات", 0),
        tv("eg", "rotana_cinema_eg", "روتانا سينما مصر", "https://rotana.hibridcdn.net/rotananet/cinemamasr_net-7Y83PP5adWixDF93/playlist.m3u8", "https://i.imgur.com/dGlKoLW.png", "أفلام", 1, referrer = "https://rotana.net/"),
        tv("eg", "aflam", "أفلام عربية", AFLAM_URL, AFLAM_LOGO, "أفلام", 2),
        tv("eg", "hadath", "الحدث", HADATH_URL, HADATH_LOGO, "أخبار", 3),
        tv("eg", "mbc_drama", "إم بي سي دراما", MBC_DRAMA_URL, MBC_DRAMA_LOGO, "مسلسلات", 4)
    )

    fun tvChannelsForCountry(countryCode: String): List<TvChannelEntity> =
        tvChannels().filter { it.countryCode == countryCode.lowercase() }

    fun radioStations(): List<RadioStationEntity> = listOf(
        // Saudi Arabia (sa)
        radio("sa", "quran", "إذاعة القرآن الكريم السعودية", "https://n0a.radiojar.com/0tpy1h0kxtzuv", "https://aloula.faulio.com/storage/mediagallery/c9/19/small_144a972e52acb9b4a3a3151fb0b7aa84509d14b5.png", "دينية", 0),
        radio("sa", "mbcfm", "إم بي سي إف إم", "https://radio-mbcfm.mbc.net/radio-mbcfm_1.m3u8", "https://assets-new.mbcmood.com/mbc-mood/channel/6adb0cd12bdd7.png", "ترفيه", 1),
        radio("sa", "alarabiya", "العربية إف إم", "https://fm.alarabiya.net/fm/myStream/playlist.m3u8", "", "أخبار", 2),
        radio("sa", "news5", "إذاعة الأخبار كل ٥ دقائق", "https://replaynewsar.ice.infomaniak.ch/replaynewsar-128.mp3", "https://www.publicsante.com/BIENVENU/LOGO%20REPLAY%20NEWS-AR.png", "أخبار", 3),
        radio("sa", "yasser", "إذاعة ياسر الدوسري", "https://qurango.net/radio/yasser_aldosari", "", "دينية", 4),

        // Morocco (ma)
        radio("ma", "mars", "راديو مارس", "https://radiomars.ice.infomaniak.ch/radiomars-128.mp3", "https://www.radiomars.ma/ar/wp-content/uploads/2023/10/RADIOMARS_LOGO.png", "رياضة", 0),
        radio("ma", "aswat", "إذاعة أصوات", "http://broadcast.ice.infomaniak.ch/aswat-high.mp3", "http://www.radioaswat.ma/favicon.ico", "عامة", 1),
        radio("ma", "hit", "هيت راديو", "https://hitradio-maroc.ice.infomaniak.ch/hitradio-maroc-128.mp3", "https://www.hitradio.ma/logo/small-logo-hitradio.webp", "موسيقى", 2),
        radio("ma", "mfm", "إم إف إم راديو", "https://a5.asurahosting.com:7980/radio.mp3", "https://radiolive.ma/icons/MFM.png", "عامة", 3),

        // UAE (ae)
        radio("ae", "sharjah_quran", "إذاعة القرآن الكريم الشارقة", "https://l3.itworkscdn.net/smcquranlive/quranradiolive/icecast.audio", "", "دينية", 0),
        radio("ae", "skynews", "سكاي نيوز عربية", "http://stream.skynewsarabia.com/hls/sna_720.m3u8", "http://www.skynewsarabia.com/apple-touch-icon-72x72.png", "أخبار", 1),

        // Qatar (qa)
        radio("qa", "jazeera_voice", "الجزيرة صوت", "https://live-hls-audio-web-aja.getaj.net/VOICE-AJA/01.m3u8", "https://www.aljazeera.net/favicon.ico", "أخبار", 0),
        radio("qa", "alaraby", "العربي راديو", "https://l3.itworkscdn.net/alarabyradiolive/alarabyradio_audio/icecast.audio", "", "أخبار", 1),
        radio("qa", "awwab", "إذاعة أوّاب للقرآن الكريم", "https://awwabradio.com/doha", "https://awwabradio.com/icon-512.png", "دينية", 2),

        // Bahrain (bh)
        radio("bh", "bh933", "إذاعة البحرين ٩٣.٣", "https://5c7b683162943.streamlock.net/live/ngrp:radio-93-3_all/playlist.m3u8", "https://www.mia.gov.bh/wp-content/uploads/2023/02/cropped-Royal-Emblem-192x192.png", "عامة", 0),
        radio("bh", "bh1061", "البحرين ١٠٦.١ إف إم", "https://5c7b683162943.streamlock.net/live/ngrp:radio-106-1_all/playlist.m3u8", "", "ترفيه", 1),

        // Oman (om)
        radio("om", "om_quran", "إذاعة القرآن الكريم عُمان", "https://partwota.cdn.mgmlcdn.com/quranrdoorg/quranrdo.stream_aac/chunklist.m3u8", "", "دينية", 0),
        radio("om", "hala", "هلا إف إم", "https://listen-halafm.sharp-stream.com/halafmlow.mp3", "", "ترفيه", 1),
        radio("om", "muscat", "مسقط إف إم", "https://stream.aiir.com/r9fyk1khuywtv", "", "عامة", 2),

        // Kuwait (kw)
        radio("kw", "kw_quran", "إذاعة القرآن الكريم الكويت", "https://radio.mp3islam.com/listen/quran_radio/radio.mp3", "https://mp3islam.com/favicon.ico", "دينية", 0),
        radio("kw", "kw_sudais", "إذاعة عبدالرحمن السديس", "https://radio.mp3islam.com/listen/sudais/radio.mp3", "https://mp3islam.com/favicon.ico", "دينية", 1),
        radio("kw", "kw_abdulbasit", "إذاعة عبدالباسط عبدالصمد", "https://radio.mp3islam.com/listen/abdulbasit/radio.mp3", "https://mp3islam.com/favicon.ico", "دينية", 2),

        // Yemen (ye)
        radio("ye", "sanaa", "إذاعة صنعاء", "https://dc5.serverse.com/proxy/pbmhbvxs/stream", "", "عامة", 0),
        radio("ye", "samfm", "سام إف إم", "http://edge.mixlr.com/channel/kijwr", "", "ترفيه", 1),

        // Algeria (dz)
        radio("dz", "ch1", "القناة الأولى الجزائرية", "https://webradio1.tda.dz:8001/Chaine1_64K.mp3", "https://my.radioalgerie.dz/sites/default/files/styles/d02/public/2021-10/logo-ch1-en-bleu.png", "عامة", 0),
        radio("dz", "bahdja", "البهجة الجزائر العاصمة", "https://webradio3.tda.dz:8001/ElBahdja_64K.mp3", "https://my.radioalgerie.dz/sites/default/files/styles/d02/public/2021-10/Logo-Bahdja.png", "عامة", 1),
        radio("dz", "jil", "جيل إف إم", "https://webradio1.tda.dz:8001/Jeunesse_64K.mp3", "https://my.radioalgerie.dz/sites/default/files/styles/d02/public/2021-09/jilfm.png", "ترفيه", 2),

        // Tunisia (tn)
        radio("tn", "mosaique", "موزاييك إف إم", "http://radio.mosaiquefm.net:8000/mosalive", "", "عامة", 0),
        radio("tn", "diwan", "ديوان إف إم", "https://streaming.diwanfm.net/stream", "", "ترفيه", 1),
        radio("tn", "jawhara", "جوهرة إف إم", "http://streaming2.toutech.net:8000/jawharafm", "", "ترفيه", 2),
        radio("tn", "zitouna", "إذاعة الزيتونة", "https://radio.radiotunisienne.tn/radiozaitouna", "", "دينية", 3),

        // Egypt (eg)
        radio("eg", "eg_quran", "إذاعة القرآن الكريم القاهرة", "https://n0a.radiojar.com/0tpy1h0kxtzuv", "", "دينية", 0),
        radio("eg", "omkalthom", "إذاعة أم كلثوم", "https://stream.zeno.fm/zsgrfxg71s8uv", "", "موسيقى", 1),
        radio("eg", "eg_yasser", "إذاعة ياسر الدوسري", "https://qurango.net/radio/yasser_aldosari", "", "دينية", 2)
    )
}
