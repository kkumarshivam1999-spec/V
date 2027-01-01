package com.example.data.model

enum class LanguageRegion(val label: String) {
    SOUTH_ASIA("South Asia"),
    EAST_ASIA("East Asia"),
    SOUTHEAST_ASIA("Southeast Asia"),
    EUROPE("Europe"),
    MIDDLE_EAST_CENTRAL_ASIA("Middle East & Central Asia"),
    AFRICA("Africa"),
    AMERICAS("Americas"),
    OCEANIA("Oceania"),
    CONSTRUCTED("Constructed & Classical"),
}

data class DialectInfo(
    val code: String,
    val name: String,
    val regionNote: String = "",
)

data class LanguageInfo(
    val code: String,
    val name: String,
    val nativeName: String,
    val region: LanguageRegion,
    val dialects: List<DialectInfo>,
)

data class AlternativeTranslation(
    val rank: Int,
    val text: String,
    val tone: String,
    val nuanceNote: String,
)

data class IdiomExpression(
    val idiom: String,
    val literalMeaning: String,
    val vibe: String,
    val usageExample: String,
)

enum class TranslationMode(val label: String) {
    STANDARD("Standard"),
    IDIOM("Idiom Mode"),
}

enum class IdiomIntensity(val label: String, val description: String) {
    SUBTLE("Everyday", "Natural conversational phrases"),
    RICH("Expressive", "Classic proverbs & vivid idioms"),
    POETIC("Poetic", "Literary metaphors & timeless sayings"),
}

data class TranslationResult(
    val sourceText: String,
    val sourceLanguage: LanguageInfo,
    val sourceDialect: DialectInfo,
    val targetLanguage: LanguageInfo,
    val targetDialect: DialectInfo,
    val mode: TranslationMode,
    val primaryTranslation: String,
    val phoneticHint: String,
    val alternatives: List<AlternativeTranslation>,
    val idiomSuggestions: List<IdiomExpression>,
    val isSamplePreview: Boolean = true,
)

data class IdiomConversionResult(
    val originalSentence: String,
    val targetLanguage: LanguageInfo,
    val targetDialect: DialectInfo,
    val intensity: IdiomIntensity,
    val expressions: List<IdiomExpression>,
    val alternatives: List<AlternativeTranslation>,
    val isSamplePreview: Boolean = true,
)

// Shorthand builder for clean catalog readability
fun lang(
    code: String,
    name: String,
    nativeName: String,
    region: LanguageRegion,
    vararg dialects: String,
): LanguageInfo {
    val normalDialect = DialectInfo(
        code = "$code-normal",
        name = "Normal",
        regionNote = "Standard $name",
    )
    val regionalDialects = dialects.mapIndexed { idx, raw ->
        val parts = raw.split("|", limit = 2)
        val dName = parts[0].trim()
        val note = parts.getOrNull(1)?.trim().orEmpty()
        val slug = dName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(14)
        DialectInfo("$code-${slug.ifEmpty { idx.toString() }}", dName, note)
    }
    val dialectList = listOf(normalDialect) + regionalDialects
    return LanguageInfo(
        code = code,
        name = name,
        nativeName = nativeName,
        region = region,
        dialects = dialectList,
    )
}
