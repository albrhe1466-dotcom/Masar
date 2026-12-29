package com.masar.app.domain.model

import androidx.annotation.DrawableRes
import com.masar.app.R

data class Country(
    val code: String,
    val isoUpper: String,
    val arabicName: String,
    val shortArabicName: String,
    val regionArabic: String,
    @DrawableRes val flagResId: Int
)

object SupportedCountries {
    val SAUDI_ARABIA = Country(
        code = "sa",
        isoUpper = "SA",
        arabicName = "المملكة العربية السعودية",
        shortArabicName = "السعودية",
        regionArabic = "الخليج العربي",
        flagResId = R.drawable.flag_sa
    )
    val UAE = Country(
        code = "ae",
        isoUpper = "AE",
        arabicName = "الإمارات العربية المتحدة",
        shortArabicName = "الإمارات",
        regionArabic = "الخليج العربي",
        flagResId = R.drawable.flag_ae
    )
    val QATAR = Country(
        code = "qa",
        isoUpper = "QA",
        arabicName = "قطر",
        shortArabicName = "قطر",
        regionArabic = "الخليج العربي",
        flagResId = R.drawable.flag_qa
    )
    val BAHRAIN = Country(
        code = "bh",
        isoUpper = "BH",
        arabicName = "البحرين",
        shortArabicName = "البحرين",
        regionArabic = "الخليج العربي",
        flagResId = R.drawable.flag_bh
    )
    val OMAN = Country(
        code = "om",
        isoUpper = "OM",
        arabicName = "عُمان",
        shortArabicName = "عُمان",
        regionArabic = "الخليج العربي",
        flagResId = R.drawable.flag_om
    )
    val KUWAIT = Country(
        code = "kw",
        isoUpper = "KW",
        arabicName = "الكويت",
        shortArabicName = "الكويت",
        regionArabic = "الخليج العربي",
        flagResId = R.drawable.flag_kw
    )
    val YEMEN = Country(
        code = "ye",
        isoUpper = "YE",
        arabicName = "اليمن",
        shortArabicName = "اليمن",
        regionArabic = "الخليج العربي واليمن",
        flagResId = R.drawable.flag_ye
    )
    val MOROCCO = Country(
        code = "ma",
        isoUpper = "MA",
        arabicName = "المغرب",
        shortArabicName = "المغرب",
        regionArabic = "شمال أفريقيا",
        flagResId = R.drawable.flag_ma
    )
    val ALGERIA = Country(
        code = "dz",
        isoUpper = "DZ",
        arabicName = "الجزائر",
        shortArabicName = "الجزائر",
        regionArabic = "شمال أفريقيا",
        flagResId = R.drawable.flag_dz
    )
    val TUNISIA = Country(
        code = "tn",
        isoUpper = "TN",
        arabicName = "تونس",
        shortArabicName = "تونس",
        regionArabic = "شمال أفريقيا",
        flagResId = R.drawable.flag_tn
    )
    val EGYPT = Country(
        code = "eg",
        isoUpper = "EG",
        arabicName = "مصر",
        shortArabicName = "مصر",
        regionArabic = "شمال أفريقيا",
        flagResId = R.drawable.flag_eg
    )

    val all: List<Country> = listOf(
        SAUDI_ARABIA,
        UAE,
        QATAR,
        BAHRAIN,
        OMAN,
        KUWAIT,
        YEMEN,
        MOROCCO,
        ALGERIA,
        TUNISIA,
        EGYPT
    )

    private val byCode = all.associateBy { it.code.lowercase() }

    fun fromCode(code: String?): Country {
        if (code.isNullOrBlank()) return SAUDI_ARABIA
        return byCode[code.lowercase()] ?: SAUDI_ARABIA
    }
}
