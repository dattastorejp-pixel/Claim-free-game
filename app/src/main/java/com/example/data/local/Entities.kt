package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_games")
data class CachedGameEntity(
    @PrimaryKey val id: String,
    val title: String,
    val storeId: String,
    val description: String,
    val instructions: String,
    val imageUrl: String,
    val claimUrl: String,
    val originalPriceText: String,
    val originalPriceUsd: Double,
    val startTimestampMs: Long?,
    val endTimestampMs: Long?,
    val platformsLabel: String,
    val categoryId: String,
    val availabilityId: String,
    val source: String,
    val steamRatingPercent: Int = -1,
    val steamRatingText: String = "",
    val steamRatingCount: Int = 0,
    val metacriticScore: Int = -1,
    val tagsCsv: String = "",
    val fetchedAtMs: Long
)

@Entity(tableName = "claim_history")
data class ClaimHistoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val storeId: String,
    val originalPriceText: String,
    val originalPriceUsd: Double,
    val claimUrl: String,
    val imageUrl: String,
    val statusId: String,
    val recordedAtMs: Long,
    val monthKey: String
)
