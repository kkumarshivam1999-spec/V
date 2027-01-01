package com.example.data.repository

import com.example.data.model.DialectInfo
import com.example.data.model.IdiomConversionResult
import com.example.data.model.IdiomIntensity
import com.example.data.model.LanguageInfo
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult

data class TranslationRequest(
    val sourceText: String,
    val sourceLanguage: LanguageInfo,
    val sourceDialect: DialectInfo,
    val targetLanguage: LanguageInfo,
    val targetDialect: DialectInfo,
    val mode: TranslationMode,
)

data class IdiomRequest(
    val sentence: String,
    val targetLanguage: LanguageInfo,
    val targetDialect: DialectInfo,
    val intensity: IdiomIntensity,
)

interface TranslationAiRepository {
    val isLiveAiEnabled: Boolean

    suspend fun translate(request: TranslationRequest): TranslationResult

    suspend fun convertToIdioms(request: IdiomRequest): IdiomConversionResult
}
