package com.example.data.repository

import com.example.data.local.TranslationRecordDao
import com.example.data.local.TranslationRecordEntity
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: TranslationRecordDao) {
    val history: Flow<List<TranslationRecordEntity>> = dao.observeHistory()
    val favorites: Flow<List<TranslationRecordEntity>> = dao.observeFavorites()

    suspend fun saveRecord(record: TranslationRecordEntity): Long = dao.insert(record)

    suspend fun toggleFavorite(id: Long, currentlyFavorite: Boolean) {
        dao.setFavorite(id, !currentlyFavorite)
    }

    suspend fun deleteRecord(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearHistory() {
        dao.clearNonFavorites()
    }
}
