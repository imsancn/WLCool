package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritPet
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpiritDetailBottomSheet(
    spirit: SpiritPet,
    isCaptured: Boolean,
    celestialState: WanlingViewModel.CelestialState,
    spiritStones: Int,
    onDismiss: () -> Unit,
    onAttemptCapture: (Boolean) -> Unit,
    captureRitualState: WanlingViewModel.CaptureRitualState? = null,
    onCycleWeather: () -> Unit = {}
) {
    var previewMutatedForm by rememberSaveable(spirit.id) { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeRitual = captureRitualState?.takeIf { it.spiritId == spirit.id }
    val isRitualRunning = activeRitual?.isRunning == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = InkBlack,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = GoldSecondary.copy(alpha = 0.6f))
        }
    ) {
        val touchRipples = remember { mutableStateListOf<TouchInkRipple>() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .observeInkRipples { pos ->
                    val now = System.currentTimeMillis()
                    touchRipples.removeAll { now - it.createdAtMs > 1400L }
                    touchRipples.add(TouchInkRipple(position = pos, createdAtMs = now))
                    if (touchRipples.size > 6) {
                        touchRipples.removeAt(0)
                    }
                }
        ) {
            // Full-Modal Xuan-Paper Ink-Wash Diffusion & Dual-Linked Miniature Weather Backdrop
            ShanHaiInkWeatherBackdrop(
                celestialState = celestialState,
                focusedSpirit = spirit,
                captureRitualState = activeRitual,
                touchRipples = touchRipples,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Shan Hai Jing Dark-Gold Heavy-Color Ink Scroll Hero Portrait + Weather + Vortex Ritual
                ShanHaiSpiritHeroScroll(
                    spirit = spirit,
                    isMutated = previewMutatedForm,
                    onToggleMutatedPreview = { previewMutatedForm = !previewMutatedForm },
                    celestialState = celestialState,
                    captureRitualState = activeRitual
                )

                // Live Capture Ritual Stage Banner (结印收摄漩涡仪式动态横幅)
                if (activeRitual != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capture_ritual_status_card"),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (activeRitual.isRunning) {
                                InkCardElevated.copy(alpha = 0.95f)
                            } else if (activeRitual.isSuccess) {
                                JadeContainer.copy(alpha = 0.92f)
                            } else {
                                CinnabarContainer.copy(alpha = 0.92f)
                            }
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.2.dp,
                            when {
                                activeRitual.isRunning -> GoldLight
                                activeRitual.isSuccess -> JadeLight
                                else -> CinnabarLight
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeRitual.stageLabel,
                                color = if (activeRitual.isSuccess || activeRitual.isRunning) GoldLight else CinnabarLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { activeRitual.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = when {
                                    activeRitual.isRunning -> GoldLight
                                    activeRitual.isSuccess -> JadePrimary
                                    else -> CinnabarTertiary
                                },
                                trackColor = InkBlack
                            )
                        }
                    }
                }

                // Dual-Linked Miniature Weather & Realm Micro-Climate Observation Card
                MiniatureWeatherResonanceCard(
                    spirit = spirit,
                    celestialState = celestialState,
                    onCycleWeather = onCycleWeather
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
                    colors = CardDefaults.cardColors(containerColor = InkCard.copy(alpha = 0.9f)),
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
                ScrollSectionHeader(title = "五行天道属性", accentColor = spirit.element.color)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AttributeRow("气血 (HP)", spirit.baseHp, 6000, JadeLight)
                    AttributeRow("法攻 (ATK)", spirit.baseAtk, 600, CinnabarLight)
                    AttributeRow("御甲 (DEF)", spirit.baseDef, 600, GoldLight)
                    AttributeRow("身法 (SPD)", spirit.baseSpd, 500, ElementWater)
                    AttributeRow("灵慧 (SP)", spirit.baseSpiritualPower, 600, ElementThunder)
                }

                // Divine Skills (4-Tier Innate Divine Skills + Law Domain + SealGlyph)
                ScrollSectionHeader(title = "四阶本命神通与法则灵域", accentColor = GoldLight)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    spirit.divineSkills.forEach { skill ->
                        val isDomain = skill.type == "法则灵域"
                        val isUltimate = skill.type == "本命绝技"
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant.copy(alpha = 0.9f)),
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
                ScrollSectionHeader(title = "山海仙传典籍", accentColor = JadeLight)
                Text(
                    text = spirit.lore,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(InkSurfaceVariant.copy(alpha = 0.88f))
                        .border(0.8.dp, InkBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                )

                // Evolution Path
                ScrollSectionHeader(title = "进阶与变异推演", accentColor = CinnabarLight)
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant.copy(alpha = 0.88f)),
                    border = BorderStroke(0.8.dp, InkBorder.copy(alpha = 0.8f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            HorizontalDivider(color = InkBorder)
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

                // Capture action buttons with Ritual feedback
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onAttemptCapture(false) },
                        enabled = !isRitualRunning,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("btn_capture_normal"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InkCardElevated,
                            disabledContainerColor = InkSurfaceVariant
                        ),
                        border = BorderStroke(1.2.dp, JadeLight.copy(alpha = 0.85f))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isRitualRunning) "墨涡结印中..." else "万象灵葫收服",
                                color = JadeLight,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = "消耗 100 灵石 · 水墨聚阵", color = TextSecondary, fontSize = 10.sp)
                        }
                    }

                    Button(
                        onClick = { onAttemptCapture(true) },
                        enabled = !isRitualRunning,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("btn_capture_master"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldDark,
                            disabledContainerColor = InkSurfaceVariant
                        ),
                        border = BorderStroke(1.2.dp, GoldLight.copy(alpha = 0.9f))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isRitualRunning) "九天镇灵中..." else "九天锁灵阵收摄",
                                color = if (isRitualRunning) GoldLight else InkBlack,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "消耗 300 灵石 · 天象引雷",
                                color = if (isRitualRunning) TextSecondary else InkBlack.copy(alpha = 0.8f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollSectionHeader(
    title: String,
    accentColor: Color = GoldLight
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Text(
            text = "【$title】",
            color = TextPrimary,
            fontSize = 14.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
fun AttributeRow(label: String, value: Int, max: Int, color: Color) {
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
