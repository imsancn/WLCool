package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritPet
import com.example.data.model.SpiritRarity
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpiritDetailBottomSheet(
    spirit: SpiritPet,
    isCaptured: Boolean,
    celestialState: WanlingViewModel.CelestialState,
    spiritStones: Int,
    onDismiss: () -> Unit,
    onAttemptCapture: (Boolean) -> Unit
) {
    var previewMutatedForm by remember(spirit.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = InkSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = InkBorder)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Shan Hai Jing Dark-Gold Heavy-Color Ink Scroll Hero Portrait
            ShanHaiSpiritHeroScroll(
                spirit = spirit,
                isMutated = previewMutatedForm,
                onToggleMutatedPreview = { previewMutatedForm = !previewMutatedForm }
            )

            // Element & Rarity Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ElementBadge(element = spirit.element)
                    RarityBadge(rarity = spirit.rarity)
                }
                Text(
                    text = if (previewMutatedForm) "状态：造化异化真身" else "状态：山海原典法相",
                    color = if (previewMutatedForm) CinnabarLight else GoldLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Combat power banner
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "天道综合战力评分", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = "${spirit.totalCombatPower}",
                            color = GoldLight,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCaptured) JadePrimary.copy(alpha = 0.2f) else InkSurfaceVariant
                    ) {
                        Text(
                            text = if (isCaptured) "✓ 已收录入万灵谱" else "未收录",
                            color = if (isCaptured) JadeLight else TextTertiary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Attributes
            Text(text = "【五行天道属性】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AttributeRow("气血 (HP)", spirit.baseHp, 6000, JadeLight)
                AttributeRow("法攻 (ATK)", spirit.baseAtk, 600, CinnabarLight)
                AttributeRow("御甲 (DEF)", spirit.baseDef, 600, GoldLight)
                AttributeRow("身法 (SPD)", spirit.baseSpd, 500, ElementWater)
                AttributeRow("灵慧 (SP)", spirit.baseSpiritualPower, 600, ElementThunder)
            }

            // Divine Skills (4-Tier Innate Divine Skills + Law Domain + SealGlyph)
            Text(text = "【四阶本命神通与法则灵域】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                spirit.divineSkills.forEach { skill ->
                    val isDomain = skill.type == "法则灵域"
                    val isUltimate = skill.type == "本命绝技"
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = when {
                                isDomain -> spirit.element.color.copy(alpha = 0.55f)
                                isUltimate -> GoldSecondary.copy(alpha = 0.55f)
                                else -> InkBorder
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Ancient Seal-Script Cinnabar Stamp
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(InkBlack)
                                    .border(1.5.dp, CinnabarLight, RoundedCornerShape(7.dp))
                                    .padding(2.dp)
                                    .border(0.8.dp, GoldLight.copy(alpha = 0.8f), RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = skill.sealGlyph,
                                    color = GoldLight,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (isDomain) CinnabarTertiary.copy(alpha = 0.28f) else GoldSecondary.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = skill.type,
                                                color = if (isDomain) CinnabarLight else GoldLight,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = skill.name,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = JadePrimary.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = skill.pattern.label,
                                            color = JadeLight,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = skill.description,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "弹道形态：${skill.pattern.badgeDesc}",
                                        color = GoldLight.copy(alpha = 0.85f),
                                        fontSize = 9.sp
                                    )
                                    if (skill.manaCost > 0) {
                                        Text(
                                            text = "消耗 ${skill.manaCost}灵气 · CD ${skill.cooldownTurns}回合",
                                            color = TextTertiary,
                                            fontSize = 9.sp
                                        )
                                    } else {
                                        Text(text = "被动血脉常驻", color = JadeLight, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Lore
            Text(text = "【山海仙传典籍】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                text = spirit.lore,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(InkSurfaceVariant)
                    .padding(12.dp)
            )

            // Evolution Path
            Text(text = "【进阶与变异推演】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        spirit.evolutionPath.forEachIndexed { index, stage ->
                            Text(
                                text = stage,
                                color = if (index == spirit.evolutionPath.lastIndex) GoldLight else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (index == spirit.evolutionPath.lastIndex) FontWeight.Bold else FontWeight.Normal
                            )
                            if (index < spirit.evolutionPath.lastIndex) {
                                Text(text = "➔", color = TextTertiary, fontSize = 10.sp)
                            }
                        }
                    }
                    if (spirit.mutationVariantName != null) {
                        Divider(color = InkBorder)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "极品异化:", color = CinnabarLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(text = spirit.mutationVariantName, color = TextPrimary, fontSize = 11.sp)
                        }
                        spirit.mutationVariantDesc?.let {
                            Text(text = it, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }

            // Spawn Location & Condition
            Text(text = "【寻宠秘境与天象】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(InkSurfaceVariant)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "📍 仙山秘境:", color = TextTertiary, fontSize = 11.sp)
                    Text(text = spirit.realm, color = TextPrimary, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "⛅ 出没天象:", color = TextTertiary, fontSize = 11.sp)
                    Text(text = spirit.spawnCondition, color = GoldLight, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "🎯 当前时辰契合:", color = TextTertiary, fontSize = 11.sp)
                    val matched = spirit.element == celestialState.elementAffinity
                    Text(
                        text = if (matched) "大契合！捕获率 +25%" else "普通出没",
                        color = if (matched) JadeLight else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (matched) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            // Capture action buttons
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onAttemptCapture(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_capture_normal"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = InkCardElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JadePrimary)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "万象灵葫收服", color = JadeLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(text = "消耗 100 灵石", color = TextSecondary, fontSize = 10.sp)
                    }
                }

                Button(
                    onClick = { onAttemptCapture(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_capture_master"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "九天锁灵阵收摄", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(text = "消耗 300 灵石 · 胜率飙升", color = InkBlack.copy(alpha = 0.8f), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AttributeRow(label: String, value: Int, max: Int, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.width(70.dp))
        LinearProgressIndicator(
            progress = { (value.toFloat() / max).coerceIn(0.1f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = InkBorder
        )
        Text(
            text = "$value",
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(36.dp)
        )
    }
}
