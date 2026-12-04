package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.data.model.SpiritRarity
import com.example.domain.arena.AutopilotStats
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AutopilotPulseBar(
    stats: AutopilotStats,
    spiritStones: Int,
    onToggleAutopilot: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenArenaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("autopilot_pulse_bar"),
        color = InkSurfaceVariant,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            if (stats.isEnabled) JadePrimary.copy(alpha = 0.16f) else CinnabarTertiary.copy(alpha = 0.12f),
                            InkSurfaceVariant,
                            GoldSecondary.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status indicator + Play/Pause button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(InkCard)
                        .border(
                            1.dp,
                            if (stats.isEnabled) JadePrimary.copy(alpha = 0.6f) else InkBorder,
                            RoundedCornerShape(20.dp)
                        )
                        .clickable(role = Role.Button, onClick = onToggleAutopilot)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("btn_toggle_autopilot")
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (stats.isEnabled) JadeLight else CinnabarLight)
                    )
                    Text(
                        text = if (stats.isEnabled) "天道自治·运行中" else "天道自治·已暂停",
                        color = if (stats.isEnabled) JadeLight else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (stats.isEnabled) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "切换自治开关",
                        tint = if (stats.isEnabled) JadeLight else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Counters & Speed Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = InkCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onCycleSpeed)
                            .testTag("btn_autopilot_speed")
                    ) {
                        Text(
                            text = "⚡ ${stats.speedMultiplier}x 演化",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = InkCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
                    ) {
                        Text(
                            text = "💎 $spiritStones",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Live Autonomous Ticker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(InkBlack.copy(alpha = 0.55f))
                    .clickable(role = Role.Button, onClick = onOpenArenaClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🤖",
                        fontSize = 11.sp
                    )
                    Text(
                        text = stats.latestActionTicker,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "演武:${stats.totalArenaMatches} | 收宠:${stats.totalAutoCaptures} | 育灵:${stats.totalAutoBreeds}",
                    color = TextTertiary,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        // Subtle gilded ink hairline separator at bottom of AutopilotPulseBar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            GoldSecondary.copy(alpha = 0.55f),
                            JadePrimary.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
fun ElementBadge(
    element: SpiritElement,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, element.color.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
        color = element.color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(element.color)
            )
            if (showLabel) {
                Text(
                    text = "${element.glyph} · ${element.title}",
                    color = element.color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = element.glyph,
                    color = element.color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun RarityBadge(rarity: SpiritRarity, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, rarity.color.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
        color = rarity.color.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "★".repeat(rarity.stars),
                color = rarity.color,
                fontSize = 10.sp
            )
            Text(
                text = rarity.title,
                color = rarity.color,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CelestialBanner(
    celestialState: WanlingViewModel.CelestialState,
    spiritStones: Int,
    onCycleWeather: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val weatherType = resolveWeatherFromCelestial(celestialState)
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "celestial_banner_weather")
    val weatherProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 3800, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "banner_weather_prog"
    )
    val continuousPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 7200, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "banner_weather_phase"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("celestial_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    celestialState.elementAffinity.color.copy(alpha = 0.55f),
                    GoldSecondary.copy(alpha = 0.38f),
                    InkBorder
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            celestialState.elementAffinity.color.copy(alpha = 0.24f),
                            InkSurfaceVariant.copy(alpha = 0.92f),
                            InkBlack.copy(alpha = 0.88f)
                        )
                    )
                )
        ) {
            // Miniature Celestial Weather, Light Shafts & Gold-Flecked Ink-Wash Canvas inside the Banner
            Canvas(modifier = Modifier.matchParentSize()) {
                val continuousPhase = continuousPhaseState.value
                val weatherProgress = weatherProgressState.value
                drawXuanPaperInkWashFilter(
                    primaryAccent = weatherType.primaryColor,
                    secondaryAccent = GoldSecondary,
                    skyTint = weatherType.skyTint,
                    phase = continuousPhase
                )
                drawCelestialLightShafts(
                    accentColor = weatherType.primaryColor,
                    secondaryColor = GoldLight,
                    phase = continuousPhase
                )
                drawMiniatureWeatherField(
                    weatherType = weatherType,
                    progress = weatherProgress,
                    phase = continuousPhase,
                    densityMultiplier = 0.72f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        // Spinning Canvas Taiji & Bagua Astrolabe Emblem
                        CelestialTaijiEmblem(
                            accentColor = celestialState.elementAffinity.color,
                            size = 38.dp
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = celestialState.shichen,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "• ${celestialState.weather}",
                                    color = celestialState.elementAffinity.color,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "微缩天象：${weatherType.poeticTag}",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onCycleWeather != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = InkCardElevated.copy(alpha = 0.92f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    celestialState.elementAffinity.color.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(role = Role.Button) { onCycleWeather() }
                                    .testTag("btn_cycle_celestial_weather")
                            ) {
                                Text(
                                    text = "流转天时",
                                    color = celestialState.elementAffinity.color,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = InkCard.copy(alpha = 0.92f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "💎", fontSize = 12.sp)
                                Text(
                                    text = "$spiritStones",
                                    color = GoldLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "灵石",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // 6-Shichen Celestial Cycle Progress Indicator Strip (六合时辰天道流转刻度)
                val shichenNodes = listOf(
                    "子·水" to SpiritElement.WATER,
                    "寅·木" to SpiritElement.WOOD,
                    "午·火" to SpiritElement.FIRE,
                    "未·土" to SpiritElement.EARTH,
                    "酉·金" to SpiritElement.METAL,
                    "戌·雷" to SpiritElement.THUNDER
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    shichenNodes.forEach { (label, elem) ->
                        val active = elem == celestialState.elementAffinity
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) elem.color.copy(alpha = 0.24f) else InkBlack.copy(alpha = 0.42f),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (active) 1.dp else 0.5.dp,
                                color = if (active) elem.color.copy(alpha = 0.85f) else InkBorder.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = label,
                                color = if (active) elem.color else TextTertiary,
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Normal,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(vertical = 2.5.dp)
                                    .wrapContentWidth(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(InkBlack.copy(alpha = 0.58f))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "天道加护",
                            tint = GoldLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = celestialState.bonusDescription,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${celestialState.elementAffinity.glyph}行当令",
                        color = GoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SpiritCard(
    spirit: SpiritPet,
    isCaptured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCelestialMatched: Boolean = false
) {
    val staticPhase = remember(spirit.id) { ((spirit.id.hashCode() and 0xFF) / 40f) }

    Card3DTiltParallaxContainer(
        modifier = modifier.fillMaxWidth(),
        accentColor = if (isCelestialMatched) GoldLight else spirit.element.color,
        ambientPhase = staticPhase
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("spirit_card_${spirit.id}")
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isCaptured) InkCard.copy(alpha = 0.92f) else InkSurfaceVariant.copy(alpha = 0.82f)
            ),
            border = androidx.compose.foundation.BorderStroke(
                width = if (isCelestialMatched) 1.3.dp else 1.dp,
                brush = Brush.horizontalGradient(
                    when {
                        isCelestialMatched -> listOf(GoldLight.copy(alpha = 0.75f), spirit.element.color.copy(alpha = 0.65f), JadePrimary.copy(alpha = 0.6f))
                        isCaptured -> listOf(JadePrimary.copy(alpha = 0.52f), spirit.element.color.copy(alpha = 0.35f), InkBorder)
                        else -> listOf(InkBorder, spirit.element.color.copy(alpha = 0.25f), InkBorder)
                    }
                )
            )
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
            // Card-level Ink-Wash Edge Diffusion Filter & Rarity Spine (static phase avoids N*60fps list redraws)
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCardInkWashDiffusion(
                    elementColor = spirit.element.color,
                    rarityColor = spirit.rarity.color,
                    isCaptured = isCaptured,
                    isCelestialMatched = isCelestialMatched,
                    phase = staticPhase
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ShanHaiSpiritPortrait(
                        spirit = spirit,
                        size = 64.dp,
                        isMutated = false,
                        showSealStamp = true,
                        animated = false
                    )
                    if (isCaptured) {
                        Surface(
                            shape = CircleShape,
                            color = JadePrimary,
                            modifier = Modifier
                                .offset(x = 2.dp, y = 2.dp)
                                .size(17.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "已收录",
                                    tint = InkBlack,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = spirit.name,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        RarityBadge(rarity = spirit.rarity)
                        if (isCelestialMatched) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = GoldSecondary.copy(alpha = 0.22f),
                                border = androidx.compose.foundation.BorderStroke(0.6.dp, GoldLight.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "天时契合",
                                    color = GoldLight,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${spirit.title} · 📍${spirit.realm}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElementBadge(element = spirit.element, showLabel = true)
                        Text(
                            text = "战力: ${spirit.totalCombatPower}",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isCaptured) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = JadePrimary.copy(alpha = 0.18f),
                            border = androidx.compose.foundation.BorderStroke(0.6.dp, JadeLight.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "已开谱",
                                color = JadeLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = InkBlack.copy(alpha = 0.65f),
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, TextTertiary)
                        ) {
                            Text(
                                text = "浓墨未开",
                                color = TextTertiary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "查看详情",
                        tint = if (isCelestialMatched) GoldLight else TextTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            }
        }
    }
}

/**
 * Bespoke Shan Hai Jing (山海经) Dark-Gold Heavy-Color Ink Wash & Cinnabar Gilded Portrait
 * Renders an intricate multi-layered Gongbi (工笔重彩描金) illustration for each of the spirits.
 * Set [animated] to true only for single featured/hero portraits; list thumbnails default to false
 * to avoid launching N concurrent 60fps infinite transitions inside LazyColumn.
 */
@Composable
fun ShanHaiSpiritPortrait(
    spirit: SpiritPet,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    isMutated: Boolean = false,
    showSealStamp: Boolean = false,
    animated: Boolean = false
) {
    val cornerRadius = (size.value * 0.22f).dp
    val borderColor = if (isMutated) CinnabarLight else spirit.rarity.color
    val divineRes = resolveDivineFigurineDrawable(spirit)

    val animPhaseState = if (animated) {
        val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "portrait_aura_${spirit.id}")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI.toFloat()),
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 7200,
                    easing = androidx.compose.animation.core.LinearEasing
                )
            ),
            label = "portrait_phase"
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF040406))
            .border(
                width = if (isMutated || divineRes != null) 1.7.dp else 1.4.dp,
                brush = Brush.linearGradient(
                    colors = if (isMutated) {
                        listOf(CinnabarLight, ElementThunder, GoldLight, CinnabarLight)
                    } else if (divineRes != null) {
                        listOf(GoldLight, spirit.element.color, GoldDark, GoldLight)
                    } else {
                        listOf(GoldLight.copy(alpha = 0.92f), borderColor.copy(alpha = 0.78f), GoldDark.copy(alpha = 0.92f))
                    }
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .testTag("shanhai_portrait_${spirit.id}")
    ) {
        if (divineRes != null) {
            // Ultra-HD Museum Studio Collectible Figurine Portrait (五大核心神兽)
            StudioMuseumFigurineComposable(
                drawableRes = divineRes,
                spirit = spirit,
                isMutated = isMutated,
                tiltYawProvider = { animPhaseState?.let { sin(it.value) * 6.5f } ?: 0f },
                tiltPitchProvider = { animPhaseState?.let { cos(it.value * 0.75f) * 3.5f } ?: 0f },
                zoomScaleProvider = { 1.08f },
                hoverOffsetYProvider = { 0f },
                spotlightPhaseProvider = { animPhaseState?.value ?: 0f },
                spotlightEnabled = animated,
                isCompactPortrait = true,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle curved museum showcase glass sheen at top edge
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent)
                    ),
                    topLeft = Offset(this.size.width * 0.14f, this.size.height * 0.03f),
                    size = Size(this.size.width * 0.72f, this.size.height * 0.20f)
                )
            }
        } else {
            // Refined Multi-Layer Carved Nephrite-Jade & 24K Gold Bas-Relief Portrait (其余17只灵兽/魔神)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val animPhase = animPhaseState?.value ?: 0f
                val w = this.size.width
                val h = this.size.height
                val accent = if (isMutated) CinnabarLight else spirit.element.color

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.34f),
                            GoldSecondary.copy(alpha = 0.14f),
                            InkSurface.copy(alpha = 0.96f),
                            InkBlack
                        ),
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = maxOf(w, h) * 0.78f
                    )
                )
                val miniCam = Camera3DState(
                    yawRad = sin(animPhase) * 0.24f,
                    pitchRad = 0.18f + cos(animPhase * 0.8f) * 0.06f,
                    zoom = 1.0f,
                    fovDistance = 4.6f
                )
                drawSpiritFigurine3D(
                    spirit = spirit,
                    camera = miniCam,
                    viewportCenter = Offset(w * 0.5f, h * 0.51f),
                    unitPixels = minOf(w, h) * 0.44f,
                    animPhase = animPhase,
                    isMutated = isMutated,
                    detailLevel = FigurineDetailLevel.PORTRAIT_RELIEF
                )
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent)
                    ),
                    topLeft = Offset(w * 0.14f, h * 0.04f),
                    size = Size(w * 0.72f, h * 0.20f)
                )
            }
        }

        // Traditional Cinnabar Seal Stamp (朱砂古篆印)
        if (showSealStamp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isMutated) ElementThunder.copy(alpha = 0.92f) else CinnabarTertiary.copy(alpha = 0.92f))
                    .border(0.7.dp, GoldLight.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 2.5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (isMutated) "异" else spirit.element.glyph,
                    color = TextPrimary,
                    fontSize = (size.value * 0.13f).coerceIn(7f, 11f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (size.value * 0.14f).coerceIn(8f, 12f).sp
                )
            }
        }
    }
}

