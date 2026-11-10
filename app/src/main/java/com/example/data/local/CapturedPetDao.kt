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

    @Query("SELECT COUNT(*) FROM captured_pets WHERE spiritId = :spiritId")
    suspend fun getCountBySpiritId(spiritId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pet: CapturedPetEntity): Long

    @Update
    suspend fun update(pet: CapturedPetEntity)

    @Delete
    suspend fun delete(pet: CapturedPetEntity)

    @Query("DELETE FROM captured_pets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE captured_pets SET formationSlot = 0 WHERE formationSlot = :slot")
    suspend fun clearFormationSlot(slot: Int)

    @Query("UPDATE captured_pets SET formationSlot = :slot WHERE id = :id")
    suspend fun setFormationSlot(id: Long, slot: Int)

    @Query("SELECT * FROM agent_doctrines ORDER BY eloRating DESC")
    fun getAllDoctrines(): Flow<List<AgentDoctrineEntity>>

    @Query("SELECT * FROM agent_doctrines WHERE spiritId = :spiritId LIMIT 1")
    suspend fun getDoctrineBySpiritId(spiritId: String): AgentDoctrineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoctrine(doctrine: AgentDoctrineEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDoctrinesIfAbsent(doctrines: List<AgentDoctrineEntity>)

    @Query("SELECT * FROM autonomous_logs ORDER BY timestamp DESC LIMIT 60")
    fun getRecentAutonomousLogs(): Flow<List<AutonomousLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutonomousLog(log: AutonomousLogEntity)

    @Query("DELETE FROM autonomous_logs WHERE id NOT IN (SELECT id FROM autonomous_logs ORDER BY timestamp DESC LIMIT 100)")
    suspend fun pruneOldLogs()
}
