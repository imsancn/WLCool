package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class SpiritElement(
    val title: String,
    val glyph: String,
    val description: String,
    val color: Color
) {
    METAL("庚金", "金", "锐利破坚，乾天威仪", ElementMetal),
    WOOD("苍木", "木", "生机绵长，巽风扶摇", ElementWood),
    WATER("沧水", "水", "至柔克刚，坎溟浩瀚", ElementWater),
    FIRE("炽火", "火", "焚天烈焰，离明威曜", ElementFire),
    EARTH("厚土", "土", "坚如磐石，坤德载物", ElementEarth),
    THUNDER("九霄雷", "雷", "万钧霹雳，震荡幽冥", ElementThunder)
}

enum class SpiritRarity(
    val title: String,
    val stars: Int,
    val color: Color,
    val catchBonusRate: Float
) {
    COMMON("凡品", 1, RarityCommon, 0.85f),
    RARE("良品", 2, RarityRare, 0.65f),
    PRECIOUS("珍品", 3, RarityPrecious, 0.45f),
    EXQUISITE("极品", 4, RarityExquisite, 0.25f),
    DIVINE("绝品神兽", 5, RarityDivine, 0.10f)
}

enum class SkillTrajectoryPattern(
    val label: String,
    val badgeDesc: String
) {
    SINGLE_BOLT("凝元单发", "精准五行灵弹直击"),
    FAN_SCATTER("扇面齐射", "多道灵芒呈扇形倾泻"),
    HOMING_ORB("灵识追踪", "锁定神魂轨迹自动折转"),
    PIERCING_LANCE("贯日穿云", "超高速贯穿剑气与罡芒"),
    GIANT_SEAL("真言法印", "巨型古篆法印镇压轰击"),
    DOMAIN_FIELD("法则灵域", "展开持续水墨五行领域法阵"),
    BLINK_STEP("踏虚瞬移", "化影瞬移规避并留下水墨残影"),
    SAVAGE_CHARGE("裂地冲锋", "霸体突进撞碎敌方护盾")
}

data class DivineSkill(
    val name: String,
    val type: String, // "主动神通", "被动血脉", "本命绝技", "法则灵域"
    val manaCost: Int,
    val cooldownTurns: Int,
    val description: String,
    val sealGlyph: String = "道",
    val pattern: SkillTrajectoryPattern = when (type) {
        "法则灵域" -> SkillTrajectoryPattern.DOMAIN_FIELD
        "本命绝技" -> SkillTrajectoryPattern.GIANT_SEAL
        "被动血脉" -> SkillTrajectoryPattern.BLINK_STEP
        else -> SkillTrajectoryPattern.SINGLE_BOLT
    }
)

data class ElementalComboSkill(
    val id: String,
    val name: String,
    val subtitle: String,
    val sealGlyph: String,
    val elements: List<SpiritElement>,
    val representativeSpirits: String,
    val pattern: SkillTrajectoryPattern,
    val powerRating: Int,
    val description: String
)

data class SpiritPet(
    val id: String,
    val name: String,
    val title: String,
    val pinyin: String,
    val element: SpiritElement,
    val rarity: SpiritRarity,
    val realm: String,
    val spawnCondition: String,
    val baseHp: Int,
    val baseAtk: Int,
    val baseDef: Int,
    val baseSpd: Int,
    val baseSpiritualPower: Int,
    val catchDifficulty: Int, // 1 to 5
    val iconEmoji: String,
    val lore: String,
    val divineSkills: List<DivineSkill>,
    val evolutionPath: List<String>,
    val mutationVariantName: String? = null,
    val mutationVariantDesc: String? = null
) {
    val totalCombatPower: Int
        get() = (baseHp * 0.5f + baseAtk * 2.2f + baseDef * 1.5f + baseSpd * 1.2f + baseSpiritualPower * 2.5f).toInt()
}

data class ExpeditionQuest(
    val id: String,
    val title: String,
    val realm: String,
    val description: String,
    val recommendedElement: SpiritElement,
    val durationSeconds: Long, // Duration for the dispatch
    val spiritStonesReward: Int,
    val elixirReward: String,
    val minLevel: Int
)

data class BreedingOutcome(
    val child: SpiritPet,
    val isMutated: Boolean,
    val mutationOffspring: SpiritPet?,
    val inheritedSkills: List<String>,
    val resonanceTitle: String,
    val ivScore: Int
)

enum class BattlefieldHazardType(
    val label: String,
    val sealGlyph: String
) {
    SPIRIT_SPRING("帝流灵泉", "泉"),
    ERUPTION_HAZARD("地脉喷发", "劫"),
    VORTEX_CURRENT("乾坤涡流", "渦"),
    PORTAL_GATE("太虚阵门", "門"),
    THUNDER_CHAIN("导电雷链", "電")
}

data class BattlefieldObstacleSpec(
    val x: Float,
    val y: Float,
    val radius: Float,
    val label: String
)

data class BattlefieldHazardSpec(
    val type: BattlefieldHazardType,
    val label: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val targetX: Float = 500f,
    val targetY: Float = 310f
)

data class BattlefieldRealm(
    val id: String,
    val name: String,
    val subtitle: String,
    val sealGlyph: String,
    val primaryElement: SpiritElement,
    val secondaryElement: SpiritElement,
    val mechanismTitle: String,
    val mechanismDesc: String,
    val elementBuffDesc: String,
    val ambientCurrentVx: Float = 0f,
    val ambientCurrentVy: Float = 0f,
    val gravityPullStrength: Float = 0f,
    val dodgeBonus: Float = 0f,
    val manaRegenMultiplier: Float = 1.0f,
    val obstacles: List<BattlefieldObstacleSpec>,
    val hazards: List<BattlefieldHazardSpec>
)

enum class RelicEffectType(val label: String) {
    EXTRA_SWORD_BOLT("剑气分影"),
    OPENING_AEGIS_SHIELD("混沌金钟"),
    VAMPIRIC_LEECH("百草汲灵"),
    NIRVANA_REBIRTH("五彩涅槃"),
    DOMAIN_EXPANSION("社稷扩域"),
    MANA_HARMONY("天音回灵"),
    SEAL_CRUSH("真言镇岳"),
    MIRROR_REFLECT("破妄反震")
}

data class AncientRelic(
    val id: String,
    val name: String,
    val subtitle: String,
    val sealGlyph: String,
    val element: SpiritElement,
    val rarity: SpiritRarity,
    val effectType: RelicEffectType,
    val affixTitle: String,
    val affixDesc: String,
    val bonusAtkPct: Float = 0f,
    val bonusHpPct: Float = 0f,
    val bonusShieldPct: Float = 0f,
    val lifestealPct: Float = 0f,
    val extraProjectiles: Int = 0,
    val manaRegenBonus: Float = 0f,
    val forgeCostStones: Int = 180
) {
    val title: String get() = subtitle
    val passiveDesc: String get() = affixDesc
    val forgeCost: Int get() = forgeCostStones
}

data class ShanHaiWorldBoss(
    val id: String,
    val name: String,
    val title: String,
    val sealGlyph: String,
    val element: SpiritElement,
    val baseHp: Int,
    val baseAtk: Int,
    val baseDef: Int,
    val preferredRealmId: String,
    val signatureSkillName: String,
    val signatureSkillDesc: String,
    val dropRelicId: String,
    val dropRelicName: String,
    val bountySpiritStones: Int,
    val companionSpirit: SpiritPet
) {
    val bossName: String get() = name
    val specialMechanic: String get() = "$signatureSkillName · $signatureSkillDesc"
    val rewardStones: Int get() = bountySpiritStones
    val rewardRelicId: String get() = dropRelicId
    val baseSpiritId: String get() = companionSpirit.id
    val hpMultiplier: Float get() = 1.65f
}


