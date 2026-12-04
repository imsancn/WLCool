package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CapturedPetDao {
    @Query("SELECT * FROM captured_pets ORDER BY caughtTimestamp DESC")
    fun getAllCaptured(): Flow<List<CapturedPetEntity>>

    @Query("SELECT * FROM captured_pets WHERE isFavorite = 1 ORDER BY caughtTimestamp DESC")
    fun getFavorites(): Flow<List<CapturedPetEntity>>

    @Query("SELECT * FROM captured_pets WHERE formationSlot > 0 ORDER BY formationSlot ASC")
    fun getFormationPets(): Flow<List<CapturedPetEntity>>

    @Query("SELECT * FROM captured_pets WHERE id = :id LIMIT 1")
    suspend fun getPetById(id: Long): CapturedPetEntity?

    @Query("SELECT COUNT(*) FROM captured_pets")
    suspend fun getCapturedPetCount(): Int

    @Query("SELECT COUNT(*) FROM captured_pets WHERE spiritId = :spiritId")
    suspend fun getCountBySpiritId(spiritId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pet: CapturedPetEntity): Long

    @Update
    suspend fun update(pet: CapturedPetEntity)

    @Delete
    suspend fun delete(pet: CapturedPetEntity)

    @Query("DELETE FROM captured_pets WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("UPDATE captured_pets SET formationSlot = 0 WHERE formationSlot = :slot")
    suspend fun clearFormationSlot(slot: Int)

    @Query("UPDATE captured_pets SET formationSlot = 0 WHERE formationSlot > 0")
    suspend fun clearAllFormationSlots()

    @Query("UPDATE captured_pets SET formationSlot = :slot WHERE id = :id")
    suspend fun setFormationSlot(id: Long, slot: Int)

    @Transaction
    suspend fun assignFormationSlotAtomic(petId: Long, targetSlot: Int) {
        clearFormationSlot(targetSlot)
        setFormationSlot(petId, targetSlot)
    }

    @Transaction
    suspend fun replaceFormationLineup(petIds: List<Long>) {
        clearAllFormationSlots()
        petIds.take(5).forEachIndexed { idx, petId ->
            setFormationSlot(petId, idx + 1)
        }
    }

    /**
     * Atomically verifies that [petId] is currently on an active expedition, increments its level,
     * and clears expedition state so concurrent manual taps and background autopilot cycles
     * can never double-claim rewards.
     */
    @Transaction
    suspend fun claimFinishedExpeditionAtomic(petId: Long): CapturedPetEntity? {
        val pet = getPetById(petId) ?: return null
        if (pet.activeExpeditionQuestId == null) return null
        val newLevel = (pet.level + 1).coerceAtMost(60)
        update(
            pet.copy(
                level = newLevel,
                activeExpeditionQuestId = null,
                expeditionFinishTimestamp = 0L,
                expeditionDurationSeconds = 0L
            )
        )
        return pet
    }

    @Query("SELECT * FROM agent_doctrines ORDER BY eloRating DESC")
    fun getAllDoctrines(): Flow<List<AgentDoctrineEntity>>

    @Query("SELECT * FROM agent_doctrines WHERE spiritId = :spiritId LIMIT 1")
    suspend fun getDoctrineBySpiritId(spiritId: String): AgentDoctrineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoctrine(doctrine: AgentDoctrineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoctrines(doctrines: List<AgentDoctrineEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDoctrinesIfAbsent(doctrines: List<AgentDoctrineEntity>)

    @Query("SELECT * FROM autonomous_logs ORDER BY timestamp DESC LIMIT 60")
    fun getRecentAutonomousLogs(): Flow<List<AutonomousLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutonomousLog(log: AutonomousLogEntity)

    @Query("DELETE FROM autonomous_logs WHERE id NOT IN (SELECT id FROM autonomous_logs ORDER BY timestamp DESC LIMIT 100)")
    suspend fun pruneOldLogs()

    /**
     * Commits periodic AI evolution updates (batch doctrine upserts, optional 5-slot formation
     * replacement, and pruned autonomous log entry) in a single SQLite transaction so Room
     * emits one atomic invalidation instead of up to 8 sequential writes.
     */
    @Transaction
    suspend fun applyPeriodicEvolutionAtomic(
        updatedDoctrines: List<AgentDoctrineEntity>,
        recommendedFormationPetIds: List<Long>?,
        log: AutonomousLogEntity
    ) {
        if (updatedDoctrines.isNotEmpty()) {
            upsertDoctrines(updatedDoctrines)
        }
        if (recommendedFormationPetIds != null) {
            replaceFormationLineup(recommendedFormationPetIds)
        }
        insertAutonomousLog(log)
        pruneOldLogs()
    }
}
