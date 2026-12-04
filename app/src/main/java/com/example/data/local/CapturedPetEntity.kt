package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "captured_pets",
    indices = [
        Index(value = ["spiritId"]),
        Index(value = ["formationSlot"]),
        Index(value = ["isFavorite"])
    ]
)
data class CapturedPetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val spiritId: String,
    val customNickname: String,
    val level: Int = 1,
    val potentialIV: Int = 85,
    val caughtTimestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val formationSlot: Int = 0,
    val notes: String = "",
    val expeditionFinishTimestamp: Long = 0L,
    val activeExpeditionQuestId: String? = null,
    val expeditionDurationSeconds: Long = 0L
) {
    val isMutatedVariant: Boolean
        get() = potentialIV >= 92 ||
            notes.contains("异化") ||
            notes.contains("变异") ||
            customNickname == DefaultSpiritsData.spiritById[spiritId]?.mutationVariantName
}

@Entity(tableName = "agent_doctrines")
data class AgentDoctrineEntity(
    @PrimaryKey
    val spiritId: String,
    val generation: Int = 1,
    val eloRating: Int = 1200,
    val wins: Int = 0,
    val losses: Int = 0,
    val doctrineTitle: String = "初阶本能战法",
    // 6D Tactical Genome (0.0f .. 1.0f)
    val preferredRange: Float = 0.50f,
    val kitingTendency: Float = 0.50f,
    val dodgeSensitivity: Float = 0.50f,
    val skillBurstBias: Float = 0.55f,
    val flankAngleBias: Float = 0.45f,
    val survivalPriority: Float = 0.50f,
    val lastEvolutionSummary: String = "初始灵识苏醒，等待首场太虚演武采集战斗样本（示例 AI 策略分析，启用 Firebase 后可接入 Gemini 云端大模型深度推演）。",
    val doctrineCodeSnippet: String = """
        // Agent Tactical Script v1.0
        function onTick(self, enemy, projectiles) {
          if (projectiles.nearestDist < 85) return evadeOrthogonal();
          if (self.distTo(enemy) > 260) return advanceFlank(0.45);
          return castOptimalSkill(enemy);
        }
    """.trimIndent(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val winRatePercent: Int
        get() {
            val total = wins + losses
            return if (total == 0) 50 else ((wins * 100f) / total).toInt()
        }
}

@Entity(
    tableName = "autonomous_logs",
    indices = [
        Index(value = ["timestamp"])
    ]
)
data class AutonomousLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String,
    val title: String,
    val detail: String
)
