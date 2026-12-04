package com.example.ui.screens.arena

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AgentDoctrineEntity
import com.example.data.local.AutonomousLogEntity
import com.example.data.local.DefaultSpiritsData
import com.example.data.model.ElementalComboSkill
import com.example.data.model.SpiritPet
import com.example.ui.components.ElementBadge
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.CinnabarTertiary
import com.example.ui.theme.ElementThunder
import com.example.ui.theme.ElementWater
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkSurfaceVariant
import com.example.ui.theme.JadeLight
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun DivineSkillAndComboSection(
    blueSpirit: SpiritPet,
    redSpirit: SpiritPet,
    comboSkills: List<ElementalComboSkill>,
    onTriggerCombo: (ElementalComboSkill) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Active Fighters' 4-Tier Divine Skills (四阶本命神通与法则灵域)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.dp, InkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📜 交战灵兽四阶本命神通与法则灵域",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                listOf(
                    blueSpirit to JadeLight,
                    redSpirit to CinnabarLight
                ).forEach { (spirit, sideColor) ->
                    Text(
                        text = "【${spirit.name} · ${spirit.title}】(${spirit.element.title})",
                        color = sideColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    spirit.divineSkills.forEach { skill ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(InkSurfaceVariant)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CinnabarTertiary.copy(alpha = 0.28f))
                                    .border(1.dp, GoldLight, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = skill.sealGlyph,
                                    color = GoldLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = GoldSecondary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = skill.type,
                                            color = GoldLight,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = skill.name,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = JadePrimary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = skill.pattern.label,
                                            color = JadeLight,
                                            fontSize = 8.sp,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = skill.description,
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. All 6 Five-Element Bond Combo Ultimates
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "☯️ 山海五行羁绊合击绝学录（点击立即在3D沙盘施放）",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                comboSkills.forEach { combo ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            (combo.elements.firstOrNull()?.color ?: GoldSecondary).copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onTriggerCombo(combo) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CinnabarTertiary.copy(alpha = 0.35f))
                                            .border(1.dp, GoldLight, RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = combo.sealGlyph,
                                            color = GoldLight,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = combo.name,
                                            color = GoldLight,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${combo.subtitle} · 轨迹：${combo.pattern.label}",
                                            color = JadeLight,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldDark
                                ) {
                                    Text(
                                        text = "引动法印",
                                        color = InkBlack,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = combo.description,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LeaderboardSection(
    doctrines: List<AgentDoctrineEntity>,
    allSpirits: List<SpiritPet>,
    onSelectSpiritForDuel: (SpiritPet) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        doctrines.forEachIndexed { index, doc ->
            val spirit = DefaultSpiritsData.spiritById[doc.spiritId]
                ?: allSpirits.find { it.id == doc.spiritId }
                ?: return@forEachIndexed
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onSelectSpiritForDuel(spirit) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, if (index < 3) GoldSecondary.copy(alpha = 0.5f) else InkBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (index < 3) GoldSecondary.copy(alpha = 0.25f) else InkSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                color = if (index < 3) GoldLight else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    ShanHaiSpiritPortrait(
                        spirit = spirit,
                        size = 40.dp,
                        isMutated = doc.generation >= 4,
                        showSealStamp = true
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = spirit.name,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            ElementBadge(element = spirit.element, showLabel = false)
                            Text(
                                text = "Gen.${doc.generation}",
                                color = JadeLight,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "${doc.doctrineTitle} · ${doc.wins}胜 ${doc.losses}负 (胜率 ${doc.winRatePercent}%)",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ELO ${doc.eloRating}",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "点击登台 ➔",
                            color = JadeLight,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AutonomousLogSection(
    logs: List<AutonomousLogEntity>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (logs.isEmpty()) {
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant)
            ) {
                Text(
                    text = "天道自运行正在采集首轮演化与秘境日志...",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            logs.forEach { log ->
                val badgeColor = when (log.category) {
                    "演武进化" -> CinnabarLight
                    "天机收摄" -> JadeLight
                    "造化育灵" -> ElementThunder
                    "秘境远游" -> GoldLight
                    else -> ElementWater
                }
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                    border = BorderStroke(1.dp, InkBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = badgeColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = log.category,
                                    color = badgeColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = log.title,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = log.detail,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}
