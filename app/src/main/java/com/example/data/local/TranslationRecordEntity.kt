package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "translation_records")
data class TranslationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceText: String,
    val translatedText: String,
    val sourceLangCode: String,
    val sourceLangName: String,
    val sourceDialectName: String,
    val targetLangCode: String,
    val targetLangName: String,
    val targetDialectName: String,
    val mode: String, // "STANDARD" or "IDIOM"
    val alternativesJoined: String, // "\n"-separated sample preview lines
    val isFavorite: Boolean = false,
    val isSamplePreview: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
