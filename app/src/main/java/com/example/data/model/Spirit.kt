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

data class DivineSkill(
    val name: String,
    val type: String, // "主动神通", "被动血脉", "本命绝技"
    val manaCost: Int,
    val cooldownTurns: Int,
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
