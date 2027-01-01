package com.example.data.catalog

import com.example.data.model.LanguageInfo
import com.example.data.model.LanguageRegion

object LanguageCatalog {
    val allLanguages: List<LanguageInfo> =
        (coreLanguages + worldLanguages + globalLanguages)
            .distinctBy { it.code }

    val totalLanguages: Int get() = allLanguages.size
    val totalDialects: Int get() = allLanguages.sumOf { it.dialects.size }

    val defaultSource: LanguageInfo by lazy {
        findByCode("en") ?: allLanguages.first()
    }

    val defaultTarget: LanguageInfo by lazy {
        findByCode("hi") ?: allLanguages.getOrElse(1) { allLanguages.first() }
    }

    val featuredCodes: List<String> = listOf(
        "en", "hi", "es", "fr", "ar", "zh", "bn", "ja", "ko", "ta", "pa", "bho", "ur", "de", "pt", "ru",
    )

    val featuredLanguages: List<LanguageInfo> by lazy {
        featuredCodes.mapNotNull { findByCode(it) }
    }

    fun findByCode(code: String): LanguageInfo? =
        allLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }

    fun search(query: String, region: LanguageRegion? = null): List<LanguageInfo> {
        val clean = query.trim().lowercase()
        val scoped = if (region == null) allLanguages else allLanguages.filter { it.region == region }
        if (clean.isEmpty()) return scoped
        return scoped.filter { lang ->
            lang.name.lowercase().contains(clean) ||
                lang.nativeName.lowercase().contains(clean) ||
                lang.code.lowercase().contains(clean) ||
                lang.region.label.lowercase().contains(clean) ||
                lang.dialects.any { d ->
                    d.name.lowercase().contains(clean) ||
                        d.regionNote.lowercase().contains(clean)
                }
        }
    }
}
