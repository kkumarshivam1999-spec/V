package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationRecordDao {
    @Query("SELECT * FROM translation_records ORDER BY createdAt DESC LIMIT 100")
    fun observeHistory(): Flow<List<TranslationRecordEntity>>

    @Query("SELECT * FROM translation_records WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<TranslationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: TranslationRecordEntity): Long

    @Query("UPDATE translation_records SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM translation_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translation_records WHERE isFavorite = 0")
    suspend fun clearNonFavorites()
}
