package com.masar.app.domain.model

data class StreamSource(
    val url: String,
    val userAgent: String = "",
    val referrer: String = ""
)

data class TvChannel(
    val id: String,
    val countryCode: String,
    val nameArabic: String,
    val streamUrl: String,
    val logoUrl: String,
    val categoryArabic: String,
    val qualityTag: String = "",
    val alternateSources: List<StreamSource> = emptyList(),
    val userAgent: String = "",
    val referrer: String = ""
)

data class RadioStation(
    val uuid: String,
    val countryCode: String,
    val nameArabic: String,
    val streamUrl: String,
    val logoUrl: String,
    val tagsArabic: String,
    val bitrate: Int = 0
)

data class PodcastShow(
    val feedUrl: String,
    val title: String,
    val author: String,
    val description: String,
    val artworkUrl: String,
    val countryCode: String = "sa",
    val isCustom: Boolean = false
)

data class PodcastEpisode(
    val id: String,
    val showFeedUrl: String,
    val showTitle: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val artworkUrl: String,
    val durationSeconds: Long = 0L,
    val publishedAtMillis: Long = 0L,
    val localFilePath: String? = null,
    val isDownloaded: Boolean = false
)

data class FmPreset(
    val frequencyMhz: Float,
    val nameArabic: String,
    val countryCode: String,
    val fallbackSearchKeyword: String
)

enum class ThemeMode(val key: String, val labelArabic: String) {
    DARK("dark", "الوضع الليلي"),
    LIGHT("light", "الوضع النهاري"),
    AUTO("auto", "تلقائي");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class BufferProfile(val key: String, val labelArabic: String, val descArabic: String) {
    FAST_START("fast", "تشغيل فوري وسريع", "أسرع بدء ممكن للبث على الإنترنت السريع"),
    HIGH_STABILITY("stable", "ثبات عالي", "تخزين مؤقت أكبر لثبات البث على بيانات الطرق السريعة");

    companion object {
        fun fromKey(key: String?): BufferProfile =
            entries.firstOrNull { it.key == key } ?: FAST_START
    }
}

enum class VideoQuality(val label: String, val maxWidth: Int, val maxHeight: Int) {
    HD_1080P("1080p HD", 1920, 1080),
    HD_720P("720p", 1280, 720);

    companion object {
        fun fromLabel(label: String?): VideoQuality =
            entries.firstOrNull { it.label == label } ?: HD_1080P
    }
}

data class UserSettings(
    val videoQuality: VideoQuality = VideoQuality.HD_1080P,
    val fontScale: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val autoPlayEnabled: Boolean = false,
    val bufferProfile: BufferProfile = BufferProfile.FAST_START,
    val keepScreenOn: Boolean = true,
    val defaultCountryCode: String = SupportedCountries.SAUDI_ARABIA.code,
    val lastPlayedType: String = "",
    val lastPlayedId: String = "",
    val lastPlayedCountry: String = SupportedCountries.SAUDI_ARABIA.code
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String,
        val apkUrl: String?,
        val releaseNotes: String
    ) : UpdateStatus
    data class Error(val messageArabic: String) : UpdateStatus
}
