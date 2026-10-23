package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "captured_pets")
data class CapturedPetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val spiritId: String,
    val customNickname: String,
    val level: Int = 1,
    val potentialIV: Int = 85, // 0-100% celestial talent
    val caughtTimestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val formationSlot: Int = 0, // 0 = bench, 1 = 前锋, 2 = 中坚, 3 = 灵枢, 4 = 护法, 5 = 神将
    val notes: String = "",
    val expeditionFinishTimestamp: Long = 0L,
    val activeExpeditionQuestId: String? = null
)
