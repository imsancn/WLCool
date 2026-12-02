package com.example.domain.arena

import com.example.data.local.AgentDoctrineEntity
import com.example.data.model.AncientRelic
import com.example.data.model.BattlefieldHazardType
import com.example.data.model.BattlefieldRealm
import com.example.data.model.SkillTrajectoryPattern
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.data.repository.EvolvedDoctrineResult
import com.example.data.repository.MatchTelemetry
import kotlin.math.roundToInt

data class DivinationStakeState(
    val betOnBlue: Boolean? = null,
    val stakeAmount: Int = 0,
    val blueOdds: Float = 1.85f,
    val redOdds: Float = 1.95f,
    val lastResultBanner: String = "天机未定 · 投入灵石推演本局胜负，最高享 2.6x 气运赐福"
)

data class AutopilotStats(
    val isEnabled: Boolean = true,
    val speedMultiplier: Int = 1, // 1, 2, 4
    val autoExpeditionEnabled: Boolean = true,
    val autoCaptureEnabled: Boolean = true,
    val autoBreedingEnabled: Boolean = true,
    val autoFormationEnabled: Boolean = false,
    val latestActionTicker: String = "天道自运行引擎已启动 · 正在初始化太虚演武沙盘...",
    val totalAutoCaptures: Int = 0,
    val totalAutoBreeds: Int = 0,
    val totalAutoExpeditions: Int = 0,
    val totalArenaMatches: Int = 0,
    val totalPeriodicEvolutions: Int = 0
)

data class FormationSynergySummary(
    val activeSynergies: List<Pair<String, String>> = emptyList(),
    val bonusAtkMultiplier: Float = 1.0f,
    val bonusHpMultiplier: Float = 1.0f,
    val bonusCritChance: Float = 0.0f,
    val regenPerTickRatio: Float = 0.0f,
    val enemyDefenseShredMultiplier: Float = 1.0f,
    val totalCombatPower: Int = 0
)

/**
 * Single source of truth computing 5-element formation synergies and real combat buffs
 * shared between FormationScreen and ArenaSimulationEngine.
 */
fun computeFormationSynergySummary(presentSpirits: List<SpiritPet>): FormationSynergySummary {
    if (presentSpirits.isEmpty()) return FormationSynergySummary()

    val distinctElements = presentSpirits.map { it.element }.distinct()
    val elementCounts = presentSpirits.groupBy { it.element }
    val synergies = mutableListOf<Pair<String, String>>()

    var atkMult = 1.0f
    var hpMult = 1.0f
    var critBonus = 0.0f
    var regenPerTick = 0.0f
    var enemyShred = 1.0f
    var powerMultiplier = 1.0f

    if (distinctElements.size >= 5) {
        synergies.add("五行天道大圆满" to "队伍集齐五行真元，全体战力 +30%，演武攻血 +15%！")
        atkMult += 0.15f
        hpMult += 0.15f
        powerMultiplier += 0.30f
    }
    if ((elementCounts[SpiritElement.WATER]?.size ?: 0) >= 1 && (elementCounts[SpiritElement.FIRE]?.size ?: 0) >= 1) {
        synergies.add("水火既济 · 阴阳生化" to "水火并济，演武青方暴击率实装 +15%！")
        critBonus += 0.15f
        powerMultiplier += 0.08f
    }
    if ((elementCounts[SpiritElement.WOOD]?.size ?: 0) >= 2) {
        synergies.add("乙木逢春 · 生生不息" to "苍木灵脉共鸣，演武期间青方持续恢复气血！")
        regenPerTick += 0.00045f
        powerMultiplier += 0.08f
    }
    if ((elementCounts[SpiritElement.FIRE]?.size ?: 0) >= 2) {
        synergies.add("离火焚天 · 八荒同烬" to "双烈焰阵眼共鸣，演武青方法攻增幅 +12%！")
        atkMult += 0.12f
        powerMultiplier += 0.08f
    }
    if ((elementCounts[SpiritElement.THUNDER]?.size ?: 0) >= 1) {
        synergies.add("九天雷威 · 震慑幽冥" to "雷霆贯顶，演武青方暴击率 +6% 且攻势提速！")
        critBonus += 0.06f
        powerMultiplier += 0.06f
    }
    if (presentSpirits.any { it.id == "yinglong" } && presentSpirits.any { it.id == "zhuque" }) {
        synergies.add("龙凤呈祥 · 至尊神威" to "应龙与朱雀同临大阵，演武敌方承伤提升 +14%！")
        enemyShred += 0.14f
        powerMultiplier += 0.12f
    }

    val basePower = presentSpirits.sumOf { it.totalCombatPower }
    val totalPower = (basePower * powerMultiplier).roundToInt()

    return FormationSynergySummary(
        activeSynergies = synergies,
        bonusAtkMultiplier = atkMult,
        bonusHpMultiplier = hpMult,
        bonusCritChance = critBonus,
        regenPerTickRatio = regenPerTick,
        enemyDefenseShredMultiplier = enemyShred,
        totalCombatPower = totalPower
    )
}

data class ArenaFighter(
    val spirit: SpiritPet,
    val doctrine: AgentDoctrineEntity,
    val isBlueSide: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val hp: Float,
    val maxHp: Float,
    val mana: Float = 40f,
    val maxMana: Float = 100f,
    val shield: Float = 0f,
    val canCastShield: Boolean = true,
    val facingAngleRad: Float = 0f,
    val currentIntent: String = "感知敌情",
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val fireCooldownTicks: Int = 0,
    val domainCooldownTicks: Int = 25,
    val movementCooldownTicks: Int = 18,
    val portalCooldownTicks: Int = 0,
    val manualUltCooldownTicks: Int = 0,
    val equippedRelic: AncientRelic? = null,
    val relicForgeLevel: Int = 1,
    val hasUsedNirvana: Boolean = false,
    val isWorldBoss: Boolean = false,
    val worldBossTitle: String? = null
)

data class ArenaProjectile(
    val id: Long,
    val fromBlueSide: Boolean,
    val skillName: String,
    val sealGlyph: String = "道",
    val pattern: SkillTrajectoryPattern = SkillTrajectoryPattern.SINGLE_BOLT,
    val element: SpiritElement,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = 14f,
    val damage: Float,
    val isUltimate: Boolean = false,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class ArenaDomainZone(
    val id: Long,
    val fromBlueSide: Boolean,
    val skillName: String,
    val sealGlyph: String,
    val element: SpiritElement,
    val x: Float,
    val y: Float,
    val radius: Float = 135f,
    val dpsPerTick: Float = 5.2f,
    val ticksRemaining: Int = 95,
    val maxTicks: Int = 95
)

data class ArenaSealEffect(
    val id: Long,
    val sealGlyph: String,
    val skillName: String,
    val element: SpiritElement,
    val x: Float,
    val y: Float,
    val ticksRemaining: Int = 34,
    val maxTicks: Int = 34
)

data class ArenaInkBloom(
    val id: Long,
    val element: SpiritElement,
    val x: Float,
    val y: Float,
    val maxRadius: Float = 88f,
    val ticksRemaining: Int = 24,
    val maxTicks: Int = 24
)

data class ArenaAfterimage(
    val id: Long,
    val spirit: SpiritPet,
    val element: SpiritElement,
    val x: Float,
    val y: Float,
    val isMutated: Boolean = false,
    val ticksRemaining: Int = 16,
    val maxTicks: Int = 16
)

data class ArenaFloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean = false,
    val isSkill: Boolean = false,
    val ticksRemaining: Int = 22
)

data class ArenaObstacle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val label: String
)

data class ArenaActiveHazard(
    val id: Long,
    val type: BattlefieldHazardType,
    val label: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val targetX: Float = 500f,
    val targetY: Float = 310f,
    val pulseTicks: Int = 0
)

data class ArenaMatchState(
    val matchNumber: Int = 1,
    val battlefieldRealm: BattlefieldRealm,
    val fighterBlue: ArenaFighter,
    val fighterRed: ArenaFighter,
    val formationSynergy: FormationSynergySummary = FormationSynergySummary(),
    val projectiles: List<ArenaProjectile> = emptyList(),
    val domainZones: List<ArenaDomainZone> = emptyList(),
    val sealEffects: List<ArenaSealEffect> = emptyList(),
    val inkBlooms: List<ArenaInkBloom> = emptyList(),
    val afterimages: List<ArenaAfterimage> = emptyList(),
    val floatingTexts: List<ArenaFloatingText> = emptyList(),
    val obstacles: List<ArenaObstacle> = listOf(
        ArenaObstacle(310f, 210f, 36f, "乾柱"),
        ArenaObstacle(690f, 410f, 36f, "坤柱"),
        ArenaObstacle(500f, 310f, 42f, "太极阵眼")
    ),
    val hazards: List<ArenaActiveHazard> = emptyList(),
    val gravityInverted: Boolean = false,
    val elapsedTicks: Int = 0,
    val distanceSampleSum: Float = 0f,
    val combatFeed: List<String> = emptyList(),
    val lastEvolutionResult: EvolvedDoctrineResult? = null
)

data class FinishedMatchSummary(
    val blueWon: Boolean,
    val winner: ArenaFighter,
    val loser: ArenaFighter,
    val telemetry: MatchTelemetry
)

data class ArenaTickOutcome(
    val state: ArenaMatchState,
    val finished: FinishedMatchSummary? = null
)
