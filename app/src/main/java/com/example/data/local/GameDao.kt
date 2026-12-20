package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM cached_games ORDER BY availabilityId ASC, endTimestampMs ASC, originalPriceUsd DESC")
    fun observeCachedGames(): Flow<List<CachedGameEntity>>

    @Query("SELECT id FROM cached_games")
    suspend fun getCachedGameIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGames(games: List<CachedGameEntity>)

    @Query("DELETE FROM cached_games WHERE id NOT IN (:keepIds)")
    suspend fun deleteStaleGames(keepIds: List<String>)

    @Query("DELETE FROM cached_games WHERE id = :id")
    suspend fun deleteCachedGame(id: String)

    @Query("DELETE FROM cached_games")
    suspend fun clearAllCachedGames()

    @Query("SELECT * FROM claim_history ORDER BY recordedAtMs DESC")
    fun observeClaimHistory(): Flow<List<ClaimHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClaimRecord(record: ClaimHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun upsertClaimRecordsIgnore(records: List<ClaimHistoryEntity>)

    @Query("DELETE FROM claim_history WHERE id = :id")
    suspend fun deleteClaimRecord(id: String)

    @Query("DELETE FROM claim_history")
    suspend fun clearClaimHistory()
}
