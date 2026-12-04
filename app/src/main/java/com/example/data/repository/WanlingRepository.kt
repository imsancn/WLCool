package com.example.data.repository

import android.util.Log
import com.example.data.local.*
import com.example.data.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private const val TAG = "UniversalAiStrategy"

/**
 * Validates user-supplied OpenAI-compatible API endpoint URLs.
 * Allows HTTPS everywhere and HTTP only for local development hosts (localhost / 127.0.0.1 / 10.0.2.2).
 */
fun validateCustomEndpointUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return "API Endpoint 不能为空"
    val uri = try {
        URI(trimmed)
    } catch (_: Exception) {
        return "API Endpoint 格式无效"
    }
    val scheme = uri.scheme?.lowercase(Locale.US)
    val host = uri.host?.lowercase(Locale.US)
    if (host.isNullOrBlank()) return "API Endpoint 缺少有效主机名"
    return when (scheme) {
        "https" -> null
        "http" -> if (host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2") {
            null
        } else {
            "仅允许使用 HTTPS 协议（本地调试可使用 http://localhost 或 127.0.0.1）"
        }
        else -> "仅支持 https:// 协议的接口地址"
    }
}

enum class LlmProviderType(
    val displayName: String,
    val subtitle: String
) {
    LOCAL_EVOLUTION(
        "内置天道神经演化引擎",
        "免配置离线高速推演 · 示例 AI 结构化策略响应"
    ),
    FIREBASE_GEMINI(
        "Gemini 3.8 Flash (Firebase AI Logic)",
        "Google 云端大模型结构化输出 · 需启用 Firebase"
    ),
    OPENAI_COMPATIBLE(
        "通用 OpenAI 兼容接口 (外部 API)",
        "支持 DeepSeek / OpenAI / Qwen / Ollama 等标准接口"
    )
}

data class UniversalProviderConfig(
    val providerType: LlmProviderType = LlmProviderType.LOCAL_EVOLUTION,
    val customEndpointUrl: String = "https://api.openai.com/v1/chat/completions",
    val customModelName: String = "gpt-4o-mini",
    val customApiKey: String = "",
    val evolutionIntervalMatches: Int = 3
)

data class MatchTelemetry(
    val winnerSpirit: SpiritPet,
    val loserSpirit: SpiritPet,
    val winnerRemainingHpRatio: Float,
    val winnerShotsFired: Int,
    val winnerShotsHit: Int,
    val loserShotsFired: Int,
    val loserShotsHit: Int,
    val durationSeconds: Int,
    val averageDistance: Float
)

data class EvolvedDoctrineResult(
    val updatedWinnerDoctrine: AgentDoctrineEntity,
    val updatedLoserDoctrine: AgentDoctrineEntity,
    val matchSummaryNarrative: String
)

data class SkillWeightAdjustment(
    val spiritId: String,
    val spiritName: String,
    val oldSkillBurstBias: Float,
    val newSkillBurstBias: Float,
    val newPreferredRange: Float,
    val newDodgeSensitivity: Float,
    val newSurvivalPriority: Float,
    val adjustmentReason: String
)

data class PeriodicEvolutionResult(
    val cycleNumber: Int,
    val providerName: String,
    val isFallbackSample: Boolean,
    val statusNotice: String,
    val recommendedFormationSpiritIds: List<String>,
    val synergyTitle: String,
    val synergyReasoning: String,
    val skillAdjustments: List<SkillWeightAdjustment>,
    val rawStructuredJson: String
)

data class CollectionRankInfo(
    val title: String,
    val catchRateBonus: Float,
    val expeditionRewardMultiplier: Float,
    val privilegeSummary: String
)

/**
 * Single source of truth for Master Collection Rank tiers and real gameplay bonuses.
 */
fun resolveCollectionRank(distinctCapturedCount: Int): CollectionRankInfo {
    return when {
        distinctCapturedCount >= 15 -> CollectionRankInfo(
            title = "统御太虚 · 天道神御",
            catchRateBonus = 0.15f,
            expeditionRewardMultiplier = 1.60f,
            privilegeSummary = "仙位特权已激活：捕获率 +15%，秘境远游灵石收益 +60%"
        )
        distinctCapturedCount >= 9 -> CollectionRankInfo(
            title = "洞幽察微 · 万灵宗师",
            catchRateBonus = 0.10f,
            expeditionRewardMultiplier = 1.35f,
            privilegeSummary = "仙位特权已激活：捕获率 +10%，秘境远游灵石收益 +35%"
        )
        distinctCapturedCount >= 4 -> CollectionRankInfo(
            title = "寻山问道 · 驭灵修士",
            catchRateBonus = 0.05f,
            expeditionRewardMultiplier = 1.15f,
            privilegeSummary = "仙位特权已激活：捕获率 +5%，秘境远游灵石收益 +15%"
        )
        else -> CollectionRankInfo(
            title = "初入仙途 · 识兽童子",
            catchRateBonus = 0.00f,
            expeditionRewardMultiplier = 1.00f,
            privilegeSummary = "收录满 4 种灵兽晋升「驭灵修士」，解锁捕获率与远游收益加成"
        )
    }
}

/**
 * Universal Pluggable AI Strategy Evolution Interface.
 * Can be backed by:
 * 1. [LocalEvolutionaryAiRepository] (Built-in deterministic + heuristic sample engine)
 * 2. [SwitchableUniversalAiRepository] (Gemini `gemini-3.8-flash` via Firebase AI Logic with `Schema.obj`)
 * 3. Any `/v1/chat/completions` compatible LLM API
 */
interface AiStrategyRepository {
    val requiresFirebaseNotice: String

    fun createInitialDoctrineForSpirit(spirit: SpiritPet): AgentDoctrineEntity

    suspend fun evolveDoctrinesAfterMatch(
        winnerDoctrine: AgentDoctrineEntity,
        loserDoctrine: AgentDoctrineEntity,
        telemetry: MatchTelemetry
    ): EvolvedDoctrineResult

    suspend fun runPeriodicFormationAndSkillEvolution(
        cycleNumber: Int,
        recentMatches: List<MatchTelemetry>,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>,
        config: UniversalProviderConfig
    ): PeriodicEvolutionResult
}

class SwitchableUniversalAiRepository : AiStrategyRepository {

    private val localEngine = LocalEvolutionaryAiRepository()

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    // Schema definition for Gemini structured JSON output (using Schema.obj per Firebase AI Logic spec)
    private val periodicEvolutionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "synergyTitle" to Schema.string(description = "Title of the recommended 5-element formation synergy"),
                "synergyReasoning" to Schema.string(description = "Analysis of recent battles and why this 5-element bond is chosen"),
                "recommendedFormationSpiritIds" to Schema.array(
                    items = Schema.string(),
                    description = "Array of up to 5 spirit IDs for the 5-slot formation"
                ),
                "skillAdjustments" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "spiritId" to Schema.string(description = "Spirit ID to adjust"),
                            "newSkillBurstBias" to Schema.double(description = "Updated skill release weight between 0.25 and 0.95"),
                            "newPreferredRange" to Schema.double(description = "Updated engagement distance weight between 0.20 and 0.90"),
                            "newDodgeSensitivity" to Schema.double(description = "Updated projectile dodge weight between 0.25 and 0.96"),
                            "newSurvivalPriority" to Schema.double(description = "Updated shield activation threshold weight between 0.25 and 0.95"),
                            "adjustmentReason" to Schema.string(description = "Concise tactical reason for this weight adjustment")
                        )
                    ),
                    description = "Skill release and tactical weight updates for spirits"
                )
            )
        )
    }

    // Lazy initialization of Firebase AI Logic Gemini model per skill rules
    private val geminiEvolutionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = periodicEvolutionSchema
            }
        )
    }

    override val requiresFirebaseNotice: String
        get() = localEngine.requiresFirebaseNotice

    override fun createInitialDoctrineForSpirit(spirit: SpiritPet): AgentDoctrineEntity {
        return localEngine.createInitialDoctrineForSpirit(spirit)
    }

    override suspend fun evolveDoctrinesAfterMatch(
        winnerDoctrine: AgentDoctrineEntity,
        loserDoctrine: AgentDoctrineEntity,
        telemetry: MatchTelemetry
    ): EvolvedDoctrineResult {
        return localEngine.evolveDoctrinesAfterMatch(winnerDoctrine, loserDoctrine, telemetry)
    }

    override suspend fun runPeriodicFormationAndSkillEvolution(
        cycleNumber: Int,
        recentMatches: List<MatchTelemetry>,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>,
        config: UniversalProviderConfig
    ): PeriodicEvolutionResult {
        return when (config.providerType) {
            LlmProviderType.LOCAL_EVOLUTION -> {
                localEngine.runPeriodicFormationAndSkillEvolution(
                    cycleNumber,
                    recentMatches,
                    capturedSpirits,
                    currentDoctrines,
                    config
                )
            }
            LlmProviderType.FIREBASE_GEMINI -> {
                invokeFirebaseGeminiWithFallback(
                    cycleNumber,
                    recentMatches,
                    capturedSpirits,
                    currentDoctrines,
                    config
                )
            }
            LlmProviderType.OPENAI_COMPATIBLE -> {
                invokeOpenAiCompatibleWithFallback(
                    cycleNumber,
                    recentMatches,
                    capturedSpirits,
                    currentDoctrines,
                    config
                )
            }
        }
    }

    private suspend fun invokeFirebaseGeminiWithFallback(
        cycleNumber: Int,
        recentMatches: List<MatchTelemetry>,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>,
        config: UniversalProviderConfig
    ): PeriodicEvolutionResult {
        val prompt = buildEvolutionPrompt(recentMatches, capturedSpirits, currentDoctrines)
        try {
            val response = withTimeout(60_000L) {
                geminiEvolutionModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("Gemini returned empty response")
            return parseStructuredEvolutionJson(
                cycleNumber = cycleNumber,
                providerName = "Gemini 3.8 Flash (Firebase AI Logic)",
                isFallbackSample = false,
                statusNotice = "✓ 已通过 Firebase AI Logic (Gemini 3.8 Flash) 完成云端结构化推演。",
                jsonString = jsonText,
                capturedSpirits = capturedSpirits,
                currentDoctrines = currentDoctrines
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini evolution timed out after 60s", e)
            val fallback = localEngine.runPeriodicFormationAndSkillEvolution(
                cycleNumber, recentMatches, capturedSpirits, currentDoctrines, config
            )
            return fallback.copy(
                providerName = "Gemini 超时回退 -> 内置天道演化引擎",
                isFallbackSample = true,
                statusNotice = "⚠️ 云端请求超时(60s)，已自动无缝回退至本地演化引擎（示例响应）以保持自治循环不中断。"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic call failed (Firebase not provisioned or offline)", e)
            val fallback = localEngine.runPeriodicFormationAndSkillEvolution(
                cycleNumber, recentMatches, capturedSpirits, currentDoctrines, config
            )
            return fallback.copy(
                providerName = "内置演化引擎 (Firebase 未启用示例响应)",
                isFallbackSample = true,
                statusNotice = "【提示】在 AI Studio 中使用 Gemini 需启用 Firebase（当前异常: ${e.localizedMessage?.take(45) ?: "未配置 Firebase"}）。系统已自动使用本地示例演化模型继续全自动调整五行羁绊与技能权重。"
            )
        }
    }

    private suspend fun invokeOpenAiCompatibleWithFallback(
        cycleNumber: Int,
        recentMatches: List<MatchTelemetry>,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>,
        config: UniversalProviderConfig
    ): PeriodicEvolutionResult {
        val urlError = validateCustomEndpointUrl(config.customEndpointUrl)
        if (urlError != null) {
            val fallback = localEngine.runPeriodicFormationAndSkillEvolution(
                cycleNumber, recentMatches, capturedSpirits, currentDoctrines, config
            )
            return fallback.copy(
                providerName = "通用接口校验回退 -> 内置演化引擎",
                isFallbackSample = true,
                statusNotice = "【通用接口配置错误】$urlError，已自动由内置演化引擎接管。"
            )
        }
        val prompt = buildEvolutionPrompt(recentMatches, capturedSpirits, currentDoctrines)
        try {
            val jsonText = withTimeout(60_000L) {
                withContext(Dispatchers.IO) {
                    val reqJson = JSONObject().apply {
                        put("model", config.customModelName.ifBlank { "gpt-4o-mini" })
                        put("response_format", JSONObject().put("type", "json_object"))
                        val messages = JSONArray().apply {
                            put(
                                JSONObject()
                                    .put("role", "system")
                                    .put("content", "You are an autonomous game AI strategy optimizer. Output ONLY valid JSON matching the requested schema: {synergyTitle, synergyReasoning, recommendedFormationSpiritIds:[], skillAdjustments:[{spiritId, newSkillBurstBias, newPreferredRange, newDodgeSensitivity, newSurvivalPriority, adjustmentReason}]}.")
                            )
                            put(JSONObject().put("role", "user").put("content", prompt))
                        }
                        put("messages", messages)
                        put("temperature", 0.4)
                    }

                    val reqBuilder = Request.Builder()
                        .url(config.customEndpointUrl.trim())
                        .post(reqJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))

                    if (config.customApiKey.isNotBlank()) {
                        reqBuilder.addHeader("Authorization", "Bearer ${config.customApiKey.trim()}")
                    }

                    okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                        }
                        val bodyStr = resp.body?.string() ?: throw IllegalStateException("Empty HTTP body")
                        val root = JSONObject(bodyStr)
                        root.getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                    }
                }
            }

            return parseStructuredEvolutionJson(
                cycleNumber = cycleNumber,
                providerName = "通用接口 (${config.customModelName})",
                isFallbackSample = false,
                statusNotice = "✓ 已通过通用 API (${config.customModelName}) 完成结构化策略演化。",
                jsonString = jsonText,
                capturedSpirits = capturedSpirits,
                currentDoctrines = currentDoctrines
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Custom OpenAI-compatible API call failed", e)
            val fallback = localEngine.runPeriodicFormationAndSkillEvolution(
                cycleNumber, recentMatches, capturedSpirits, currentDoctrines, config
            )
            return fallback.copy(
                providerName = "通用接口回退 -> 内置演化引擎",
                isFallbackSample = true,
                statusNotice = "【通用接口状态】外部 API (${config.customEndpointUrl.take(32)}...) 响应异常(${e.localizedMessage?.take(40) ?: "未配置密钥/网络受限"})，已自动由内置演化引擎接管。"
            )
        }
    }

    private fun buildEvolutionPrompt(
        recentMatches: List<MatchTelemetry>,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>
    ): String {
        val matchesDesc = recentMatches.joinToString("\n") { m ->
            "- 胜者:${m.winnerSpirit.name}(${m.winnerSpirit.element.title}, 命中:${m.winnerShotsHit}/${m.winnerShotsFired}, 余血:${(m.winnerRemainingHpRatio * 100).toInt()}%) " +
                    "击败 败者:${m.loserSpirit.name}(${m.loserSpirit.element.title}, 命中:${m.loserShotsHit}/${m.loserShotsFired}), 平均交战距离:${m.averageDistance.toInt()}"
        }
        val rosterDesc = capturedSpirits.joinToString("\n") { s ->
            val doc = currentDoctrines[s.id]
            "- ID:${s.id}, 名称:${s.name}, 五行:${s.element.title}, 战力:${s.totalCombatPower}, " +
                    "当前大招权重:${doc?.skillBurstBias ?: 0.55f}, 交战距离:${doc?.preferredRange ?: 0.5f}, 规避权重:${doc?.dodgeSensitivity ?: 0.5f}"
        }
        return """
            请分析以下《万灵谱》近期灵宠 2D 沙盘对战记录与当前已收服灵宠池，自动生成新一轮【天罡五极阵五行羁绊搭配】与【各灵宠技能释放权重微调】：
            【近期对战记录】
            $matchesDesc
            【当前可用灵宠池】
            $rosterDesc
        """.trimIndent()
    }

    internal fun parseStructuredEvolutionJson(
        cycleNumber: Int,
        providerName: String,
        isFallbackSample: Boolean,
        statusNotice: String,
        jsonString: String,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>
    ): PeriodicEvolutionResult {
        val json = JSONObject(jsonString)
        val synergyTitle = json.optString("synergyTitle", "五行天道共鸣阵")
        val synergyReasoning = json.optString("synergyReasoning", "基于近期对战数据自动优选五行相生与克制阵容。")

        val idsArray = json.optJSONArray("recommendedFormationSpiritIds")
        val recIds = mutableListOf<String>()
        if (idsArray != null) {
            for (i in 0 until idsArray.length()) {
                val id = idsArray.optString(i)
                if (id.isNotBlank()) recIds.add(id)
            }
        }
        val finalIds = if (recIds.isEmpty()) {
            capturedSpirits.take(5).map { it.id }
        } else {
            recIds.take(5)
        }

        val adjustments = mutableListOf<SkillWeightAdjustment>()
        val adjArray = json.optJSONArray("skillAdjustments")
        if (adjArray != null) {
            for (i in 0 until adjArray.length()) {
                val item = adjArray.optJSONObject(i) ?: continue
                val sid = item.optString("spiritId")
                val spirit = capturedSpirits.find { it.id == sid } ?: DefaultSpiritsData.getSpiritById(sid) ?: continue
                val oldDoc = currentDoctrines[sid]
                adjustments.add(
                    SkillWeightAdjustment(
                        spiritId = sid,
                        spiritName = spirit.name,
                        oldSkillBurstBias = oldDoc?.skillBurstBias ?: 0.55f,
                        newSkillBurstBias = item.optDouble("newSkillBurstBias", 0.65).toFloat().coerceIn(0.25f, 0.96f),
                        newPreferredRange = item.optDouble("newPreferredRange", 0.55).toFloat().coerceIn(0.18f, 0.92f),
                        newDodgeSensitivity = item.optDouble("newDodgeSensitivity", 0.65).toFloat().coerceIn(0.25f, 0.97f),
                        newSurvivalPriority = item.optDouble("newSurvivalPriority", 0.55).toFloat().coerceIn(0.25f, 0.95f),
                        adjustmentReason = item.optString("adjustmentReason", "根据近期对战命中率与生存率自动调优技能权重")
                    )
                )
            }
        }

        return PeriodicEvolutionResult(
            cycleNumber = cycleNumber,
            providerName = providerName,
            isFallbackSample = isFallbackSample,
            statusNotice = statusNotice,
            recommendedFormationSpiritIds = finalIds,
            synergyTitle = synergyTitle,
            synergyReasoning = synergyReasoning,
            skillAdjustments = adjustments,
            rawStructuredJson = json.toString(2)
        )
    }
}

class LocalEvolutionaryAiRepository : AiStrategyRepository {

    override val requiresFirebaseNotice: String =
        "【AI 架构说明】系统采用通用可插拔 AI 接口 (AiStrategyRepository)，支持切换「内置神经演化引擎」、「Gemini 3.8 Flash (Firebase AI Logic，需启用 Firebase)」或「通用 OpenAI/DeepSeek 兼容 API」。"

    private data class GenomeWeights(
        val range: Float,
        val kite: Float,
        val dodge: Float,
        val burst: Float,
        val flank: Float,
        val survival: Float
    )

    override fun createInitialDoctrineForSpirit(spirit: SpiritPet): AgentDoctrineEntity {
        val (range, kite, dodge, burst, flank, survival) = when (spirit.element) {
            SpiritElement.WATER -> GenomeWeights(0.68f, 0.72f, 0.65f, 0.55f, 0.60f, 0.70f)
            SpiritElement.FIRE -> GenomeWeights(0.42f, 0.35f, 0.50f, 0.88f, 0.55f, 0.35f)
            SpiritElement.METAL -> GenomeWeights(0.28f, 0.25f, 0.60f, 0.82f, 0.75f, 0.40f)
            SpiritElement.EARTH -> GenomeWeights(0.32f, 0.30f, 0.35f, 0.50f, 0.30f, 0.90f)
            SpiritElement.WOOD -> GenomeWeights(0.75f, 0.82f, 0.78f, 0.60f, 0.68f, 0.75f)
            SpiritElement.THUNDER -> GenomeWeights(0.52f, 0.58f, 0.85f, 0.85f, 0.82f, 0.45f)
        }
        val title = deriveDoctrineTitle(spirit.element, range, kite, burst, dodge)
        return AgentDoctrineEntity(
            spiritId = spirit.id,
            generation = 1,
            eloRating = 1200 + (spirit.rarity.stars * 25),
            wins = 0,
            losses = 0,
            doctrineTitle = title,
            preferredRange = range,
            kitingTendency = kite,
            dodgeSensitivity = dodge,
            skillBurstBias = burst,
            flankAngleBias = flank,
            survivalPriority = survival,
            lastEvolutionSummary = "[示例 AI 初始诊断] 依据【${spirit.name}】之${spirit.element.title}本源初始化战术矩阵：$title。",
            doctrineCodeSnippet = buildCodeSnippet(1, title, range, kite, dodge, burst, flank, survival)
        )
    }

    override suspend fun evolveDoctrinesAfterMatch(
        winnerDoctrine: AgentDoctrineEntity,
        loserDoctrine: AgentDoctrineEntity,
        telemetry: MatchTelemetry
    ): EvolvedDoctrineResult {
        val expectedWin = 1.0 / (1.0 + Math.pow(10.0, (loserDoctrine.eloRating - winnerDoctrine.eloRating) / 400.0))
        val eloDelta = (28 * (1.0 - expectedWin)).roundToInt().coerceAtLeast(6)

        val newWinnerElo = winnerDoctrine.eloRating + eloDelta
        val newLoserElo = (loserDoctrine.eloRating - eloDelta).coerceAtLeast(800)

        val wGen = winnerDoctrine.generation + 1
        val wRange = (winnerDoctrine.preferredRange + Random.nextFloat() * 0.06f - 0.03f).coerceIn(0.18f, 0.92f)
        val wKite = (winnerDoctrine.kitingTendency + Random.nextFloat() * 0.06f - 0.02f).coerceIn(0.15f, 0.95f)
        val wDodge = (winnerDoctrine.dodgeSensitivity + 0.02f).coerceIn(0.20f, 0.96f)
        val wBurst = (winnerDoctrine.skillBurstBias + Random.nextFloat() * 0.05f - 0.02f).coerceIn(0.25f, 0.96f)
        val wFlank = (winnerDoctrine.flankAngleBias + Random.nextFloat() * 0.06f - 0.03f).coerceIn(0.20f, 0.95f)
        val wSurv = winnerDoctrine.survivalPriority

        val wTitle = deriveDoctrineTitle(telemetry.winnerSpirit.element, wRange, wKite, wBurst, wDodge)
        val wHitRate = if (telemetry.winnerShotsFired > 0) (telemetry.winnerShotsHit * 100 / telemetry.winnerShotsFired) else 68

        val winnerSummary = "[示例 AI 战后复盘 v$wGen.0] 击败【${telemetry.loserSpirit.name}】(命中率 $wHitRate%，余血 ${(telemetry.winnerRemainingHpRatio * 100).toInt()}%)。" +
                "巩固「$wTitle」核心权重，弹道规避微调至 ${(wDodge * 100).toInt()}%。"

        val updatedWinner = winnerDoctrine.copy(
            generation = wGen,
            eloRating = newWinnerElo,
            wins = winnerDoctrine.wins + 1,
            doctrineTitle = wTitle,
            preferredRange = wRange,
            kitingTendency = wKite,
            dodgeSensitivity = wDodge,
            skillBurstBias = wBurst,
            flankAngleBias = wFlank,
            survivalPriority = wSurv,
            lastEvolutionSummary = winnerSummary,
            doctrineCodeSnippet = buildCodeSnippet(wGen, wTitle, wRange, wKite, wDodge, wBurst, wFlank, wSurv),
            updatedAt = System.currentTimeMillis()
        )

        val lGen = loserDoctrine.generation + 1
        val wasOutranged = telemetry.averageDistance > 260f && loserDoctrine.preferredRange < 0.5f
        val lowAccuracy = telemetry.loserShotsFired > 3 && (telemetry.loserShotsHit.toFloat() / telemetry.loserShotsFired) < 0.45f

        val lRange = if (wasOutranged) {
            if (loserDoctrine.skillBurstBias > 0.65f) (loserDoctrine.preferredRange - 0.12f).coerceIn(0.18f, 0.90f)
            else (loserDoctrine.preferredRange + 0.14f).coerceIn(0.18f, 0.90f)
        } else {
            (loserDoctrine.preferredRange + (Random.nextFloat() * 0.16f - 0.08f)).coerceIn(0.18f, 0.90f)
        }

        val lDodge = (loserDoctrine.dodgeSensitivity + 0.09f).coerceIn(0.25f, 0.97f)
        val lFlank = if (lowAccuracy) (loserDoctrine.flankAngleBias + 0.11f).coerceIn(0.25f, 0.95f)
        else (loserDoctrine.flankAngleBias + (Random.nextFloat() * 0.10f - 0.05f)).coerceIn(0.20f, 0.95f)
        val lKite = (1f - abs(lRange - 0.7f)).coerceIn(0.20f, 0.95f)
        val lBurst = (loserDoctrine.skillBurstBias + 0.06f).coerceIn(0.30f, 0.96f)
        val lSurv = (loserDoctrine.survivalPriority + 0.07f).coerceIn(0.30f, 0.95f)

        val lTitle = deriveDoctrineTitle(telemetry.loserSpirit.element, lRange, lKite, lBurst, lDodge)
        val diagnosisReason = when {
            wasOutranged -> "遭远程风筝压制，重写交战距离权重(${formatPct(loserDoctrine.preferredRange)}➔${formatPct(lRange)})"
            lowAccuracy -> "弹道遭敌方闪避，强化侧翼包抄角(${formatPct(loserDoctrine.flankAngleBias)}➔${formatPct(lFlank)})"
            else -> "承受爆发过高，上调规避权重(${formatPct(loserDoctrine.dodgeSensitivity)}➔${formatPct(lDodge)})与护盾时机"
        }

        val loserSummary = "[示例 AI 逆境迭代 v$lGen.0] 惜败于【${telemetry.winnerSpirit.name}】。诊断：$diagnosisReason，进化为「$lTitle」！"

        val updatedLoser = loserDoctrine.copy(
            generation = lGen,
            eloRating = newLoserElo,
            losses = loserDoctrine.losses + 1,
            doctrineTitle = lTitle,
            preferredRange = lRange,
            kitingTendency = lKite,
            dodgeSensitivity = lDodge,
            skillBurstBias = lBurst,
            flankAngleBias = lFlank,
            survivalPriority = lSurv,
            lastEvolutionSummary = loserSummary,
            doctrineCodeSnippet = buildCodeSnippet(lGen, lTitle, lRange, lKite, lDodge, lBurst, lFlank, lSurv),
            updatedAt = System.currentTimeMillis()
        )

        val narrative = "${telemetry.winnerSpirit.name}(ELO $newWinnerElo, +$eloDelta) 击败 ${telemetry.loserSpirit.name}；" +
                "${telemetry.loserSpirit.name} 自主演化至 Gen.$lGen「$lTitle」($diagnosisReason)"

        return EvolvedDoctrineResult(
            updatedWinnerDoctrine = updatedWinner,
            updatedLoserDoctrine = updatedLoser,
            matchSummaryNarrative = narrative
        )
    }

    override suspend fun runPeriodicFormationAndSkillEvolution(
        cycleNumber: Int,
        recentMatches: List<MatchTelemetry>,
        capturedSpirits: List<SpiritPet>,
        currentDoctrines: Map<String, AgentDoctrineEntity>,
        config: UniversalProviderConfig
    ): PeriodicEvolutionResult {
        val pool = if (capturedSpirits.isNotEmpty()) capturedSpirits else DefaultSpiritsData.spirits.take(5)

        // 1. Analyze dominant element in recent matches to form an optimal 5-element synergy lineup
        val dominantWinnerElement = recentMatches
            .groupingBy { it.winnerSpirit.element }
            .eachCount()
            .maxByOrNull { it.value }?.key ?: SpiritElement.WATER

        // Choose up to 5 spirits prioritizing distinct elements and high ELO + combat power
        val sortedByMeta = pool.sortedByDescending { sp ->
            val elo = currentDoctrines[sp.id]?.eloRating ?: 1200
            val synergyBonus = when {
                sp.element == dominantWinnerElement -> 180
                isElementGenerating(dominantWinnerElement, sp.element) -> 220
                else -> 90
            }
            sp.totalCombatPower + (elo - 1000) + synergyBonus
        }

        // Pick diverse elements first for 5-element bond if possible
        val chosen = mutableListOf<SpiritPet>()
        val usedElements = mutableSetOf<SpiritElement>()
        for (sp in sortedByMeta) {
            if (chosen.size < 5 && !usedElements.contains(sp.element)) {
                chosen.add(sp)
                usedElements.add(sp.element)
            }
        }
        for (sp in sortedByMeta) {
            if (chosen.size < 5 && !chosen.any { it.id == sp.id }) {
                chosen.add(sp)
            }
        }

        val distinctElemCount = chosen.map { it.element }.distinct().size
        val synergyTitle = when {
            distinctElemCount >= 5 -> "五行天道大圆满 · 万法归宗阵"
            chosen.any { it.id == "yinglong" } && chosen.any { it.id == "zhuque" } -> "龙凤呈祥 · 水火既济至尊阵"
            else -> "${dominantWinnerElement.title}相生 · 破煞灵枢阵"
        }

        val avgDist = if (recentMatches.isNotEmpty()) recentMatches.map { it.averageDistance }.average().toInt() else 245
        val synergyReasoning = "[示例 AI 周期演化报告 #$cycleNumber] 统计近期 ${recentMatches.size.coerceAtLeast(1)} 场对战样本（平均交战距离 ${avgDist}px，高胜率本源为「${dominantWinnerElement.title}」）。" +
                "模型已自动重组天罡五极阵为【${chosen.joinToString("、") { it.name }}】，激活「$synergyTitle」，并对参战灵宠的技能释放阈值与规避权重进行了梯度调优。"

        // 2. Generate skill weight adjustments for the selected lineup & recent participants
        val adjustments = chosen.take(4).map { sp ->
            val doc = currentDoctrines[sp.id] ?: createInitialDoctrineForSpirit(sp)
            val oldBurst = doc.skillBurstBias
            val newBurst = (oldBurst + (Random.nextFloat() * 0.14f - 0.04f)).coerceIn(0.32f, 0.94f)
            val newRange = (doc.preferredRange + (Random.nextFloat() * 0.12f - 0.06f)).coerceIn(0.22f, 0.88f)
            val newDodge = (doc.dodgeSensitivity + 0.04f).coerceIn(0.30f, 0.96f)
            val newSurv = (doc.survivalPriority + 0.03f).coerceIn(0.30f, 0.92f)

            val reason = if (newBurst > oldBurst) {
                "上调本命绝技倾泻权重(${formatPct(oldBurst)}➔${formatPct(newBurst)})，缩短灵力蓄力周期以配合五极阵爆发"
            } else {
                "优化灵力留存与交战距离(${formatPct(doc.preferredRange)}➔${formatPct(newRange)})，强化持续风筝与弹道规避"
            }

            SkillWeightAdjustment(
                spiritId = sp.id,
                spiritName = sp.name,
                oldSkillBurstBias = oldBurst,
                newSkillBurstBias = newBurst,
                newPreferredRange = newRange,
                newDodgeSensitivity = newDodge,
                newSurvivalPriority = newSurv,
                adjustmentReason = reason
            )
        }

        // Build clean JSON preview matching the universal schema
        val sampleJson = JSONObject().apply {
            put("cycle", cycleNumber)
            put("synergyTitle", synergyTitle)
            put("synergyReasoning", synergyReasoning)
            put("recommendedFormationSpiritIds", JSONArray(chosen.map { it.id }))
            val adjArr = JSONArray()
            adjustments.forEach { adj ->
                adjArr.put(
                    JSONObject().apply {
                        put("spiritId", adj.spiritId)
                        put("spiritName", adj.spiritName)
                        put("newSkillBurstBias", (adj.newSkillBurstBias * 100).roundToInt() / 100.0)
                        put("newPreferredRange", (adj.newPreferredRange * 100).roundToInt() / 100.0)
                        put("newDodgeSensitivity", (adj.newDodgeSensitivity * 100).roundToInt() / 100.0)
                        put("adjustmentReason", adj.adjustmentReason)
                    }
                )
            }
            put("skillAdjustments", adjArr)
        }.toString(2)

        return PeriodicEvolutionResult(
            cycleNumber = cycleNumber,
            providerName = "内置天道神经演化引擎 (示例结构化输出)",
            isFallbackSample = true,
            statusNotice = "【AI 提示】云端 Gemini 需启用 Firebase；当前由内置演化引擎生成结构化策略并自动完成五极阵与技能权重调优。",
            recommendedFormationSpiritIds = chosen.map { it.id },
            synergyTitle = synergyTitle,
            synergyReasoning = synergyReasoning,
            skillAdjustments = adjustments,
            rawStructuredJson = sampleJson
        )
    }

    private fun isElementGenerating(a: SpiritElement, b: SpiritElement): Boolean {
        return (a == SpiritElement.WATER && b == SpiritElement.WOOD) ||
                (a == SpiritElement.WOOD && b == SpiritElement.FIRE) ||
                (a == SpiritElement.FIRE && b == SpiritElement.EARTH) ||
                (a == SpiritElement.EARTH && b == SpiritElement.METAL) ||
                (a == SpiritElement.METAL && b == SpiritElement.WATER)
    }

    private fun formatPct(v: Float): String = "${(v * 100).roundToInt()}%"

    fun deriveDoctrineTitle(
        element: SpiritElement,
        range: Float,
        kite: Float,
        burst: Float,
        dodge: Float
    ): String {
        val prefix = when (element) {
            SpiritElement.WATER -> "沧溟"
            SpiritElement.FIRE -> "离火"
            SpiritElement.METAL -> "庚金"
            SpiritElement.WOOD -> "青木"
            SpiritElement.EARTH -> "坤岳"
            SpiritElement.THUNDER -> "紫霄"
        }
        val style = when {
            range > 0.66f && kite > 0.65f -> "游龙风筝流"
            range < 0.38f && burst > 0.72f -> "破军贴脸强袭流"
            dodge > 0.80f -> "幻影凌波规避流"
            burst > 0.82f -> "天劫连珠轰炸流"
            else -> "太极攻守均衡流"
        }
        return "$prefix·$style"
    }

    fun buildCodeSnippet(
        gen: Int,
        title: String,
        range: Float,
        kite: Float,
        dodge: Float,
        burst: Float,
        flank: Float,
        survival: Float
    ): String {
        val targetDist = (130 + range * 250).roundToInt()
        val evadeRadius = (55 + dodge * 75).roundToInt()
        val shieldHp = (20 + survival * 35).roundToInt()
        return """
            // [$title] Auto-Evolved Agent v$gen.0
            function decideTick(me, foe, hazards) {
              if (hazards.closestDist < $evadeRadius) return evadeOrthogonal(${String.format(Locale.US, "%.2f", dodge)});
              if (me.hpPct < $shieldHp% && me.canShield) return castAegisBarrier();
              if (me.mana >= ${100 - (burst * 45).roundToInt()}) return fireLeadShot(foe, ${String.format(Locale.US, "%.2f", burst)});
              return orbitTarget(foe, range=$targetDist, flank=${String.format(Locale.US, "%.2f", flank)}, kite=${String.format(Locale.US, "%.2f", kite)});
            }
        """.trimIndent()
    }
}

data class BreedingResonanceInfo(
    val title: String,
    val detail: String,
    val mutationChanceBonus: Int,
    val minIvBonus: Int
)

fun elixirMutationBonus(elixir: String): Int = when (elixir) {
    "洗髓丹" -> 15
    "融灵草" -> 25
    "帝流浆" -> 40
    else -> 5
}

/**
 * Single source of truth for Five-Element Breeding Resonance (shared between UI preview and simulation).
 */
fun evaluateBreedingResonance(a: SpiritElement, b: SpiritElement): BreedingResonanceInfo {
    fun isGenerating(x: SpiritElement, y: SpiritElement): Boolean =
        (x == SpiritElement.WATER && y == SpiritElement.WOOD) ||
            (x == SpiritElement.WOOD && y == SpiritElement.FIRE) ||
            (x == SpiritElement.FIRE && y == SpiritElement.EARTH) ||
            (x == SpiritElement.EARTH && y == SpiritElement.METAL) ||
            (x == SpiritElement.METAL && y == SpiritElement.WATER)

    fun isCountering(x: SpiritElement, y: SpiritElement): Boolean =
        (x == SpiritElement.WATER && y == SpiritElement.FIRE) ||
            (x == SpiritElement.FIRE && y == SpiritElement.METAL) ||
            (x == SpiritElement.METAL && y == SpiritElement.WOOD) ||
            (x == SpiritElement.WOOD && y == SpiritElement.EARTH) ||
            (x == SpiritElement.EARTH && y == SpiritElement.WATER)

    return when {
        a == b -> BreedingResonanceInfo(
            title = "同脉归元（${a.title}本源纯化）",
            detail = "同源血脉共鸣，幼灵保底潜能 +5，异化率额外 +6%",
            mutationChanceBonus = 6,
            minIvBonus = 5
        )
        isGenerating(a, b) || isGenerating(b, a) -> {
            val pairTitle = when {
                (a == SpiritElement.WATER && b == SpiritElement.WOOD) || (a == SpiritElement.WOOD && b == SpiritElement.WATER) -> "水木相生（生机浩瀚）"
                (a == SpiritElement.WOOD && b == SpiritElement.FIRE) || (a == SpiritElement.FIRE && b == SpiritElement.WOOD) -> "木火通明（真元炽盛）"
                (a == SpiritElement.FIRE && b == SpiritElement.EARTH) || (a == SpiritElement.EARTH && b == SpiritElement.FIRE) -> "火土相生（岳立千仞）"
                (a == SpiritElement.EARTH && b == SpiritElement.METAL) || (a == SpiritElement.METAL && b == SpiritElement.EARTH) -> "土金相涵（神锋破煞）"
                else -> "金水生辉（龙凤同呈）"
            }
            BreedingResonanceInfo(
                title = pairTitle,
                detail = "五行相生激发造化异变，异化率大幅 +15%，保底潜能 +4",
                mutationChanceBonus = 15,
                minIvBonus = 4
            )
        }
        isCountering(a, b) || isCountering(b, a) -> {
            val (dom, sub) = if (isCountering(a, b)) a to b else b to a
            BreedingResonanceInfo(
                title = "阴阳激荡（${dom.glyph}${sub.glyph}破立淬血）",
                detail = "相克灵力对冲淬炼真骨，异化率额外 +10%，保底潜能 +2",
                mutationChanceBonus = 10,
                minIvBonus = 2
            )
        }
        else -> BreedingResonanceInfo(
            title = "天地和合（九霄阴阳交感）",
            detail = "异禀天雷与五行交感，异化率额外 +8%，保底潜能 +3",
            mutationChanceBonus = 8,
            minIvBonus = 3
        )
    }
}

class WanlingRepository(
    private val dao: CapturedPetDao,
    val aiRepository: AiStrategyRepository = SwitchableUniversalAiRepository()
) {

    private val localHelper = LocalEvolutionaryAiRepository()

    val allSpirits: List<SpiritPet> = DefaultSpiritsData.spirits
    val expeditions: List<ExpeditionQuest> = DefaultSpiritsData.expeditions

    val capturedPets: Flow<List<CapturedPetEntity>> = dao.getAllCaptured()
    val favoritePets: Flow<List<CapturedPetEntity>> = dao.getFavorites()
    val formationPets: Flow<List<CapturedPetEntity>> = dao.getFormationPets()
    val allDoctrines: Flow<List<AgentDoctrineEntity>> = dao.getAllDoctrines()
    val autonomousLogs: Flow<List<AutonomousLogEntity>> = dao.getRecentAutonomousLogs()

    suspend fun getCapturedPetCount(): Int = dao.getCapturedPetCount()

    suspend fun ensureDoctrinesInitialized() {
        val initialList = allSpirits.map { aiRepository.createInitialDoctrineForSpirit(it) }
        dao.insertDoctrinesIfAbsent(initialList)
    }

    suspend fun getOrCreateDoctrine(spirit: SpiritPet, persist: Boolean = true): AgentDoctrineEntity {
        if (!persist) {
            return aiRepository.createInitialDoctrineForSpirit(spirit)
        }
        val existing = dao.getDoctrineBySpiritId(spirit.id)
        if (existing != null) return existing
        val created = aiRepository.createInitialDoctrineForSpirit(spirit)
        dao.upsertDoctrine(created)
        return created
    }

    suspend fun recordMatchAndEvolve(
        winnerSpirit: SpiritPet,
        loserSpirit: SpiritPet,
        telemetry: MatchTelemetry,
        winnerIsWorldBoss: Boolean = false,
        loserIsWorldBoss: Boolean = false
    ): EvolvedDoctrineResult {
        val wDoc = getOrCreateDoctrine(winnerSpirit, persist = !winnerIsWorldBoss)
        val lDoc = getOrCreateDoctrine(loserSpirit, persist = !loserIsWorldBoss)
        val evolved = aiRepository.evolveDoctrinesAfterMatch(wDoc, lDoc, telemetry)
        val batchDoctrines = buildList {
            if (!winnerIsWorldBoss) add(evolved.updatedWinnerDoctrine)
            if (!loserIsWorldBoss && (loserSpirit.id != winnerSpirit.id || winnerIsWorldBoss)) {
                add(evolved.updatedLoserDoctrine)
            }
        }
        if (batchDoctrines.isNotEmpty()) {
            dao.upsertDoctrines(batchDoctrines)
        }
        logAutonomousEvent(
            category = if (winnerIsWorldBoss || loserIsWorldBoss) "凶兽讨伐" else "演武进化",
            title = "${winnerSpirit.name} 胜 ${loserSpirit.name} · 战术迭代至 Gen.${evolved.updatedLoserDoctrine.generation}",
            detail = evolved.matchSummaryNarrative
        )
        return evolved
    }

    /**
     * Executes the Periodic Batch Strategy Evolution:
     * 1. Calls the active AI Provider (Local / Firebase Gemini / Universal OpenAI-compatible API)
     * 2. Commits all updated doctrines, optional 5-slot formation lineup, and pruned log entry in ONE SQLite transaction.
     */
    suspend fun executePeriodicStrategyEvolution(
        cycleNumber: Int,
        recentMatches: List<MatchTelemetry>,
        capturedEntities: List<CapturedPetEntity>,
        doctrinesList: List<AgentDoctrineEntity>,
        config: UniversalProviderConfig,
        applyFormationUpdates: Boolean = true
    ): PeriodicEvolutionResult {
        val capturedSpiritModels = capturedEntities
            .mapNotNull { pet -> DefaultSpiritsData.spiritById[pet.spiritId] }
            .distinctBy { it.id }
            .ifEmpty { allSpirits.take(6) }

        val doctrineMap = doctrinesList.associateBy { it.spiritId }

        val result = aiRepository.runPeriodicFormationAndSkillEvolution(
            cycleNumber = cycleNumber,
            recentMatches = recentMatches,
            capturedSpirits = capturedSpiritModels,
            currentDoctrines = doctrineMap,
            config = config
        )

        val now = System.currentTimeMillis()
        val updatedDoctrines = result.skillAdjustments.mapNotNull { adj ->
            val sp = DefaultSpiritsData.spiritById[adj.spiritId] ?: return@mapNotNull null
            val existing = doctrineMap[sp.id] ?: dao.getDoctrineBySpiritId(sp.id) ?: aiRepository.createInitialDoctrineForSpirit(sp)
            val newGen = existing.generation + 1
            val newTitle = localHelper.deriveDoctrineTitle(
                sp.element,
                adj.newPreferredRange,
                existing.kitingTendency,
                adj.newSkillBurstBias,
                adj.newDodgeSensitivity
            )
            val newSnippet = localHelper.buildCodeSnippet(
                newGen,
                newTitle,
                adj.newPreferredRange,
                existing.kitingTendency,
                adj.newDodgeSensitivity,
                adj.newSkillBurstBias,
                existing.flankAngleBias,
                adj.newSurvivalPriority
            )
            existing.copy(
                generation = newGen,
                doctrineTitle = newTitle,
                skillBurstBias = adj.newSkillBurstBias,
                preferredRange = adj.newPreferredRange,
                dodgeSensitivity = adj.newDodgeSensitivity,
                survivalPriority = adj.newSurvivalPriority,
                lastEvolutionSummary = "[周期策略调优 #$cycleNumber] ${adj.adjustmentReason}",
                doctrineCodeSnippet = newSnippet,
                updatedAt = now
            )
        }

        val recommendedFormationPetIds: List<Long>? = if (applyFormationUpdates && capturedEntities.isNotEmpty()) {
            val chosenPetEntities = mutableListOf<CapturedPetEntity>()
            val chosenIds = HashSet<Long>()
            for (spiritId in result.recommendedFormationSpiritIds) {
                val matchPet = capturedEntities
                    .filter { it.spiritId == spiritId && !chosenIds.contains(it.id) }
                    .maxByOrNull { it.level * 10 + it.potentialIV }
                if (matchPet != null && chosenPetEntities.size < 5) {
                    chosenPetEntities.add(matchPet)
                    chosenIds.add(matchPet.id)
                }
            }
            for (pet in capturedEntities.sortedByDescending { it.potentialIV }) {
                if (chosenPetEntities.size < 5 && chosenIds.add(pet.id)) {
                    chosenPetEntities.add(pet)
                }
            }
            chosenPetEntities.take(5).map { it.id }
        } else {
            null
        }

        val logEntry = AutonomousLogEntity(
            timestamp = now,
            category = "天罡布阵",
            title = "AI 周期演化 #$cycleNumber · 激活「${result.synergyTitle}」",
            detail = "${result.synergyReasoning}（同步调整 ${result.skillAdjustments.size} 尊灵宠技能权重${if (applyFormationUpdates) "并自动重排五极阵" else "，已保留玩家手动阵法"}）"
        )

        dao.applyPeriodicEvolutionAtomic(
            updatedDoctrines = updatedDoctrines,
            recommendedFormationPetIds = recommendedFormationPetIds,
            log = logEntry
        )

        return result
    }

    suspend fun logAutonomousEvent(category: String, title: String, detail: String) {
        dao.insertAutonomousLog(
            AutonomousLogEntity(
                timestamp = System.currentTimeMillis(),
                category = category,
                title = title,
                detail = detail
            )
        )
        dao.pruneOldLogs()
    }

    suspend fun getPetById(id: Long): CapturedPetEntity? = dao.getPetById(id)

    suspend fun isSpiritCaptured(spiritId: String): Boolean {
        return dao.getCountBySpiritId(spiritId) > 0
    }

    /**
     * Deterministically enrolls a spirit into Room (used for starter seeding and breeding outcomes).
     * When [isMutated] is true, uses [SpiritPet.mutationVariantName] as the initial nickname and marks favorite.
     */
    suspend fun enrollGuaranteedPet(
        spirit: SpiritPet,
        potentialIV: Int = Random.nextInt(80, 101),
        level: Int = Random.nextInt(1, 5),
        notes: String = "收录于${spirit.realm}，身负${spirit.element.title}纯正灵气。",
        isMutated: Boolean = false
    ): CapturedPetEntity {
        val displayNickname = if (isMutated) {
            spirit.mutationVariantName ?: "${spirit.name}·异化"
        } else {
            spirit.name
        }
        val newPet = CapturedPetEntity(
            spiritId = spirit.id,
            customNickname = displayNickname,
            level = level.coerceIn(1, 60),
            potentialIV = potentialIV.coerceIn(1, 100),
            caughtTimestamp = System.currentTimeMillis(),
            isFavorite = isMutated || spirit.rarity == SpiritRarity.DIVINE || spirit.rarity == SpiritRarity.EXQUISITE,
            formationSlot = 0,
            notes = notes
        )
        val generatedId = dao.insert(newPet)
        return newPet.copy(id = generatedId)
    }

    suspend fun attemptCapture(
        spirit: SpiritPet,
        celestialTimeBonus: Float = 0.15f,
        useMasterGourd: Boolean = false,
        rankCatchBonus: Float = 0f
    ): Pair<Boolean, CapturedPetEntity?> {
        val baseRate = spirit.rarity.catchBonusRate
        val gourdBonus = if (useMasterGourd) 0.35f else 0.15f
        val totalSuccessRate = (baseRate + celestialTimeBonus + gourdBonus + rankCatchBonus).coerceIn(0.08f, 0.96f)

        val roll = Random.nextFloat()
        val success = roll <= totalSuccessRate

        if (success) {
            val enrolled = enrollGuaranteedPet(
                spirit = spirit,
                potentialIV = Random.nextInt(72, 101),
                level = Random.nextInt(1, 5),
                notes = "收录于${spirit.realm}，身负${spirit.element.title}纯正灵气。"
            )
            return Pair(true, enrolled)
        }
        return Pair(false, null)
    }

    suspend fun updatePet(pet: CapturedPetEntity) {
        dao.update(pet)
    }

    suspend fun releasePet(id: Long): Boolean {
        return dao.deleteById(id) > 0
    }

    suspend fun toggleFavorite(pet: CapturedPetEntity) {
        dao.update(pet.copy(isFavorite = !pet.isFavorite))
    }

    suspend fun updateNickname(id: Long, newName: String) {
        val pet = dao.getPetById(id) ?: return
        dao.update(pet.copy(customNickname = newName))
    }

    suspend fun assignFormationSlot(petId: Long, targetSlot: Int) {
        dao.assignFormationSlotAtomic(petId, targetSlot)
    }

    suspend fun removeFromFormation(petId: Long) {
        val pet = dao.getPetById(id = petId) ?: return
        dao.update(pet.copy(formationSlot = 0))
    }

    /**
     * Starts an expedition, applying a real -30% duration bonus when the dispatched pet's element
     * matches the quest's recommended element, and persists the effective duration for accurate UI progress.
     */
    suspend fun startExpedition(
        petId: Long,
        questId: String,
        durationSeconds: Long
    ): Pair<Long, Boolean>? {
        val pet = dao.getPetById(petId) ?: return null
        val quest = DefaultSpiritsData.questById[questId]
        val spirit = DefaultSpiritsData.spiritById[pet.spiritId]
        val isElementMatched = quest != null && spirit?.element == quest.recommendedElement
        val effectiveDuration = if (isElementMatched) {
            (durationSeconds * 0.70f).roundToInt().toLong().coerceAtLeast(10L)
        } else {
            durationSeconds.coerceAtLeast(10L)
        }
        val finishTime = System.currentTimeMillis() + (effectiveDuration * 1000L)
        dao.update(
            pet.copy(
                activeExpeditionQuestId = questId,
                expeditionFinishTimestamp = finishTime,
                expeditionDurationSeconds = effectiveDuration
            )
        )
        return Pair(effectiveDuration, isElementMatched)
    }

    /**
     * Atomically claims a finished expedition (preventing double-claims from concurrent taps/autopilot)
     * and applies both recommended-element (+25%) and collection-rank reward multipliers.
     */
    suspend fun finishExpedition(
        petId: Long,
        rankRewardMultiplier: Float = 1.0f
    ): Triple<Int, String, Boolean>? {
        val claimedPet = dao.claimFinishedExpeditionAtomic(petId) ?: return null
        val quest = claimedPet.activeExpeditionQuestId?.let { DefaultSpiritsData.questById[it] }
        val spirit = DefaultSpiritsData.spiritById[claimedPet.spiritId]
        val isElementMatched = quest != null && spirit?.element == quest.recommendedElement
        val baseStones = quest?.spiritStonesReward ?: 200
        val elementBonusMult = if (isElementMatched) 1.25f else 1.0f
        val finalStones = (baseStones * elementBonusMult * rankRewardMultiplier.coerceAtLeast(1.0f)).roundToInt()
        val elixir = quest?.elixirReward ?: "洗髓丹"
        return Triple(finalStones, elixir, isElementMatched)
    }

    fun simulateBreeding(
        parentA: SpiritPet,
        parentB: SpiritPet,
        elixir: String = "无"
    ): BreedingOutcome {
        val elixirBonus = elixirMutationBonus(elixir)
        val resonance = evaluateBreedingResonance(parentA.element, parentB.element)

        val totalMutationChance = (10 + elixirBonus + resonance.mutationChanceBonus).coerceIn(5, 95)
        val roll = Random.nextInt(1, 101)
        val isMutated = roll <= totalMutationChance

        val chosenParent = if (Random.nextBoolean()) parentA else parentB
        val potentialMutations = allSpirits.filter { it.rarity >= chosenParent.rarity && it.id != parentA.id && it.id != parentB.id }
        val mutationOffspring = if (isMutated && potentialMutations.isNotEmpty()) potentialMutations.random() else null

        val skillsPool = (parentA.divineSkills + parentB.divineSkills).map { it.name }.distinct()
        val inherited = skillsPool.shuffled().take(2)
        val minIv = (82 + resonance.minIvBonus).coerceAtMost(96)
        val iv = Random.nextInt(minIv, 101)

        return BreedingOutcome(
            child = chosenParent,
            isMutated = isMutated,
            mutationOffspring = mutationOffspring,
            inheritedSkills = inherited,
            resonanceTitle = resonance.title,
            ivScore = iv
        )
    }
}
