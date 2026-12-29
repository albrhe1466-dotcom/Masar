package com.masar.app

import com.masar.app.domain.ArabicMediaNormalizer
import com.masar.app.domain.model.SupportedCountries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicMediaNormalizerTest {

    @Test
    fun supportedCountriesContainsExact11ArabCountries() {
        val codes = SupportedCountries.all.map { it.code }
        val expected = listOf("sa", "ae", "qa", "bh", "om", "kw", "ye", "ma", "dz", "tn", "eg")
        assertEquals(expected, codes)
        assertFalse(codes.contains("il"))
    }

    @Test
    fun normalizesKnownAndUnknownChannelsWithoutEnglishLeak() {
        val latinRegex = Regex("[A-Za-z]")
        val samples = listOf(
            "Al Ekhbariya (1080p)",
            "Dubai TV International (1080p)",
            "Qatar Television (1080p)",
            "Arryadia (720p)",
            "El Watania 1 (1080i)",
            "Nile Drama (576p)",
            "Random Horizon TV (720p)"
        )
        for (raw in samples) {
            val normalized = ArabicMediaNormalizer.normalizeTvChannelName(raw)
            assertFalse("Expected no Latin chars in '$normalized' (from '$raw')", latinRegex.containsMatchIn(normalized))
            assertTrue("Expected non-blank Arabic name for '$raw'", normalized.isNotBlank())
        }
    }

    @Test
    fun normalizesCategoriesToArabic() {
        assertEquals("أخبار", ArabicMediaNormalizer.normalizeCategory("News"))
        assertEquals("رياضة", ArabicMediaNormalizer.normalizeCategory("Sports"))
        assertEquals("دينية", ArabicMediaNormalizer.normalizeCategory("Religious"))
        assertEquals("وثائقية", ArabicMediaNormalizer.normalizeCategory("Documentary"))
    }
}
