package com.example.ui.screens.arena

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AncientRelic
import com.example.data.model.ShanHaiWorldBoss
import com.example.data.model.SpiritPet
import com.example.ui.components.ElementBadge
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.CinnabarTertiary
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkSurfaceVariant
import com.example.ui.theme.JadeLight
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
internal fun WorldBossAndAncientRelicSection(
    blueSpirit: SpiritPet,
    blueEquippedRelic: AncientRelic?,
    worldBosses: List<ShanHaiWorldBoss>,
    activeBoss: ShanHaiWorldBoss?,
    bossRaidStage: Int,
    ancientRelics: List<AncientRelic>,
    unlockedRelics: Map<String, Int>,
    equippedRelicBySpirit: Map<String, String>,
    spiritStones: Int,
    onStartBossRaid: (ShanHaiWorldBoss) -> Unit,
    onExitBossRaid: () -> Unit,
    onForgeRelic: (AncientRelic) -> Unit,
    onEquipRelic: (AncientRelic) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. 👹 山海凶兽劫 · 四凶世界 Boss 讨伐闯关
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.2.dp, CinnabarLight.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "👹 山海凶兽劫 · 第 $bossRaidStage 重讨伐大阵",
                            color = GoldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "挑战饕餮、穷奇、浑沌、梼杌四大凶神，赢取丰厚灵石并直接掉落先天古宝升阶！",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    if (activeBoss != null) {
                        OutlinedButton(
                            onClick = onExitBossRaid,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("退出讨伐", color = CinnabarLight, fontSize = 10.sp)
                        }
                    }
                }

                worldBosses.forEach { boss ->
                    val isCurrentBoss = activeBoss?.id == boss.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrentBoss) CinnabarTertiary.copy(alpha = 0.25f) else InkSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrentBoss) GoldLight else CinnabarTertiary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = boss.bossName,
                                        color = GoldLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = boss.title,
                                        color = CinnabarLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "凶威机制：${boss.specialMechanic}",
                                    color = TextPrimary,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "首通悬赏：+${boss.rewardStones} 灵石 & 掉落古宝升阶",
                                    color = JadeLight,
                                    fontSize = 9.sp
                                )
                            }
                            Button(
                                onClick = { onStartBossRaid(boss) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrentBoss) GoldLight else CinnabarTertiary,
                                    contentColor = if (isCurrentBoss) InkBlack else GoldLight
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("btn_boss_raid_${boss.id}")
                            ) {
                                Text(
                                    text = if (isCurrentBoss) "⚔️ 讨伐激战中" else "讨伐凶神",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 🏺 山海古宝阁 · 本命法宝锻造与词条装配
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.2.dp, GoldSecondary.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🏺 山海古宝阁 · 本命法宝祭炼与装配",
                            color = GoldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "当前出战：【${blueSpirit.name}】 · 已佩古宝：${blueEquippedRelic?.name ?: "未佩戴"}",
                            color = JadeLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "灵石 $spiritStones",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                ancientRelics.forEach { relic ->
                    val lv = unlockedRelics[relic.id] ?: 0
                    val isMaxLevel = lv >= 10
                    val isEquipped = equippedRelicBySpirit[blueSpirit.id] == relic.id
                    val upgradeCost = if (lv == 0) relic.forgeCost else (relic.forgeCost * 0.75f * (lv + 1)).roundToInt()

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEquipped) JadePrimary.copy(alpha = 0.18f) else InkSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isEquipped) JadeLight else relic.element.color.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(InkBlack)
                                        .border(1.2.dp, GoldLight, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = relic.sealGlyph,
                                        color = GoldLight,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (lv > 0) "${relic.name} +$lv" else "${relic.name} (未炼制)",
                                            color = GoldLight,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        ElementBadge(element = relic.element)
                                    }
                                    Text(
                                        text = relic.passiveDesc,
                                        color = TextPrimary,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = relic.title,
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { onForgeRelic(relic) },
                                    enabled = !isMaxLevel,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldSecondary,
                                        contentColor = InkBlack,
                                        disabledContainerColor = InkBlack,
                                        disabledContentColor = GoldLight
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(26.dp)
                                        .testTag("btn_forge_${relic.id}")
                                ) {
                                    Text(
                                        text = when {
                                            isMaxLevel -> "已圆满 +10"
                                            lv == 0 -> "炼制($upgradeCost)"
                                            else -> "升阶($upgradeCost)"
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (lv > 0) {
                                    OutlinedButton(
                                        onClick = { onEquipRelic(relic) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .height(24.dp)
                                            .testTag("btn_equip_${relic.id}")
                                    ) {
                                        Text(
                                            text = if (isEquipped) "✓ 已佩戴" else "佩戴此宝",
                                            color = if (isEquipped) JadeLight else GoldLight,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
