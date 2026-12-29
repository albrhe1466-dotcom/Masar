package com.masar.app.domain

object ArabicMediaNormalizer {

    private val excludedPatterns = listOf(
        "btl tv (netherlands)",
        "peace tv chinese",
        "cnn news 18",
        "al arabiya english",
        "bein sports english",
        "imam hussein tv2"
    )

    private val stripRegex = Regex(
        """(\(\d{3,4}[pi]\)|\[Geo-blocked]|\[Not 24/7]|\[.*?\bgeo\b.*?]|@[A-Z0-9]+|\b(?:1080p|720p|576p|540p|480p|360p|1080i|4K|UHD|FHD|HD|SD)\b)""",
        RegexOption.IGNORE_CASE
    )

    private val multiSpaceRegex = Regex("""\s+""")
    private val latinWordRegex = Regex("""[A-Za-z]+""")
    private val mojibakeMarkers = listOf("Ø", "Ù", "Ã", "Â")

    private val exactChannelMap: List<Pair<String, String>> = listOf(
        // Saudi Arabia
        "al quran al kareem tv" to "القرآن الكريم",
        "al sunnah al nabawiyah tv" to "السنة النبوية",
        "al ekhbariya" to "الإخبارية السعودية",
        "al saudiya alaan" to "السعودية الآن",
        "al saudiya" to "السعودية",
        "saudi thaqafiya tv" to "الثقافية السعودية",
        "ksa sports 1" to "الرياضية السعودية ١",
        "ksa sports 2" to "الرياضية السعودية ٢",
        "ksa sports 3" to "الرياضية السعودية ٣",
        "ksa sports 4" to "الرياضية السعودية ٤",
        "sbc" to "قناة إس بي سي",
        "asharq discovery" to "الشرق ديسكفري",
        "asharq documentary" to "الشرق الوثائقية",
        "asharq news" to "الشرق للأخبار",
        "asharq radio" to "إذاعة الشرق",
        "al hadath" to "الحدث",
        "al arabiya" to "العربية",
        "al resalah" to "الرسالة",
        "rotana cinema ksa" to "روتانا سينما",
        "rotana cinema egypt" to "روتانا سينما مصر",
        "rotana cinema" to "روتانا سينما",
        "rotana classic" to "روتانا كلاسيك",
        "rotana comedy" to "روتانا كوميدي",
        "rotana drama" to "روتانا دراما",
        "rotana khalijia" to "روتانا خليجية",
        "rotana music" to "روتانا موسيقى",
        "rotana clip" to "روتانا كليب",
        "rotana fm ksa" to "روتانا إف إم",
        "rotana fm" to "روتانا إف إم",
        "makkah tv" to "قناة مكة",
        "iqraa quran" to "اقرأ للقرآن",
        "iqraa arabic" to "قناة اقرأ",
        "iqraa africa" to "اقرأ الدولية",
        "thikrayat tv" to "قناة ذكريات",
        "atfal & mawaheb" to "أطفال ومواهب",
        "alwesam tv" to "الوسام",
        "bab al hara" to "باب الحارة",
        "big time plus" to "بيج تايم بلس",
        "al alam al yawm" to "العالم اليوم",
        "holy quran radio" to "إذاعة القرآن الكريم",
        "saudia radio" to "إذاعة السعودية",
        "al riyadh radio" to "إذاعة الرياض",
        "jeddah radio" to "إذاعة جدة",
        "alkhuzama radio" to "إذاعة خزامى",
        "nidae alislam radio" to "نداء الإسلام",
        "panorama fm" to "بانوراما إف إم",
        "mbc mood" to "إم بي سي مود",
        "mbc loud" to "إم بي سي لاود",
        "mbc fm" to "إم بي سي إف إم",
        "mbc masr drama" to "إم بي سي مصر دراما",
        "mbc masr 2" to "إم بي سي مصر ٢",
        "mbc masr" to "إم بي سي مصر",
        "mbc 1 egypt" to "إم بي سي ١ مصر",
        "mbc 5" to "إم بي سي ٥",
        "mbc 1" to "إم بي سي ١",
        "mbc persia" to "إم بي سي الدولية",
        "abdulmajeed abdullah" to "عبدالمجيد عبدالله",
        "mohammed abdo" to "محمد عبده",
        "majid al mohandis" to "ماجد المهندس",
        "rashid almajed" to "راشد الماجد",
        "rabeh saqer" to "رابح صقر",
        "fairuz" to "فيروز",
        "tarab" to "طرب",
        "aflam" to "أفلام",
        "movies action" to "أفلام أكشن",
        "movies thriller" to "أفلام إثارة",
        "maraya" to "مرايا",
        "lbc" to "إل بي سي",
        "3.16 channel" to "القناة ٣.١٦",
        "dr pal" to "دكتور بال",
        // UAE
        "dubai tv international" to "تلفزيون دبي",
        "dubai tv" to "تلفزيون دبي",
        "sharjah radio quran" to "إذاعة القرآن الكريم الشارقة",
        "sharjah sports" to "الشارقة الرياضية",
        "sharjah radio" to "إذاعة الشارقة",
        "sharjah 2" to "الشارقة ٢",
        "sharjah tv" to "تلفزيون الشارقة",
        "ajman tv" to "تلفزيون عجمان",
        "fujairah tv" to "تلفزيون الفجيرة",
        "al sharqiya min kabla" to "الشرقية من كلباء",
        "al wousta tv" to "الوسطى من الذيد",
        "al mashhad" to "المشهد",
        "al shallal tv" to "الشلال",
        "al yaum tv" to "اليوم",
        "cnbc arabiya" to "سي إن بي سي عربية",
        "pulse95 radio" to "بالس ٩٥",
        "watar radio" to "إذاعة وتر",
        "ntv uae" to "إن تي في الإمارات",
        "nour tv" to "قناة نور",
        "m6 international" to "إم ٦ الدولية",
        // Qatar
        "qatar tv the holy quran" to "القرآن الكريم قطر",
        "qatar television 2" to "تلفزيون قطر ٢",
        "qatar television" to "تلفزيون قطر",
        "al jazeera documentary" to "الجزيرة الوثائقية",
        "al jazeera" to "الجزيرة",
        "al rayyan old tv" to "الريان القديم",
        "al rayyan tv" to "قناة الريان",
        "al maaref tv" to "المعارف",
        "libya al ahrar tv" to "ليبيا الأحرار",
        "qbc" to "كيو بي سي",
        // Bahrain
        "bahrain sports 1" to "البحرين الرياضية ١",
        "bahrain sports 2" to "البحرين الرياضية ٢",
        "bahrain quran" to "البحرين للقرآن",
        "bahrain tv" to "تلفزيون البحرين",
        // Oman
        "oman sports tv" to "عُمان الرياضية",
        "oman tv cultural" to "عُمان الثقافية",
        "oman tv mubashir" to "عُمان مباشر",
        "oman tv" to "تلفزيون عُمان",
        "alistiqama tv" to "الاستقامة",
        // Kuwait
        "ktv sport plus" to "الكويت الرياضية بلس",
        "ktv sport" to "الكويت الرياضية",
        "ktv news" to "أخبار الكويت",
        "ktv al qurain" to "القرين",
        "ktv ethraa" to "إثراء",
        "ktv arabe" to "العربي الكويتية",
        "ktv 1" to "تلفزيون الكويت ١",
        "ktv 2" to "تلفزيون الكويت ٢",
        "marina tv" to "مارينا تي في",
        "ch4teen documentary" to "الوثائقية ١٤",
        "ritmu tv" to "ريتمو",
        // Yemen
        "yemen today tv" to "اليمن اليوم",
        "al masirah mubacher" to "المسيرة مباشر",
        "al masirah" to "المسيرة",
        "al-sahat tv" to "الساحات",
        // Morocco
        "2m monde +1" to "دوزيم العالمية +١",
        "2m monde" to "دوزيم العالمية",
        "2m" to "دوزيم المغربية",
        "al maghribia" to "المغربية",
        "arryadia" to "الرياضية المغربية",
        "chada tv" to "شدى تي في",
        "medi1tv afrique" to "ميدي ١ تي في أفريقيا",
        "medi1tv maghreb" to "ميدي ١ تي في المغرب",
        "medi1tv arabic" to "ميدي ١ تي في",
        "storychannel tv" to "ستوري",
        // Algeria
        "al24 news" to "الجزائر الدولية ٢٤",
        "amou yazid tv" to "عمو يزيد",
        "el-heddaf tv" to "الهداف",
        "elwatania tv" to "الوطنية الجزائرية",
        "qudsuna tv" to "قدسنا",
        "cna (algeria)" to "سي إن إيه الجزائر",
        "tv2 (algeria)" to "الجزائرية الثانية",
        // Tunisia
        "el watania 1" to "الوطنية ١ التونسية",
        "el watania 2" to "الوطنية ٢ التونسية",
        "mosaique fm" to "موزاييك إف إم",
        // Egypt
        "al masriyah" to "المصرية",
        "nile drama" to "نايل دراما",
        "al ghad tv" to "الغد",
        "alfath sonnah tv" to "الفتح للسنة",
        "el radio 9090 fm" to "الراديو ٩٠٩٠",
        "nogoumfmtv" to "نجوم إف إم",
        "nogoum fm" to "نجوم إف إم",
        "mazzika" to "مزيكا",
        "mix hollywood" to "ميكس هوليوود",
        "mekameleen tv" to "مكملين",
        "watan tv" to "وطن",
        "huda tv" to "قناة هدى",
        "aghapy tv" to "أغابي",
        "coptic tv" to "سي تي في",
        "koogi tv" to "كوجي",
        "atvsat" to "إيه تي في سات",
        "elbeshara gtv" to "البشارة",
        // Popular Radio stations across GCC & North Africa
        "saudi quran" to "إذاعة القرآن الكريم السعودية",
        "sba riyadh radio" to "إذاعة الرياض",
        "alif alif" to "ألف ألف إف إم",
        "mix fm" to "ميكس إف إم",
        "ufm" to "يو إف إم",
        "al arabiya 99" to "العربية ٩٩ إف إم",
        "al arabiya fm" to "العربية إف إم",
        "virgin radio" to "فيرجن راديو",
        "noor dubai" to "نور دبي",
        "emirates fm" to "إمارات إف إم",
        "abu dhabi fm" to "أبوظبي إف إم",
        "quran kareem" to "إذاعة القرآن الكريم",
        "holy quran" to "إذاعة القرآن الكريم",
        "sout al khaleej" to "صوت الخليج",
        "qatar radio" to "إذاعة قطر",
        "al wisal" to "الوصال",
        "hala fm" to "هلا إف إم",
        "marina fm" to "مارينا إف إم",
        "kuwait radio" to "إذاعة الكويت",
        "bahrain radio" to "إذاعة البحرين",
        "hit radio" to "هيت راديو",
        "medi 1" to "ميدي ١ راديو",
        "radio aswat" to "إذاعة أصوات",
        "aswat" to "إذاعة أصوات",
        "chada fm" to "شدى إف إم",
        "mfm" to "إم إف إم",
        "jawhara fm" to "جوهرة إف إم",
        "express fm" to "إكسبريس إف إم",
        "shems fm" to "شمس إف إم",
        "ifm" to "آي إف إم",
        "diwan fm" to "ديوان إف إم",
        "jil fm" to "جيل إف إم",
        "radio algerie" to "الإذاعة الجزائرية",
        "chaine 1" to "القناة الأولى الجزائرية",
        "chaine 2" to "القناة الثانية الجزائرية",
        "chaine 3" to "القناة الثالثة الجزائرية",
        "nile fm" to "نايل إف إم",
        "mega fm" to "ميجا إف إم",
        "nagham fm" to "نغم إف إم",
        "sha3by fm" to "شعبي إف إم",
        "radio masr" to "راديو مصر",
        "on sport fm" to "أون سبورت إف إم",
        "sawa" to "راديو سوا",
        "monte carlo" to "مونت كارلو الدولية",
        "bbc arabic" to "بي بي سي عربي",
        "france 24" to "فرانس ٢٤ عربي",
        "sky news arabia" to "سكاي نيوز عربية",
        "replay news" to "أخبار كل ٥ دقائق"
    )

    private val wordMap: Map<String, String> = mapOf(
        "radio" to "إذاعة",
        "fm" to "إف إم",
        "am" to "إيه إم",
        "tv" to "تي في",
        "channel" to "قناة",
        "news" to "أخبار",
        "sport" to "رياضة",
        "sports" to "رياضة",
        "quran" to "القرآن",
        "holy" to "الكريم",
        "islamic" to "إسلامية",
        "islam" to "الإسلام",
        "music" to "موسيقى",
        "classic" to "كلاسيك",
        "drama" to "دراما",
        "cinema" to "سينما",
        "movies" to "أفلام",
        "movie" to "فيلم",
        "kids" to "أطفال",
        "documentary" to "وثائقية",
        "cultural" to "ثقافية",
        "culture" to "ثقافة",
        "live" to "مباشر",
        "plus" to "بلس",
        "arab" to "العرب",
        "arabic" to "العربية",
        "al" to "ال",
        "el" to "ال",
        "saudi" to "السعودية",
        "saudia" to "السعودية",
        "riyadh" to "الرياض",
        "jeddah" to "جدة",
        "makkah" to "مكة",
        "madinah" to "المدينة",
        "dubai" to "دبي",
        "sharjah" to "الشارقة",
        "uae" to "الإمارات",
        "emirates" to "الإمارات",
        "qatar" to "قطر",
        "doha" to "الدوحة",
        "bahrain" to "البحرين",
        "manama" to "المنامة",
        "oman" to "عُمان",
        "muscat" to "مسقط",
        "kuwait" to "الكويت",
        "yemen" to "اليمن",
        "sanaa" to "صنعاء",
        "aden" to "عدن",
        "morocco" to "المغرب",
        "maroc" to "المغرب",
        "rabat" to "الرباط",
        "casablanca" to "الدار البيضاء",
        "algeria" to "الجزائر",
        "alger" to "الجزائر",
        "algerie" to "الجزائر",
        "tunisia" to "تونس",
        "tunis" to "تونس",
        "tunisie" to "تونس",
        "egypt" to "مصر",
        "masr" to "مصر",
        "cairo" to "القاهرة",
        "alex" to "الإسكندرية",
        "international" to "الدولية",
        "world" to "العالمية",
        "national" to "الوطنية",
        "one" to "١",
        "two" to "٢",
        "three" to "٣",
        "four" to "٤",
        "mix" to "ميكس",
        "hit" to "هيت",
        "gold" to "جولد",
        "star" to "ستار",
        "sky" to "سكاي",
        "pop" to "بوب",
        "jazz" to "جاز",
        "love" to "حب",
        "city" to "سيتي",
        "mood" to "مود",
        "voice" to "صوت",
        "sout" to "صوت",
        "noor" to "نور",
        "nour" to "نور",
        "salam" to "سلام",
        "hayat" to "الحياة",
        "zaman" to "زمان",
        "majlis" to "المجلس",
        "gulf" to "الخليج",
        "khaleej" to "الخليج",
        "orient" to "الشرق",
        "shams" to "شمس",
        "qamar" to "قمر"
    )

    fun shouldExcludeChannel(rawName: String): Boolean {
        val lower = rawName.lowercase()
        return excludedPatterns.any { lower.contains(it) }
    }

    fun normalizeTvChannelName(rawName: String): String {
        val fixed = fixMojibake(rawName)
        val cleaned = stripNoise(fixed)
        if (cleaned.isBlank()) return "قناة عربية"

        // If already mostly Arabic and no stray Latin words
        if (containsArabic(cleaned) && !latinWordRegex.containsMatchIn(cleaned)) {
            return cleaned
        }

        val lower = cleaned.lowercase()
        for ((pattern, arabic) in exactChannelMap) {
            if (lower.contains(pattern)) {
                return arabic
            }
        }

        // Fallback: keep Arabic parts if present, transliterate remaining Latin words
        val replaced = replaceLatinWordsWithArabic(cleaned)
        return if (replaced.isNotBlank()) replaced else "قناة عربية"
    }

    fun normalizeRadioStationName(rawName: String): String {
        val fixed = fixMojibake(rawName)
        val cleaned = stripNoise(fixed)
            .replace(Regex("""[|•\-–_]+"""), " ")
            .replace(multiSpaceRegex, " ")
            .trim()
        if (cleaned.isBlank()) return "إذاعة عربية"

        val lower = cleaned.lowercase()
        for ((pattern, arabic) in exactChannelMap) {
            if (lower.contains(pattern)) {
                return arabic
            }
        }

        if (containsArabic(cleaned) && !latinWordRegex.containsMatchIn(cleaned)) {
            return cleaned.take(44)
        }

        // Prefer Arabic segment if both Arabic and English exist (e.g. "إذاعة الأخبار REPLAY NEWS")
        val arabicSegment = cleaned
            .replace(latinWordRegex, " ")
            .replace(Regex("""[^\p{InArabic}\d\s.،]"""), " ")
            .replace(multiSpaceRegex, " ")
            .trim()
        if (arabicSegment.length >= 4 && containsArabic(arabicSegment)) {
            return arabicSegment.take(44)
        }

        val replaced = replaceLatinWordsWithArabic(cleaned)
        return replaced.ifBlank { "إذاعة عربية" }.take(44)
    }

    fun normalizeCategory(rawGroup: String?): String {
        if (rawGroup.isNullOrBlank()) return "عامة"
        val lower = rawGroup.lowercase()
        return when {
            lower.contains("news") || lower.contains("أخبار") || lower.contains("اخبار") -> "أخبار"
            lower.contains("sport") || lower.contains("رياض") -> "رياضة"
            lower.contains("movie") || lower.contains("cinema") || lower.contains("film") || lower.contains("أفلام") -> "أفلام"
            lower.contains("drama") || lower.contains("series") || lower.contains("دراما") -> "دراما"
            lower.contains("relig") || lower.contains("quran") || lower.contains("islam") || lower.contains("قرآن") || lower.contains("دين") -> "دينية"
            lower.contains("doc") || lower.contains("وثائق") -> "وثائقية"
            lower.contains("music") || lower.contains("tarab") || lower.contains("موسيق") -> "موسيقى"
            lower.contains("kid") || lower.contains("anim") || lower.contains("child") || lower.contains("أطفال") -> "أطفال"
            lower.contains("cultur") || lower.contains("educ") || lower.contains("ثقاف") -> "ثقافة"
            lower.contains("business") || lower.contains("econ") || lower.contains("اقتصاد") -> "اقتصاد"
            lower.contains("entertain") || lower.contains("comedy") || lower.contains("ترفيه") -> "ترفيه"
            lower.contains("general") || lower.contains("public") || lower.contains("عام") -> "عامة"
            else -> "بث مباشر"
        }
    }

    fun normalizePodcastLabel(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return fixMojibake(raw)
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    fun extractQualityTag(rawName: String): String {
        val lower = rawName.lowercase()
        return when {
            lower.contains("1080") || lower.contains("fhd") -> "جودة عالية"
            lower.contains("720") || lower.contains("hd") -> "عالية"
            else -> ""
        }
    }

    private fun stripNoise(text: String): String =
        text.replace(stripRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim(' ', '-', '|', '_', '•')

    private fun containsArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }

    private fun replaceLatinWordsWithArabic(input: String): String {
        val converted = latinWordRegex.replace(input) { match ->
            val word = match.value.lowercase()
            wordMap[word] ?: transliterateToArabic(word)
        }
        return converted
            .replace(Regex("""[()\[\]{}]"""), " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun transliterateToArabic(word: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < word.length) {
            val pair = if (i + 1 < word.length) word.substring(i, i + 2) else ""
            when (pair) {
                "sh" -> { sb.append('ش'); i += 2; continue }
                "ch" -> { sb.append('ش'); i += 2; continue }
                "th" -> { sb.append('ث'); i += 2; continue }
                "kh" -> { sb.append('خ'); i += 2; continue }
                "gh" -> { sb.append('غ'); i += 2; continue }
                "ph" -> { sb.append('ف'); i += 2; continue }
                "oo" -> { sb.append('و'); i += 2; continue }
                "ee" -> { sb.append('ي'); i += 2; continue }
            }
            val mapped = when (word[i]) {
                'a' -> "ا"
                'b' -> "ب"
                'c' -> "ك"
                'd' -> "د"
                'e' -> "ي"
                'f' -> "ف"
                'g' -> "ج"
                'h' -> "ه"
                'i' -> "ي"
                'j' -> "ج"
                'k' -> "ك"
                'l' -> "ل"
                'm' -> "م"
                'n' -> "ن"
                'o' -> "و"
                'p' -> "ب"
                'q' -> "ق"
                'r' -> "ر"
                's' -> "س"
                't' -> "ت"
                'u' -> "و"
                'v' -> "ف"
                'w' -> "و"
                'x' -> "كس"
                'y' -> "ي"
                'z' -> "ز"
                else -> ""
            }
            sb.append(mapped)
            i++
        }
        return sb.toString()
    }

    private fun fixMojibake(text: String): String {
        if (mojibakeMarkers.none { text.contains(it) }) return text
        return try {
            val repaired = String(text.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8)
            if (containsArabic(repaired)) repaired else text
        } catch (_: Exception) {
            text
        }
    }
}
