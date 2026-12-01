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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.data.model.SpiritRarity
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AutopilotPulseBar(
    stats: WanlingViewModel.AutopilotStats,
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
                        .clickable(onClick = onToggleAutopilot)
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
                            .clickable(onClick = onCycleSpeed)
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
                    .clickable(onClick = onOpenArenaClick)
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
    val weatherProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 3800, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "banner_weather_prog"
    )
    val continuousPhase by infiniteTransition.animateFloat(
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
                                    .clickable { onCycleWeather() }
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
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "card_ink_${spirit.id}")
    val cardInkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 6400, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "card_ink_phase"
    )
    val realmClimate = resolveRealmMicroClimate(spirit)

    Card3DTiltParallaxContainer(
        modifier = modifier.fillMaxWidth(),
        accentColor = if (isCelestialMatched) GoldLight else spirit.element.color,
        ambientPhase = cardInkPhase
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
            // Card-level Ink-Wash Edge Diffusion Filter, Rarity Spine, Shimmer Sweep & Realm Micro-Weather
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCardInkWashDiffusion(
                    elementColor = spirit.element.color,
                    rarityColor = spirit.rarity.color,
                    isCaptured = isCaptured,
                    isCelestialMatched = isCelestialMatched,
                    phase = cardInkPhase
                )
                drawRealmMicroClimateOverlay(
                    climate = realmClimate,
                    progress = (cardInkPhase / (2f * PI.toFloat())).coerceIn(0f, 1f),
                    phase = cardInkPhase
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
                        showSealStamp = true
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
 * Renders an intricate multi-layered Gongbi (工笔重彩描金) illustration for each of the 16 spirits
 * with subtle breathing astrolabe & floating spirit-fire animation.
 */
@Composable
fun ShanHaiSpiritPortrait(
    spirit: SpiritPet,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    isMutated: Boolean = false,
    showSealStamp: Boolean = false
) {
    val cornerRadius = (size.value * 0.22f).dp
    val borderColor = if (isMutated) CinnabarLight else spirit.rarity.color
    val divineRes = resolveDivineFigurineDrawable(spirit)

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "portrait_aura_${spirit.id}")
    val animPhase by infiniteTransition.animateFloat(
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
                tiltYawDeg = sin(animPhase) * 6.5f,
                tiltPitchDeg = cos(animPhase * 0.75f) * 3.5f,
                zoomScale = 1.08f,
                hoverOffsetYPx = 0f,
                spotlightPhase = animPhase,
                spotlightEnabled = true,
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

/**
 * Large Horizontal Museum-Grade 3D Figurine Showcase Stage for SpiritDetailBottomSheet & Capture Rituals.
 * Features 5-layer Z-depth compositing:
 * 1. Xuan-paper ink-wash studio backdrop, volumetric god-rays, parallax mountains & dual-linked weather
 * 2. Real-time 3D Carved Rosewood & Jade Turntable Pedestal + Back-half 3D Halo & Capture Vortex
 * 3. Ultra-HD Photorealistic Collectible Statue (5 Divine Beasts) OR Multi-Layer Carved Jade-Gold Relief (17 Others)
 * 4. Dynamic Studio Spotlight Sweep & 3D Perspective Drag Tilt + Macro Zoom (0.8x / 1.0x / 1.45x)
 * 5. Front-half 3D Halo & Multi-Ring Capture Vortex genuinely crossing IN FRONT of the figurine!
 */
@Composable
fun ShanHaiSpiritHeroScroll(
    spirit: SpiritPet,
    isMutated: Boolean,
    onToggleMutatedPreview: () -> Unit,
    modifier: Modifier = Modifier,
    celestialState: WanlingViewModel.CelestialState? = null,
    captureRitualState: WanlingViewModel.CaptureRitualState? = null
) {
    val divineRes = resolveDivineFigurineDrawable(spirit)

    // Interactive 3D Tilt-Parallax + Turntable Pedestal Camera State
    var turntableYawRad by remember(spirit.id) { mutableFloatStateOf(0.24f) }
    var targetTiltYawDeg by remember(spirit.id) { mutableFloatStateOf(0f) }
    var targetTiltPitchDeg by remember(spirit.id) { mutableFloatStateOf(0f) }
    var autoShowcase by remember(spirit.id) { mutableStateOf(true) }
    var spotlightEnabled by remember(spirit.id) { mutableStateOf(true) }
    var isDragging by remember { mutableStateOf(false) }
    var zoomIndex by remember(spirit.id) { mutableStateOf(1) } // 0: 0.85x, 1: 1.05x, 2: 1.45x
    val zoomLevels = listOf(0.85f, 1.05f, 1.45f)
    val zoomLabels = listOf("0.8x", "1.0x", "1.45x")

    val smoothZoom by animateFloatAsState(
        targetValue = zoomLevels[zoomIndex],
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "figurine_3d_zoom"
    )

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "hero_scroll_${spirit.id}")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 9000,
                easing = androidx.compose.animation.core.LinearEasing
            )
        ),
        label = "scroll_phase"
    )
    val weatherProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 3600,
                easing = androidx.compose.animation.core.LinearEasing
            )
        ),
        label = "scroll_weather_prog"
    )

    // Smooth continuous turntable pedestal spin when autoShowcase is active (never snaps on touch!)
    androidx.compose.runtime.LaunchedEffect(spirit.id, autoShowcase, isDragging) {
        if (autoShowcase && !isDragging) {
            var lastNanos = androidx.compose.runtime.withFrameNanos { it }
            while (true) {
                androidx.compose.runtime.withFrameNanos { now ->
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    lastNanos = now
                    turntableYawRad += dt * 0.58f
                }
            }
        }
    }

    val effectiveTiltYawDeg by animateFloatAsState(
        targetValue = if (isDragging || !autoShowcase) targetTiltYawDeg else sin(animPhase) * 11f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_tilt_yaw"
    )
    val effectiveTiltPitchDeg by animateFloatAsState(
        targetValue = if (isDragging || !autoShowcase) targetTiltPitchDeg else cos(animPhase * 0.7f) * 5f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_tilt_pitch"
    )

    val realmClimate = resolveRealmMicroClimate(spirit)
    val primaryWeather = celestialState?.let { resolveWeatherFromCelestial(it) }
    val activeRitual = captureRitualState?.takeIf { it.spiritId == spirit.id }
    val vortexPull = if (activeRitual != null && activeRitual.isRunning) {
        (activeRitual.progress / 0.85f).coerceIn(0f, 1f)
    } else 0f

    val camera3D = Camera3DState(
        yawRad = turntableYawRad,
        pitchRad = (0.20f + effectiveTiltPitchDeg * 0.012f).coerceIn(-0.18f, 0.62f),
        zoom = smoothZoom,
        fovDistance = 4.6f
    )
    val reliefCamera3D = Camera3DState(
        yawRad = (effectiveTiltYawDeg * (PI.toFloat() / 180f)) * 1.4f,
        pitchRad = (0.18f + effectiveTiltPitchDeg * 0.014f).coerceIn(-0.18f, 0.56f),
        zoom = smoothZoom,
        fovDistance = 4.6f
    )

    val sealBadgeScale by animateFloatAsState(
        targetValue = if (activeRitual != null && !activeRitual.isRunning) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cinnabar_seal_scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(268.dp)
            .testTag("shanhai_hero_scroll_${spirit.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF040406)),
        border = androidx.compose.foundation.BorderStroke(
            1.6.dp,
            Brush.linearGradient(
                if (isMutated) listOf(CinnabarLight, ElementThunder, GoldLight, CinnabarLight)
                else listOf(GoldLight, spirit.element.color, GoldDark, GoldLight)
            )
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(spirit.id) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            autoShowcase = false
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false }
                    ) { change, dragAmount ->
                        change.consume()
                        turntableYawRad += dragAmount.x * 0.011f
                        targetTiltYawDeg = (targetTiltYawDeg + dragAmount.x * 0.22f).coerceIn(-25f, 25f)
                        targetTiltPitchDeg = (targetTiltPitchDeg - dragAmount.y * 0.16f).coerceIn(-15f, 15f)
                    }
                }
        ) {
            val stageW = maxWidth
            val stageH = maxHeight

            // LAYER 1: Obsidian Museum Studio Backdrop + Parallax Mountains + Weather + 3D Pedestal + Back 3D Rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val accent = if (isMutated) CinnabarTertiary else spirit.element.color
                val figurineCenter = Offset(w * 0.30f, h * 0.48f)
                val unitPx = minOf(w * 0.27f, h * 0.36f)
                val bgParallaxX = effectiveTiltYawDeg * 0.55f

                // 1a. Deep Obsidian Museum Studio Three-Point Backdrop
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.38f),
                            GoldSecondary.copy(alpha = 0.14f),
                            InkSurface.copy(alpha = 0.90f),
                            Color(0xFF040406)
                        ),
                        center = figurineCenter + Offset(bgParallaxX * 0.4f, 0f),
                        radius = w * 0.78f
                    )
                )

                // 1b. Xuan-Paper Ink-Wash Diffusion & Volumetric Celestial God-Rays
                drawXuanPaperInkWashFilter(
                    primaryAccent = accent,
                    secondaryAccent = primaryWeather?.primaryColor ?: GoldLight,
                    skyTint = primaryWeather?.skyTint ?: Color(0xFF0D1714),
                    phase = animPhase,
                    vortexIntensity = vortexPull
                )
                drawCelestialLightShafts(
                    accentColor = accent,
                    secondaryColor = primaryWeather?.primaryColor ?: GoldLight,
                    phase = animPhase
                )

                // 1c. Layered Gilded Shan-Shui Mountains with subtle counter-parallax
                val distantMountain = Path().apply {
                    moveTo(-24f, h * 0.74f)
                    cubicTo(w * 0.18f + bgParallaxX, h * 0.48f, w * 0.36f + bgParallaxX, h * 0.70f, w * 0.56f + bgParallaxX, h * 0.52f)
                    cubicTo(w * 0.75f + bgParallaxX, h * 0.36f, w * 0.88f + bgParallaxX, h * 0.64f, w + 24f, h * 0.54f)
                    lineTo(w + 24f, h)
                    lineTo(-24f, h)
                    close()
                }
                drawPath(
                    distantMountain,
                    brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), Color(0xFF040406).copy(alpha = 0.92f)))
                )
                drawPath(distantMountain, color = GoldLight.copy(alpha = 0.22f), style = Stroke(width = 1.1f))

                // 1d. Dual-Linked Miniature Weather Field
                if (primaryWeather != null) {
                    drawMiniatureWeatherField(
                        weatherType = primaryWeather,
                        progress = weatherProgress,
                        phase = animPhase,
                        vortexPull = vortexPull,
                        vortexCenter = figurineCenter,
                        densityMultiplier = 0.78f
                    )
                }
                drawRealmMicroClimateOverlay(
                    climate = realmClimate,
                    progress = weatherProgress,
                    phase = animPhase,
                    vortexPull = vortexPull,
                    vortexCenter = figurineCenter
                )

                // 1e. 3D Carved Rosewood Pedestal + Back Half of 3D Celestial Halo & Multi-Ring Capture Vortex
                drawFigurineShowcaseBack3D(
                    spirit = spirit,
                    camera = camera3D,
                    viewportCenter = figurineCenter,
                    unitPixels = unitPx,
                    animPhase = animPhase,
                    isMutated = isMutated,
                    detailLevel = FigurineDetailLevel.HERO_COLLECTIBLE,
                    captureRitualState = activeRitual
                )

                // Soft obsidian studio pooling directly behind the statue so pitch-black photography melts seamlessly
                if (divineRes != null) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF040406).copy(alpha = 0.85f), Color.Transparent),
                            center = figurineCenter - Offset(0f, unitPx * 0.08f),
                            radius = unitPx * 1.15f * smoothZoom
                        ),
                        radius = unitPx * 1.15f * smoothZoom,
                        center = figurineCenter - Offset(0f, unitPx * 0.08f)
                    )
                }
            }

            // LAYER 2: Centerpiece Collectible Statue (Ultra-HD 5 Divine Beasts OR Multi-Layer Sculpted Jade Relief)
            if (divineRes != null) {
                val statueSize = (stageH * 0.72f).coerceIn(154.dp, 200.dp)
                val centerXOffset = (stageW * 0.30f) - (statueSize * 0.5f)
                val centerYOffset = (stageH * 0.45f) - (statueSize * 0.5f)
                StudioMuseumFigurineComposable(
                    drawableRes = divineRes,
                    spirit = spirit,
                    isMutated = isMutated,
                    tiltYawDeg = effectiveTiltYawDeg,
                    tiltPitchDeg = effectiveTiltPitchDeg,
                    zoomScale = smoothZoom,
                    hoverOffsetYPx = sin(animPhase * 1.4f) * 5.5f,
                    spotlightPhase = animPhase,
                    spotlightEnabled = spotlightEnabled,
                    isCompactPortrait = false,
                    modifier = Modifier
                        .offset(x = centerXOffset, y = centerYOffset)
                        .size(statueSize)
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val figurineCenter = Offset(w * 0.30f, h * 0.45f + sin(animPhase * 1.4f) * 4.5f)
                    val unitPx = minOf(w * 0.27f, h * 0.36f)
                    drawSculptedJadeReliefFigurine(
                        spirit = spirit,
                        center = figurineCenter,
                        radiusPx = unitPx * 0.90f * smoothZoom,
                        camera = reliefCamera3D,
                        animPhase = animPhase,
                        isMutated = isMutated,
                        detailLevel = FigurineDetailLevel.HERO_COLLECTIBLE,
                        spotlightEnabled = spotlightEnabled
                    )
                }
            }

            // LAYER 3: Front 3D Occlusion Canvas (Front-half Halo + Front-half Capture Vortex + DOF Motes + Rollers)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val figurineCenter = Offset(w * 0.30f, h * 0.48f)
                val unitPx = minOf(w * 0.27f, h * 0.36f)

                drawFigurineShowcaseFront3D(
                    spirit = spirit,
                    camera = camera3D,
                    viewportCenter = figurineCenter,
                    unitPixels = unitPx,
                    animPhase = animPhase,
                    isMutated = isMutated,
                    detailLevel = FigurineDetailLevel.HERO_COLLECTIBLE,
                    captureRitualState = activeRitual
                )

                // Mounted Mahogany-Gold Scroll Rollers on Left & Right Edges
                val rollerW = 8.5f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF2B180A), GoldDark.copy(alpha = 0.78f), Color(0xFF1A0F07)),
                        startX = 0f,
                        endX = rollerW
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(rollerW, h)
                )
                drawLine(GoldLight.copy(alpha = 0.62f), Offset(rollerW, 0f), Offset(rollerW, h), 1.1f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1A0F07), GoldDark.copy(alpha = 0.78f), Color(0xFF2B180A)),
                        startX = w - rollerW,
                        endX = w
                    ),
                    topLeft = Offset(w - rollerW, 0f),
                    size = Size(rollerW, h)
                )
                drawLine(GoldLight.copy(alpha = 0.62f), Offset(w - rollerW, 0f), Offset(w - rollerW, h), 1.1f)
            }

            // Top-Left: Museum Figurine Status Plaque OR Capture Ritual Seal Badge
            if (activeRitual != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 15.dp, top = 10.dp)
                        .scale(sealBadgeScale)
                        .testTag("capture_ritual_badge"),
                    shape = RoundedCornerShape(6.dp),
                    color = if (activeRitual.isRunning) {
                        InkBlack.copy(alpha = 0.88f)
                    } else if (activeRitual.isSuccess) {
                        CinnabarTertiary.copy(alpha = 0.95f)
                    } else {
                        InkSurfaceVariant.copy(alpha = 0.94f)
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        1.3.dp,
                        if (activeRitual.isSuccess) GoldLight else CinnabarLight
                    )
                ) {
                    Text(
                        text = when {
                            activeRitual.isRunning -> "☯ 3D八卦锁灵中"
                            activeRitual.isSuccess -> "【契】乾坤定鼎 · 潜能 ${activeRitual.potentialIV ?: 85}"
                            else -> "【遁】化雾挣脱"
                        },
                        color = if (activeRitual.isSuccess || activeRitual.isRunning) GoldLight else TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 15.dp, top = 10.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = InkBlack.copy(alpha = 0.74f),
                    border = androidx.compose.foundation.BorderStroke(
                        0.9.dp,
                        if (divineRes != null) GoldLight.copy(alpha = 0.75f) else GoldSecondary.copy(alpha = 0.55f)
                    )
                ) {
                    Text(
                        text = if (divineRes != null) "✦ 博物馆典藏写实手办 · 拖动追光" else "✦ 精雕玉石描金手办 · 拖动追光",
                        color = GoldLight,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Bottom-Left: Interactive 3D Showcase Controls (Auto-Showcase, Macro Zoom, Studio Spotlight, Reset)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 15.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (autoShowcase) JadePrimary.copy(alpha = 0.28f) else InkBlack.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, if (autoShowcase) JadeLight else InkBorder),
                    modifier = Modifier
                        .clickable { autoShowcase = !autoShowcase }
                        .testTag("btn_3d_autospin")
                ) {
                    Text(
                        text = if (autoShowcase) "⟳ 巡展" else "⏸ 定格",
                        color = if (autoShowcase) JadeLight else TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InkBlack.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, GoldSecondary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clickable { zoomIndex = (zoomIndex + 1) % zoomLevels.size }
                        .testTag("btn_3d_zoom")
                ) {
                    Text(
                        text = "🔍 ${zoomLabels[zoomIndex]}",
                        color = GoldLight,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (spotlightEnabled) GoldSecondary.copy(alpha = 0.28f) else InkBlack.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, if (spotlightEnabled) GoldLight else InkBorder),
                    modifier = Modifier
                        .clickable { spotlightEnabled = !spotlightEnabled }
                        .testTag("btn_3d_spotlight")
                ) {
                    Text(
                        text = "✦ 追光",
                        color = if (spotlightEnabled) GoldLight else TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InkBlack.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, InkBorder),
                    modifier = Modifier
                        .clickable {
                            turntableYawRad = 0.24f
                            targetTiltYawDeg = 0f
                            targetTiltPitchDeg = 0f
                            zoomIndex = 1
                            autoShowcase = true
                            spotlightEnabled = true
                        }
                        .testTag("btn_3d_reset")
                ) {
                    Text(
                        text = "复位",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            // Right-side Classical Museum Nameplate & Mutation Form Toggle
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.45f)
                    .fillMaxHeight()
                    .padding(end = 15.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isMutated) CinnabarTertiary.copy(alpha = 0.88f) else GoldSecondary.copy(alpha = 0.25f),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, GoldLight.copy(alpha = 0.78f))
                    ) {
                        Text(
                            text = when {
                                isMutated -> "《异化典藏版手办》"
                                divineRes != null -> "《圣兽典藏手办》"
                                else -> "《精雕玉石法相》"
                            },
                            color = if (isMutated) TextPrimary else GoldLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = if (isMutated) (spirit.mutationVariantName ?: "${spirit.name}·异化") else spirit.name,
                        color = if (isMutated) CinnabarLight else GoldLight,
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${spirit.pinyin} · ${spirit.realm}",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMutated) (spirit.mutationVariantDesc ?: spirit.title) else spirit.title,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = InkBlack.copy(alpha = 0.65f),
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, realmClimate.accentColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "☁ ${realmClimate.realmTitle}",
                            color = realmClimate.accentColor,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                        )
                    }
                }

                // Switch between Original & Mutated Figurine Form
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = InkCardElevated,
                    border = androidx.compose.foundation.BorderStroke(
                        1.2.dp,
                        if (isMutated) CinnabarLight else JadePrimary
                    ),
                    modifier = Modifier
                        .clickable { onToggleMutatedPreview() }
                        .testTag("btn_toggle_mutated_preview")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "切换法相",
                            tint = if (isMutated) CinnabarLight else JadeLight,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isMutated) "切换原典真身" else "鉴赏异化法相",
                            color = if (isMutated) CinnabarLight else JadeLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

fun DrawScope.drawShanHaiSpiritIllustration(
    spirit: SpiritPet,
    isMutated: Boolean = false,
    includeScrollBackdrop: Boolean = true,
    animPhase: Float = 0f
) {
    drawShanHaiSpiritTotemAt(
        spirit = spirit,
        boxWidth = size.width,
        boxHeight = size.height,
        isMutated = isMutated,
        includeScrollBackdrop = includeScrollBackdrop,
        animPhase = animPhase
    )
}

/**
 * Helper to draw a layered glowing spirit eye with outer golden socket, glowing iris, and slit pupil.
 */
private fun DrawScope.drawSpiritEye(
    center: Offset,
    radius: Float,
    irisColor: Color,
    goldColor: Color,
    verticalSlit: Boolean = true
) {
    drawCircle(color = goldColor, radius = radius * 1.28f, center = center)
    drawCircle(color = irisColor, radius = radius, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = radius * 0.35f, center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f))
    if (verticalSlit) {
        drawLine(
            color = InkBlack,
            start = Offset(center.x, center.y - radius * 0.78f),
            end = Offset(center.x, center.y + radius * 0.78f),
            strokeWidth = (radius * 0.36f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Helper to draw an auspicious cloud scroll (描金祥云纹) at the given center and scale.
 */
private fun DrawScope.drawAuspiciousCloud(
    cx: Float,
    cy: Float,
    scale: Float,
    fillColor: Color,
    strokeColor: Color,
    strokeW: Float
) {
    val cloud = Path().apply {
        moveTo(cx - scale * 0.9f, cy + scale * 0.2f)
        cubicTo(cx - scale * 1.1f, cy - scale * 0.3f, cx - scale * 0.4f, cy - scale * 0.5f, cx - scale * 0.2f, cy - scale * 0.2f)
        cubicTo(cx, cy - scale * 0.75f, cx + scale * 0.55f, cy - scale * 0.65f, cx + scale * 0.45f, cy - scale * 0.15f)
        cubicTo(cx + scale * 0.95f, cy - scale * 0.3f, cx + scale * 1.1f, cy + scale * 0.25f, cx + scale * 0.65f, cy + scale * 0.28f)
        quadraticTo(cx, cy + scale * 0.42f, cx - scale * 0.9f, cy + scale * 0.2f)
        close()
    }
    drawPath(cloud, color = fillColor)
    drawPath(cloud, color = strokeColor, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Draws the spirit's bespoke Shan Hai Jing Gongbi Heavy-Color Ink Wash & Cinnabar-Gilded illustration
 * inside [0..boxWidth, 0..boxHeight]. Used across Compendium Cards, Detail Scrolls, and the 2D Arena Sandbox!
 */
fun DrawScope.drawShanHaiSpiritTotemAt(
    spirit: SpiritPet,
    boxWidth: Float,
    boxHeight: Float,
    isMutated: Boolean = false,
    includeScrollBackdrop: Boolean = true,
    animPhase: Float = 0f
) {
    val w = boxWidth
    val h = boxHeight
    val cx = w * 0.5f
    val cy = h * 0.5f
    val r = minOf(w, h) * 0.5f
    val breath = 1f + 0.025f * sin(animPhase)

    val primaryColor = if (isMutated) {
        when (spirit.element) {
            SpiritElement.WATER -> Color(0xFF9D4EDD)   // 幽冥紫渊水
            SpiritElement.FIRE -> Color(0xFF48CAE4)    // 幽冥碧落冷火
            SpiritElement.METAL -> Color(0xFFC77DFF)   // 紫电破军金
            SpiritElement.WOOD -> Color(0xFF64DFDF)    // 仙魄流光青
            SpiritElement.EARTH -> Color(0xFFFF4D6D)   // 血月陨星土
            SpiritElement.THUNDER -> Color(0xFFFF2A85) // 赤霄天罚雷
        }
    } else {
        spirit.element.color
    }
    val secondaryColor = if (isMutated) Color(0xFFFF006E) else when (spirit.element) {
        SpiritElement.WATER -> Color(0xFF00BBF9)
        SpiritElement.FIRE -> Color(0xFFFF9E00)
        SpiritElement.METAL -> Color(0xFFFEE440)
        SpiritElement.WOOD -> Color(0xFF38B000)
        SpiritElement.EARTH -> Color(0xFFE07A5F)
        SpiritElement.THUNDER -> Color(0xFF9B5DE5)
    }
    val goldStroke = if (isMutated) Color(0xFFFFD166) else GoldLight
    val darkGold = GoldDark
    val cinnabarAccent = if (isMutated) Color(0xFFFF006E) else CinnabarLight
    val inkBody = Color(0xFF10141D)
    val inkShade = Color(0xFF1C2333)
    val strokeW = (r * 0.048f).coerceAtLeast(1.3f)
    val fineGoldW = (r * 0.026f).coerceAtLeast(0.85f)

    // 1. Multi-Ring Celestial Astrolabe & Sacred Bagua Halo Layer
    if (includeScrollBackdrop) {
        // Deep mineral pigment halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (isMutated) 0.48f else 0.34f),
                    secondaryColor.copy(alpha = 0.16f),
                    GoldSecondary.copy(alpha = 0.10f),
                    InkBlack.copy(alpha = 0.96f)
                ),
                center = Offset(cx, cy),
                radius = r * 0.98f
            ),
            radius = r * 0.98f,
            center = Offset(cx, cy)
        )

        // Outer 28-Constellation Star-Wheel Ring (二十八宿星轨金环)
        drawCircle(
            color = goldStroke.copy(alpha = 0.28f),
            radius = r * 0.91f,
            center = Offset(cx, cy),
            style = Stroke(width = fineGoldW * 0.9f)
        )

        // Rotating Bagua Dashed Ring
        drawCircle(
            color = goldStroke.copy(alpha = 0.42f),
            radius = r * 0.81f,
            center = Offset(cx, cy),
            style = Stroke(
                width = fineGoldW * 1.15f,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(r * 0.16f, r * 0.07f),
                    (animPhase * r * 0.12f)
                )
            )
        )

        // Inner Sacred Geometry Octagram & 12 Shichen Spokes
        for (i in 0 until 12) {
            val angle = (i * 30.0) * (PI / 180.0) + animPhase * 0.12
            val sX = cx + cos(angle).toFloat() * (r * 0.68f)
            val sY = cy + sin(angle).toFloat() * (r * 0.68f)
            val eX = cx + cos(angle).toFloat() * (r * 0.89f)
            val eY = cy + sin(angle).toFloat() * (r * 0.89f)
            drawLine(
                color = goldStroke.copy(alpha = if (i % 3 == 0) 0.35f else 0.18f),
                start = Offset(sX, sY),
                end = Offset(eX, eY),
                strokeWidth = if (i % 3 == 0) fineGoldW * 1.2f else fineGoldW * 0.7f
            )
            if (i % 2 == 0) {
                drawCircle(
                    color = if (i % 4 == 0) cinnabarAccent.copy(alpha = 0.65f) else goldStroke.copy(alpha = 0.55f),
                    radius = r * 0.025f,
                    center = Offset(
                        cx + cos(angle).toFloat() * (r * 0.91f),
                        cy + sin(angle).toFloat() * (r * 0.91f)
                    )
                )
            }
        }

        // Subtle Auspicious Clouds at the Bottom of the Portrait
        drawAuspiciousCloud(
            cx = cx - r * 0.42f,
            cy = cy + r * 0.72f,
            scale = r * 0.28f,
            fillColor = inkShade.copy(alpha = 0.75f),
            strokeColor = goldStroke.copy(alpha = 0.45f),
            strokeW = fineGoldW
        )
        drawAuspiciousCloud(
            cx = cx + r * 0.42f,
            cy = cy + r * 0.74f,
            scale = r * 0.26f,
            fillColor = inkShade.copy(alpha = 0.75f),
            strokeColor = goldStroke.copy(alpha = 0.45f),
            strokeW = fineGoldW
        )

        // Mutated Blood-Thunder Outer Rune Halo
        if (isMutated) {
            drawCircle(
                color = cinnabarAccent.copy(alpha = 0.65f),
                radius = r * 0.94f,
                center = Offset(cx, cy),
                style = Stroke(
                    width = fineGoldW * 1.4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.09f, r * 0.05f), -animPhase * r * 0.2f)
                )
            )
        }
    }

    // 2. Intricate Gongbi Gilded Anatomy per Spirit ID
    when (spirit.id) {
        "yinglong" -> {
            // 应龙神君: 创世司雨真龙，三层金翎龙翼，盘龙鳞身，背脊金棘，龙爪握雷雨珠，鹿角龙须
            // A. Multi-layered Feathered Dragon Wings (双翼三层金翎)
            for (side in listOf(-1f, 1f)) {
                val wingSpan = Path().apply {
                    moveTo(cx + side * r * 0.08f, cy - r * 0.05f)
                    cubicTo(
                        cx + side * r * 0.58f, cy - r * 0.76f * breath,
                        cx + side * r * 0.98f, cy - r * 0.35f,
                        cx + side * r * 0.88f, cy + r * 0.16f
                    )
                    quadraticTo(cx + side * r * 0.50f, cy + r * 0.04f, cx + side * r * 0.12f, cy + r * 0.18f)
                    close()
                }
                drawPath(
                    wingSpan,
                    brush = Brush.linearGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.85f), secondaryColor.copy(alpha = 0.45f), inkBody),
                        start = Offset(cx, cy - r * 0.6f),
                        end = Offset(cx + side * r * 0.9f, cy + r * 0.2f)
                    )
                )
                drawPath(wingSpan, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

                // Individual Gilded Flight Feathers (7 quills per wing)
                for (f in 0..6) {
                    val ratio = f / 6f
                    val fx = cx + side * r * (0.28f + ratio * 0.56f)
                    val fy = cy - r * (0.36f - ratio * 0.44f)
                    drawLine(
                        color = goldStroke.copy(alpha = 0.82f),
                        start = Offset(cx + side * r * 0.14f, cy - r * 0.04f),
                        end = Offset(fx, fy),
                        strokeWidth = fineGoldW * 1.1f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // B. Coiling Serpentine Dragon Body with Layered Scale Etchings (盘曲龙躯与金鳞)
            val dragonSpine = Path().apply {
                moveTo(cx - r * 0.42f, cy + r * 0.68f)
                cubicTo(cx + r * 0.68f, cy + r * 0.52f, cx - r * 0.62f, cy - r * 0.08f, cx, cy - r * 0.46f)
            }
            drawPath(dragonSpine, color = inkBody, style = Stroke(width = r * 0.25f, cap = StrokeCap.Round))
            drawPath(
                dragonSpine,
                brush = Brush.verticalGradient(listOf(primaryColor, secondaryColor, inkShade)),
                style = Stroke(width = r * 0.18f, cap = StrokeCap.Round)
            )
            drawPath(dragonSpine, color = goldStroke, style = Stroke(width = fineGoldW * 1.35f, cap = StrokeCap.Round))

            // Dorsal Spines & Scale Arcs along the Dragon Body
            for (s in 0..7) {
                val t = s / 7f
                val sx = cx + sin(t * PI.toFloat() * 1.6f) * r * 0.18f
                val sy = cy + r * (0.55f - t * 0.92f)
                drawCircle(
                    color = goldStroke.copy(alpha = 0.75f),
                    radius = r * 0.045f,
                    center = Offset(sx, sy),
                    style = Stroke(width = fineGoldW)
                )
            }

            // C. Celestial Thunder-Rain Dragon Pearl (雷雨龙珠)
            val pearlCenter = Offset(cx + r * 0.26f, cy + r * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, secondaryColor, primaryColor.copy(alpha = 0f)),
                    center = pearlCenter,
                    radius = r * 0.22f
                ),
                radius = r * 0.22f,
                center = pearlCenter
            )
            drawCircle(color = cinnabarAccent, radius = r * 0.09f, center = pearlCenter)
            drawCircle(color = goldStroke, radius = r * 0.12f, center = pearlCenter, style = Stroke(width = fineGoldW * 1.2f))

            // D. Sculpted Dragon Head, Branching Antler Horns & Flowing Whiskers
            val dragonHead = Path().apply {
                moveTo(cx, cy - r * 0.26f)
                lineTo(cx - r * 0.20f, cy - r * 0.44f)
                lineTo(cx - r * 0.14f, cy - r * 0.62f)
                lineTo(cx, cy - r * 0.56f)
                lineTo(cx + r * 0.14f, cy - r * 0.62f)
                lineTo(cx + r * 0.20f, cy - r * 0.44f)
                close()
            }
            drawPath(dragonHead, color = inkBody)
            drawPath(dragonHead, color = primaryColor.copy(alpha = 0.72f))
            drawPath(dragonHead, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // Branching Coral-Gold Dragon Antlers
            for (side in listOf(-1f, 1f)) {
                val horn = Path().apply {
                    moveTo(cx + side * r * 0.10f, cy - r * 0.56f)
                    quadraticTo(cx + side * r * 0.28f, cy - r * 0.74f, cx + side * r * 0.22f, cy - r * 0.88f)
                    moveTo(cx + side * r * 0.18f, cy - r * 0.70f)
                    lineTo(cx + side * r * 0.36f, cy - r * 0.78f)
                }
                drawPath(horn, color = goldStroke, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))

                // Flowing Dragon Whiskers (龙须飘拂)
                val whisker = Path().apply {
                    moveTo(cx + side * r * 0.14f, cy - r * 0.36f)
                    cubicTo(
                        cx + side * r * 0.45f, cy - r * 0.42f,
                        cx + side * r * 0.52f, cy - r * 0.16f,
                        cx + side * r * 0.74f, cy - r * 0.24f
                    )
                }
                drawPath(whisker, color = goldStroke, style = Stroke(width = fineGoldW * 1.2f, cap = StrokeCap.Round))
            }
            drawSpiritEye(Offset(cx - r * 0.08f, cy - r * 0.44f), r * 0.048f, cinnabarAccent, goldStroke)
            drawSpiritEye(Offset(cx + r * 0.08f, cy - r * 0.44f), r * 0.048f, cinnabarAccent, goldStroke)
        }

        "zhuque" -> {
            // 焚天朱雀: 南明离火神凰，日轮背光，三层赤金火翼，五彩凤翎眼尾羽
            // A. Blazing Solar Corona behind head
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldLight.copy(alpha = 0.65f), cinnabarAccent.copy(alpha = 0.38f), Color.Transparent),
                    center = Offset(cx, cy - r * 0.22f),
                    radius = r * 0.52f * breath
                ),
                radius = r * 0.52f * breath,
                center = Offset(cx, cy - r * 0.22f)
            )
            drawCircle(
                color = goldStroke.copy(alpha = 0.75f),
                radius = r * 0.36f,
                center = Offset(cx, cy - r * 0.22f),
                style = Stroke(width = fineGoldW * 1.2f)
            )

            // B. Multi-Tiered Sweeping Phoenix Fire Wings (赤金双层火翼)
            for (side in listOf(-1f, 1f)) {
                val outerWing = Path().apply {
                    moveTo(cx, cy + r * 0.04f)
                    cubicTo(
                        cx + side * r * 0.46f, cy - r * 0.72f * breath,
                        cx + side * r * 0.98f, cy - r * 0.48f,
                        cx + side * r * 0.88f, cy + r * 0.18f
                    )
                    quadraticTo(cx + side * r * 0.45f, cy + r * 0.14f, cx, cy + r * 0.20f)
                    close()
                }
                drawPath(
                    outerWing,
                    brush = Brush.linearGradient(
                        colors = listOf(cinnabarAccent, primaryColor, GoldLight),
                        start = Offset(cx, cy),
                        end = Offset(cx + side * r * 0.9f, cy - r * 0.4f)
                    )
                )
                drawPath(outerWing, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

                // Inner Golden Feather Quills
                for (q in 1..5) {
                    val qRatio = q / 5f
                    drawLine(
                        color = goldStroke,
                        start = Offset(cx + side * r * 0.12f, cy + r * 0.05f),
                        end = Offset(cx + side * r * (0.35f + qRatio * 0.48f), cy - r * (0.42f - qRatio * 0.50f)),
                        strokeWidth = fineGoldW * 1.15f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // C. Sculpted Phoenix Body, Neck & Imperial Crest
            val body = Path().apply {
                moveTo(cx, cy - r * 0.48f)
                quadraticTo(cx - r * 0.18f, cy - r * 0.10f, cx, cy + r * 0.26f)
                quadraticTo(cx + r * 0.18f, cy - r * 0.10f, cx, cy - r * 0.48f)
                close()
            }
            drawPath(body, color = inkBody)
            drawPath(body, color = cinnabarAccent.copy(alpha = 0.88f))
            drawPath(body, color = goldStroke, style = Stroke(width = strokeW))

            // 3 Imperial Flame Crest Plumes with Fire Pearls
            for (i in -1..1) {
                val plume = Path().apply {
                    moveTo(cx + i * r * 0.05f, cy - r * 0.44f)
                    quadraticTo(cx + i * r * 0.22f, cy - r * 0.66f, cx + i * r * 0.18f, cy - r * 0.84f)
                }
                drawPath(plume, color = goldStroke, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
                drawCircle(color = cinnabarAccent, radius = r * 0.055f, center = Offset(cx + i * r * 0.18f, cy - r * 0.84f))
                drawCircle(color = goldStroke, radius = r * 0.055f, center = Offset(cx + i * r * 0.18f, cy - r * 0.84f), style = Stroke(width = fineGoldW))
            }

            // D. 5 Flowing Tail Feathers with Peacock-Fire Ocelli (五彩凤翎火眼)
            for (t in -2..2) {
                val endX = cx + t * r * 0.21f + sin(animPhase + t) * r * 0.03f
                val endY = cy + r * (0.86f - kotlin.math.abs(t) * 0.05f)
                val tailPath = Path().apply {
                    moveTo(cx, cy + r * 0.22f)
                    cubicTo(
                        cx + t * r * 0.12f, cy + r * 0.45f,
                        cx + t * r * 0.28f, cy + r * 0.65f,
                        endX, endY
                    )
                }
                drawPath(
                    tailPath,
                    color = if (t % 2 == 0) goldStroke else cinnabarAccent,
                    style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round)
                )
                // Glowing Fire Feather Ocellus (翎眼)
                drawCircle(color = goldStroke, radius = r * 0.065f, center = Offset(endX, endY))
                drawCircle(color = cinnabarAccent, radius = r * 0.038f, center = Offset(endX, endY))
            }
            drawSpiritEye(Offset(cx - r * 0.06f, cy - r * 0.34f), r * 0.038f, GoldLight, goldStroke, verticalSlit = false)
            drawSpiritEye(Offset(cx + r * 0.06f, cy - r * 0.34f), r * 0.038f, GoldLight, goldStroke, verticalSlit = false)
        }

        "baihu" -> {
            // 庚金白虎: 西方太白杀伐战神，银甲剑齿，额刻星宿王印，双侧破军金爪裂空
            // A. Twin Crescent Geng-Metal Sword Slash Arcs behind Tiger
            for (side in listOf(-1f, 1f)) {
                val slashArc = Path().apply {
                    moveTo(cx + side * r * 0.35f, cy - r * 0.72f)
                    quadraticTo(cx + side * r * 0.96f, cy, cx + side * r * 0.42f, cy + r * 0.74f)
                    quadraticTo(cx + side * r * 0.76f, cy, cx + side * r * 0.35f, cy - r * 0.72f)
                    close()
                }
                drawPath(slashArc, color = goldStroke.copy(alpha = 0.55f))
                drawPath(slashArc, color = cinnabarAccent.copy(alpha = 0.7f), style = Stroke(width = fineGoldW))
            }

            // B. Layered Ruff Mane & Armored White Tiger Head
            val manePath = Path().apply {
                moveTo(cx - r * 0.50f, cy - r * 0.52f)
                lineTo(cx - r * 0.24f, cy - r * 0.42f)
                lineTo(cx, cy - r * 0.50f)
                lineTo(cx + r * 0.24f, cy - r * 0.42f)
                lineTo(cx + r * 0.50f, cy - r * 0.52f)
                lineTo(cx + r * 0.58f, cy - r * 0.14f)
                lineTo(cx + r * 0.72f, cy + r * 0.06f) // Cheek ruff spike
                lineTo(cx + r * 0.52f, cy + r * 0.24f)
                lineTo(cx + r * 0.62f, cy + r * 0.36f) // Lower ruff spike
                lineTo(cx + r * 0.32f, cy + r * 0.54f)
                lineTo(cx, cy + r * 0.68f)
                lineTo(cx - r * 0.32f, cy + r * 0.54f)
                lineTo(cx - r * 0.62f, cy + r * 0.36f)
                lineTo(cx - r * 0.52f, cy + r * 0.24f)
                lineTo(cx - r * 0.72f, cy + r * 0.06f)
                lineTo(cx - r * 0.58f, cy - r * 0.14f)
                close()
            }
            drawPath(manePath, color = inkBody)
            drawPath(
                manePath,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.32f), primaryColor.copy(alpha = 0.42f), inkShade)
                )
            )
            drawPath(manePath, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // Tiger Black-and-Gold Cheek Stripes
            for (side in listOf(-1f, 1f)) {
                for (row in 0..2) {
                    val sy = cy - r * 0.04f + row * r * 0.12f
                    drawLine(
                        color = goldStroke.copy(alpha = 0.85f),
                        start = Offset(cx + side * r * 0.30f, sy),
                        end = Offset(cx + side * r * 0.52f, sy - r * 0.05f),
                        strokeWidth = fineGoldW * 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // C. Intricate Imperial "王" Forehead Sigil with Star Nodes
            drawLine(goldStroke, Offset(cx - r * 0.20f, cy - r * 0.30f), Offset(cx + r * 0.20f, cy - r * 0.30f), strokeW * 1.1f, StrokeCap.Round)
            drawLine(goldStroke, Offset(cx - r * 0.15f, cy - r * 0.18f), Offset(cx + r * 0.15f, cy - r * 0.18f), strokeW, StrokeCap.Round)
            drawLine(goldStroke, Offset(cx - r * 0.22f, cy - r * 0.06f), Offset(cx + r * 0.22f, cy - r * 0.06f), strokeW * 1.1f, StrokeCap.Round)
            drawLine(goldStroke, Offset(cx, cy - r * 0.34f), Offset(cx, cy - r * 0.02f), strokeW * 1.2f, StrokeCap.Round)
            drawCircle(color = cinnabarAccent, radius = r * 0.045f, center = Offset(cx, cy - r * 0.18f))

            // D. Fierce Slanted Eyes, Nasal Bridge & Gleaming Saber Fangs
            drawSpiritEye(Offset(cx - r * 0.22f, cy + r * 0.10f), r * 0.072f, cinnabarAccent, goldStroke)
            drawSpiritEye(Offset(cx + r * 0.22f, cy + r * 0.10f), r * 0.072f, cinnabarAccent, goldStroke)

            // Nose & Snout
            val nose = Path().apply {
                moveTo(cx - r * 0.10f, cy + r * 0.26f)
                lineTo(cx + r * 0.10f, cy + r * 0.26f)
                lineTo(cx, cy + r * 0.36f)
                close()
            }
            drawPath(nose, color = cinnabarAccent)
            drawPath(nose, color = goldStroke, style = Stroke(width = fineGoldW))

            // Twin Saber Fangs (庚金剑齿)
            for (side in listOf(-1f, 1f)) {
                val fang = Path().apply {
                    moveTo(cx + side * r * 0.12f, cy + r * 0.44f)
                    lineTo(cx + side * r * 0.22f, cy + r * 0.44f)
                    lineTo(cx + side * r * 0.15f, cy + r * 0.78f)
                    close()
                }
                drawPath(fang, color = Color.White)
                drawPath(fang, color = goldStroke, style = Stroke(width = fineGoldW * 1.2f))
            }
        }

        "xuanwu" -> {
            // 沧海玄武: 北冥镇海神兽，八角洛书龟甲，北斗七星耀芒，腾蛇缠绕吐雾
            // A. Domed Octagonal Tortoise Carapace with Hexagonal Scutes
            val shellPath = Path().apply {
                for (i in 0 until 8) {
                    val a = (i * 45.0 + 22.5) * (PI / 180.0)
                    val px = cx + cos(a).toFloat() * r * 0.58f
                    val py = cy + r * 0.10f + sin(a).toFloat() * r * 0.50f
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(shellPath, color = inkBody)
            drawPath(
                shellPath,
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.62f), inkShade, InkBlack),
                    center = Offset(cx, cy + r * 0.1f),
                    radius = r * 0.58f
                )
            )
            drawPath(shellPath, color = goldStroke, style = Stroke(width = strokeW * 1.15f, join = StrokeJoin.Round))

            // Inner Hexagonal Tortoise Shell Plate Lines (洛书龟甲格纹)
            drawCircle(
                color = goldStroke.copy(alpha = 0.55f),
                radius = r * 0.30f,
                center = Offset(cx, cy + r * 0.10f),
                style = Stroke(width = fineGoldW * 1.1f)
            )
            for (i in 0 until 6) {
                val a = (i * 60.0) * (PI / 180.0)
                drawLine(
                    color = goldStroke.copy(alpha = 0.45f),
                    start = Offset(cx + cos(a).toFloat() * r * 0.30f, cy + r * 0.10f + sin(a).toFloat() * r * 0.30f),
                    end = Offset(cx + cos(a).toFloat() * r * 0.54f, cy + r * 0.10f + sin(a).toFloat() * r * 0.46f),
                    strokeWidth = fineGoldW
                )
            }

            // Dragon-Tortoise Head Protruding Bottom-Left
            val turtleHead = Path().apply {
                moveTo(cx - r * 0.42f, cy + r * 0.32f)
                quadraticTo(cx - r * 0.78f, cy + r * 0.22f, cx - r * 0.72f, cy + r * 0.48f)
                quadraticTo(cx - r * 0.52f, cy + r * 0.56f, cx - r * 0.32f, cy + r * 0.44f)
                close()
            }
            drawPath(turtleHead, color = inkBody)
            drawPath(turtleHead, color = primaryColor.copy(alpha = 0.75f))
            drawPath(turtleHead, color = goldStroke, style = Stroke(width = strokeW))
            drawSpiritEye(Offset(cx - r * 0.58f, cy + r * 0.38f), r * 0.042f, GoldLight, goldStroke)

            // B. Coiling Tengshe Mystic Serpent Wrapping Shell & Rising Above
            val snakeBody = Path().apply {
                moveTo(cx + r * 0.58f, cy + r * 0.48f)
                cubicTo(
                    cx + r * 0.88f, cy - r * 0.05f,
                    cx - r * 0.82f, cy - r * 0.08f,
                    cx - r * 0.18f, cy - r * 0.58f
                )
                quadraticTo(cx + r * 0.08f, cy - r * 0.78f, cx + r * 0.26f, cy - r * 0.64f)
            }
            drawPath(snakeBody, color = inkBody, style = Stroke(width = strokeW * 2.6f, cap = StrokeCap.Round))
            drawPath(snakeBody, color = secondaryColor.copy(alpha = 0.82f), style = Stroke(width = strokeW * 1.8f, cap = StrokeCap.Round))
            drawPath(snakeBody, color = goldStroke, style = Stroke(width = fineGoldW * 1.4f, cap = StrokeCap.Round))
            // Serpent Head & Forked Tongue at Top
            drawSpiritEye(Offset(cx + r * 0.16f, cy - r * 0.66f), r * 0.042f, cinnabarAccent, goldStroke)
            drawLine(cinnabarAccent, Offset(cx + r * 0.28f, cy - r * 0.64f), Offset(cx + r * 0.44f, cy - r * 0.68f), fineGoldW * 1.2f)

            // C. Glowing 7-Star Big Dipper Constellation (北斗七星玄印)
            val dipper = listOf(
                Offset(cx - r * 0.28f, cy - r * 0.02f),
                Offset(cx - r * 0.14f, cy + r * 0.04f),
                Offset(cx - r * 0.02f, cy + r * 0.12f),
                Offset(cx + r * 0.12f, cy + r * 0.10f),
                Offset(cx + r * 0.28f, cy + r * 0.18f),
                Offset(cx + r * 0.24f, cy + r * 0.34f),
                Offset(cx + r * 0.08f, cy + r * 0.32f)
            )
            for (i in 0 until dipper.lastIndex) {
                drawLine(goldStroke, dipper[i], dipper[i + 1], fineGoldW * 1.3f)
            }
            dipper.forEach { pt ->
                drawCircle(color = GoldLight, radius = r * 0.055f, center = pt)
                drawCircle(color = cinnabarAccent, radius = r * 0.032f, center = pt)
            }
        }

        "qingluan" -> {
            // 青鸾仙鸟: 瑶池护法瑞禽，翠羽金辉，五翎凤冠，口衔九叶灵芝仙草，流风长绶
            // A. Layered Emerald-Jade Feathered Wings
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(cx, cy - r * 0.12f)
                    cubicTo(
                        cx + side * r * 0.56f, cy - r * 0.64f * breath,
                        cx + side * r * 0.94f, cy - r * 0.08f,
                        cx + side * r * 0.62f, cy + r * 0.30f
                    )
                    quadraticTo(cx + side * r * 0.28f, cy + r * 0.10f, cx, cy + r * 0.18f)
                    close()
                }
                drawPath(
                    wing,
                    brush = Brush.linearGradient(
                        colors = listOf(primaryColor, secondaryColor.copy(alpha = 0.7f), GoldLight.copy(alpha = 0.5f)),
                        start = Offset(cx, cy - r * 0.3f),
                        end = Offset(cx + side * r * 0.85f, cy + r * 0.25f)
                    )
                )
                drawPath(wing, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

                for (k in 1..4) {
                    val ratio = k / 4f
                    drawLine(
                        color = goldStroke.copy(alpha = 0.8f),
                        start = Offset(cx + side * r * 0.12f, cy - r * 0.02f),
                        end = Offset(cx + side * r * (0.36f + ratio * 0.42f), cy - r * (0.28f - ratio * 0.45f)),
                        strokeWidth = fineGoldW
                    )
                }
            }

            // B. Slender Swan-like S-Curve Neck, Head & 3-Plume Jade Crown
            val neck = Path().apply {
                moveTo(cx, cy + r * 0.18f)
                cubicTo(cx - r * 0.22f, cy - r * 0.18f, cx - r * 0.12f, cy - r * 0.48f, cx + r * 0.06f, cy - r * 0.60f)
            }
            drawPath(neck, color = inkBody, style = Stroke(width = strokeW * 2.2f, cap = StrokeCap.Round))
            drawPath(neck, color = primaryColor, style = Stroke(width = strokeW * 1.5f, cap = StrokeCap.Round))
            drawPath(neck, color = goldStroke, style = Stroke(width = fineGoldW * 1.3f, cap = StrokeCap.Round))
            drawSpiritEye(Offset(cx + r * 0.04f, cy - r * 0.58f), r * 0.036f, GoldLight, goldStroke, verticalSlit = false)

            // Immortal Lingzhi Herb Held in Beak (口衔瑶池仙草)
            val herbStem = Path().apply {
                moveTo(cx + r * 0.14f, cy - r * 0.58f)
                quadraticTo(cx + r * 0.36f, cy - r * 0.64f, cx + r * 0.42f, cy - r * 0.44f)
            }
            drawPath(herbStem, color = goldStroke, style = Stroke(width = fineGoldW * 1.3f, cap = StrokeCap.Round))
            drawCircle(color = cinnabarAccent, radius = r * 0.065f, center = Offset(cx + r * 0.42f, cy - r * 0.44f))
            drawCircle(color = GoldLight, radius = r * 0.035f, center = Offset(cx + r * 0.34f, cy - r * 0.52f))

            // C. 5 Flowing Wind-Silk Tail Ribbons
            for (i in -2..2) {
                val ribbon = Path().apply {
                    moveTo(cx, cy + r * 0.16f)
                    cubicTo(
                        cx + i * r * 0.28f, cy + r * 0.42f,
                        cx - i * r * 0.15f, cy + r * 0.66f,
                        cx + i * r * 0.22f, cy + r * 0.88f
                    )
                }
                drawPath(
                    ribbon,
                    color = if (i % 2 == 0) goldStroke else primaryColor,
                    style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
                )
            }
        }

        "kuiniu" -> {
            // 夔牛神兽: 东海流波山神兽，苍身无角，饕餮古铜雷纹，一足踏碎惊涛，日月雷鼓背光
            // A. Ancient Bronze Thunder-Drum Halo with Taotie Spiral Studs
            drawCircle(
                color = goldStroke.copy(alpha = 0.55f),
                radius = r * 0.66f,
                center = Offset(cx, cy - r * 0.06f),
                style = Stroke(width = strokeW)
            )
            for (d in 0 until 12) {
                val a = (d * 30.0) * (PI / 180.0) + animPhase * 0.2
                drawCircle(
                    color = goldStroke,
                    radius = r * 0.028f,
                    center = Offset(cx + cos(a).toFloat() * r * 0.66f, cy - r * 0.06f + sin(a).toFloat() * r * 0.66f)
                )
            }

            // B. Mighty Hornless Primordial Bull Head & Muscular Shoulders (苍身无角)
            val bullTorso = Path().apply {
                moveTo(cx - r * 0.48f, cy - r * 0.26f)
                quadraticTo(cx, cy - r * 0.58f, cx + r * 0.48f, cy - r * 0.26f)
                lineTo(cx + r * 0.56f, cy + r * 0.04f)
                lineTo(cx + r * 0.32f, cy + r * 0.24f)
                lineTo(cx - r * 0.32f, cy + r * 0.24f)
                lineTo(cx - r * 0.56f, cy + r * 0.04f)
                close()
            }
            drawPath(bullTorso, color = inkBody)
            drawPath(
                bullTorso,
                brush = Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.78f), inkShade))
            )
            drawPath(bullTorso, color = goldStroke, style = Stroke(width = strokeW * 1.15f, join = StrokeJoin.Round))

            // Archaic Bronze Thunder-Spiral Markings (夔龙雷纹) & Bull Nose Ring
            drawCircle(
                color = goldStroke,
                radius = r * 0.14f,
                center = Offset(cx, cy - r * 0.24f),
                style = Stroke(width = fineGoldW * 1.3f)
            )
            drawCircle(
                color = cinnabarAccent,
                radius = r * 0.09f,
                center = Offset(cx, cy + r * 0.12f),
                style = Stroke(width = strokeW * 0.9f)
            )
            drawSpiritEye(Offset(cx - r * 0.22f, cy - r * 0.14f), r * 0.055f, cinnabarAccent, goldStroke, verticalSlit = false)
            drawSpiritEye(Offset(cx + r * 0.22f, cy - r * 0.14f), r * 0.055f, cinnabarAccent, goldStroke, verticalSlit = false)

            // C. Iconic Single Central Pillar Leg Stamping Thunder Waves (一足踏雷)
            val singleLeg = Path().apply {
                moveTo(cx - r * 0.14f, cy + r * 0.24f)
                lineTo(cx - r * 0.20f, cy + r * 0.74f)
                lineTo(cx + r * 0.20f, cy + r * 0.74f)
                lineTo(cx + r * 0.14f, cy + r * 0.24f)
                close()
            }
            drawPath(singleLeg, color = inkBody)
            drawPath(singleLeg, color = goldStroke, style = Stroke(width = strokeW))
            // Hoof Cloven Detail & Thunder Shockwave Ring at Foot
            drawCircle(
                color = cinnabarAccent.copy(alpha = 0.75f),
                radius = r * 0.34f,
                center = Offset(cx, cy + r * 0.74f),
                style = Stroke(width = fineGoldW * 1.4f)
            )

            // Forked Lightning Bolts Flanking Kuiniu
            for (side in listOf(-1f, 1f)) {
                val bolt = Path().apply {
                    moveTo(cx + side * r * 0.74f, cy - r * 0.52f)
                    lineTo(cx + side * r * 0.48f, cy - r * 0.16f)
                    lineTo(cx + side * r * 0.66f, cy - r * 0.08f)
                    lineTo(cx + side * r * 0.38f, cy + r * 0.36f)
                }
                drawPath(bolt, color = GoldLight, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Miter))
            }
        }

        "jiuweihu" -> {
            // 寻仙九尾狐: 青丘涂山神族，九尾饱满扇形齐舒，尾尖燃三昧狐火珠，妖仙玉面金瞳
            // A. 9 Volumetric Plumed Fox Tails in a Grand Celestial Fan
            for (i in -4..4) {
                val baseAngle = (-90.0 + i * 19.0) * (PI / 180.0)
                val sway = sin(animPhase + i * 0.5f) * 0.04f
                val angle = baseAngle + sway
                val tipX = cx + cos(angle).toFloat() * (r * 0.88f)
                val tipY = (cy + r * 0.26f) + sin(angle).toFloat() * (r * 0.88f)
                val leftAngle = angle - 0.11
                val rightAngle = angle + 0.11
                val midDist = r * 0.52f

                val tailPlume = Path().apply {
                    moveTo(cx, cy + r * 0.28f)
                    quadraticTo(
                        cx + cos(leftAngle).toFloat() * midDist,
                        (cy + r * 0.26f) + sin(leftAngle).toFloat() * midDist,
                        tipX,
                        tipY
                    )
                    quadraticTo(
                        cx + cos(rightAngle).toFloat() * midDist,
                        (cy + r * 0.26f) + sin(rightAngle).toFloat() * midDist,
                        cx,
                        cy + r * 0.28f
                    )
                    close()
                }
                drawPath(
                    tailPlume,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            inkBody,
                            if (i % 2 == 0) primaryColor else secondaryColor.copy(alpha = 0.85f),
                            GoldLight
                        ),
                        start = Offset(cx, cy + r * 0.28f),
                        end = Offset(tipX, tipY)
                    )
                )
                drawPath(tailPlume, color = goldStroke, style = Stroke(width = fineGoldW * 1.15f, join = StrokeJoin.Round))
                // Floating Fox-Fire Orb at Each Tail Tip (九尾狐火珠)
                drawCircle(color = cinnabarAccent, radius = r * 0.046f, center = Offset(tipX, tipY))
                drawCircle(color = GoldLight, radius = r * 0.022f, center = Offset(tipX, tipY))
            }

            // B. Sculpted Nine-Tailed Fox Face, Long Pointed Ears & Forehead妖仙花钿
            val foxFace = Path().apply {
                moveTo(cx, cy + r * 0.56f) // Delicate pointed chin/snout
                quadraticTo(cx - r * 0.28f, cy + r * 0.34f, cx - r * 0.30f, cy + r * 0.08f)
                lineTo(cx - r * 0.42f, cy - r * 0.34f) // Left tall fox ear tip
                lineTo(cx - r * 0.12f, cy - r * 0.10f)
                quadraticTo(cx, cy - r * 0.14f, cx + r * 0.12f, cy - r * 0.10f)
                lineTo(cx + r * 0.42f, cy - r * 0.34f) // Right tall fox ear tip
                lineTo(cx + r * 0.30f, cy + r * 0.08f)
                quadraticTo(cx + r * 0.28f, cy + r * 0.34f, cx, cy + r * 0.56f)
                close()
            }
            drawPath(foxFace, color = inkBody)
            drawPath(
                foxFace,
                brush = Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.58f), inkBody))
            )
            drawPath(foxFace, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // Inner Ear Cinnabar Detail
            for (side in listOf(-1f, 1f)) {
                val earInner = Path().apply {
                    moveTo(cx + side * r * 0.16f, cy - r * 0.06f)
                    lineTo(cx + side * r * 0.35f, cy - r * 0.26f)
                    lineTo(cx + side * r * 0.24f, cy + r * 0.02f)
                    close()
                }
                drawPath(earInner, color = cinnabarAccent.copy(alpha = 0.7f))
            }

            // Cinnabar Lotus Huadian (额间红莲妖纹) & Enchanting Slit Eyes
            drawCircle(color = cinnabarAccent, radius = r * 0.055f, center = Offset(cx, cy + r * 0.02f))
            drawCircle(color = goldStroke, radius = r * 0.08f, center = Offset(cx, cy + r * 0.02f), style = Stroke(width = fineGoldW))
            drawSpiritEye(Offset(cx - r * 0.14f, cy + r * 0.18f), r * 0.052f, GoldLight, goldStroke)
            drawSpiritEye(Offset(cx + r * 0.14f, cy + r * 0.18f), r * 0.052f, GoldLight, goldStroke)
        }

        "chenghuang" -> {
            // 乘黄祥兽: 白民之国瑞兽，状如狐，背生双曲金龙角，踏日追风，乘之寿二千岁
            // A. Longevity Solar Halo & Auspicious Ribbons
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldLight.copy(alpha = 0.50f), primaryColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cx, cy - r * 0.42f),
                    radius = r * 0.36f
                ),
                radius = r * 0.36f,
                center = Offset(cx, cy - r * 0.42f)
            )

            // B. Prancing Celestial Fox-Steed Silhouette
            val steedBody = Path().apply {
                moveTo(cx - r * 0.62f, cy + r * 0.42f) // Hind legs
                quadraticTo(cx - r * 0.48f, cy + r * 0.02f, cx - r * 0.12f, cy + r * 0.04f) // Back saddle
                quadraticTo(cx + r * 0.18f, cy + r * 0.04f, cx + r * 0.32f, cy - r * 0.34f) // Arched neck
                lineTo(cx + r * 0.56f, cy - r * 0.28f) // Snout
                lineTo(cx + r * 0.42f, cy - r * 0.04f) // Chest
                lineTo(cx + r * 0.64f, cy + r * 0.38f) // Front leaping legs
                quadraticTo(cx + r * 0.12f, cy + r * 0.28f, cx - r * 0.62f, cy + r * 0.42f)
                close()
            }
            drawPath(steedBody, color = inkBody)
            drawPath(
                steedBody,
                brush = Brush.linearGradient(
                    colors = listOf(GoldLight.copy(alpha = 0.85f), primaryColor.copy(alpha = 0.75f), inkShade)
                )
            )
            drawPath(steedBody, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            drawSpiritEye(Offset(cx + r * 0.38f, cy - r * 0.26f), r * 0.042f, cinnabarAccent, goldStroke, verticalSlit = false)

            // Flowing Golden Tail
            val tail = Path().apply {
                moveTo(cx - r * 0.46f, cy + r * 0.16f)
                cubicTo(cx - r * 0.88f, cy - r * 0.05f, cx - r * 0.86f, cy + r * 0.48f, cx - r * 0.48f, cy + r * 0.56f)
            }
            drawPath(tail, color = goldStroke, style = Stroke(width = strokeW * 1.4f, cap = StrokeCap.Round))

            // C. Iconic Twin Dragon-Horns Growing from the Back (其背上有角)
            for (side in listOf(-1f, 1f)) {
                val backHorn = Path().apply {
                    moveTo(cx - r * 0.05f + side * r * 0.08f, cy + r * 0.04f)
                    cubicTo(
                        cx + side * r * 0.36f, cy - r * 0.32f,
                        cx + side * r * 0.28f, cy - r * 0.66f,
                        cx + side * r * 0.06f, cy - r * 0.82f
                    )
                }
                drawPath(backHorn, color = cinnabarAccent, style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round))
                drawPath(backHorn, color = goldStroke, style = Stroke(width = fineGoldW * 1.3f, cap = StrokeCap.Round))
            }
            drawCircle(color = cinnabarAccent, radius = r * 0.09f, center = Offset(cx, cy - r * 0.48f))
            drawCircle(color = goldStroke, radius = r * 0.12f, center = Offset(cx, cy - r * 0.48f), style = Stroke(width = fineGoldW))
        }

        "bifang" -> {
            // 毕方神鸟: 章莪山火兆神禽，状如鹤，青质赤文，白喙修颈，一足踏幽火
            // A. Spread Teal-Jade Crane Wings Patterned with Cinnabar Flame Brocade (赤文青质)
            for (side in listOf(-1f, 1f)) {
                val craneWing = Path().apply {
                    moveTo(cx, cy - r * 0.14f)
                    cubicTo(
                        cx + side * r * 0.68f, cy - r * 0.58f * breath,
                        cx + side * r * 0.92f, cy - r * 0.04f,
                        cx + side * r * 0.58f, cy + r * 0.24f
                    )
                    lineTo(cx, cy + r * 0.08f)
                    close()
                }
                drawPath(craneWing, color = Color(0xFF00B4D8).copy(alpha = 0.72f)) // 青质
                drawPath(craneWing, color = cinnabarAccent, style = Stroke(width = strokeW, join = StrokeJoin.Round)) // 赤文

                // Cinnabar Flame Markings inside the Teal Wings
                for (m in 1..3) {
                    val mx = cx + side * r * (0.22f + m * 0.16f)
                    val my = cy - r * (0.24f - m * 0.08f)
                    drawLine(
                        color = cinnabarAccent,
                        start = Offset(cx + side * r * 0.10f, cy - r * 0.06f),
                        end = Offset(mx, my),
                        strokeWidth = fineGoldW * 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // B. Slender Crane Neck, Crown Plume & Long Ivory-White Beak (白喙)
            val neck = Path().apply {
                moveTo(cx, cy + r * 0.08f)
                quadraticTo(cx - r * 0.14f, cy - r * 0.22f, cx - r * 0.04f, cy - r * 0.46f)
            }
            drawPath(neck, color = goldStroke, style = Stroke(width = strokeW * 1.4f, cap = StrokeCap.Round))
            // Long White Beak Pointing Skyward
            val whiteBeak = Path().apply {
                moveTo(cx - r * 0.06f, cy - r * 0.46f)
                lineTo(cx + r * 0.04f, cy - r * 0.44f)
                lineTo(cx + r * 0.32f, cy - r * 0.84f)
                close()
            }
            drawPath(whiteBeak, color = Color.White)
            drawPath(whiteBeak, color = goldStroke, style = Stroke(width = fineGoldW))
            drawSpiritEye(Offset(cx - r * 0.02f, cy - r * 0.46f), r * 0.042f, cinnabarAccent, goldStroke, verticalSlit = false)

            // C. Iconic Single Crane Leg Surrounded by Ghost Flames (一足踏火)
            drawLine(
                color = goldStroke,
                start = Offset(cx, cy + r * 0.08f),
                end = Offset(cx, cy + r * 0.80f),
                strokeWidth = strokeW * 1.3f,
                cap = StrokeCap.Round
            )
            // Claw toes at base
            drawLine(goldStroke, Offset(cx - r * 0.14f, cy + r * 0.82f), Offset(cx + r * 0.14f, cy + r * 0.82f), fineGoldW * 1.3f)
            // Floating Fire Wisp Orbs
            drawCircle(color = cinnabarAccent, radius = r * 0.065f, center = Offset(cx - r * 0.26f, cy + r * 0.56f))
            drawCircle(color = Color(0xFF64DFDF), radius = r * 0.055f, center = Offset(cx + r * 0.26f, cy + r * 0.48f))
        }

        "jiaoren" -> {
            // 鲛人灵姬: 南海归墟灵族，珊瑚金冠，轻纱鱼尾曼妙，鲛绡竖琴，泣泪成珠
            // A. Iridescent Scaled Merfolk Tail & Translucent Veil Caudal Fin
            val merTail = Path().apply {
                moveTo(cx - r * 0.12f, cy - r * 0.04f)
                cubicTo(
                    cx - r * 0.48f, cy + r * 0.36f,
                    cx + r * 0.08f, cy + r * 0.68f,
                    cx + r * 0.46f, cy + r * 0.36f
                )
                lineTo(cx + r * 0.78f, cy + r * 0.66f) // Lower fin lobe
                quadraticTo(cx + r * 0.62f, cy + r * 0.32f, cx + r * 0.82f, cy + r * 0.08f) // Upper fin lobe
                lineTo(cx + r * 0.42f, cy + r * 0.22f)
                cubicTo(
                    cx + r * 0.12f, cy + r * 0.44f,
                    cx - r * 0.18f, cy + r * 0.22f,
                    cx + r * 0.08f, cy - r * 0.04f
                )
                close()
            }
            drawPath(
                merTail,
                brush = Brush.linearGradient(
                    colors = listOf(primaryColor, secondaryColor, GoldLight.copy(alpha = 0.75f))
                )
            )
            drawPath(merTail, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // B. Graceful Upper Silhouette, Flowing Abyssal Hair & Golden Coral Crown
            val hairFlow = Path().apply {
                moveTo(cx - r * 0.06f, cy - r * 0.46f)
                cubicTo(cx - r * 0.58f, cy - r * 0.38f, cx - r * 0.68f, cy + r * 0.08f, cx - r * 0.42f, cy + r * 0.28f)
            }
            drawPath(hairFlow, color = primaryColor.copy(alpha = 0.65f), style = Stroke(width = strokeW * 1.8f, cap = StrokeCap.Round))
            drawCircle(color = inkBody, radius = r * 0.16f, center = Offset(cx - r * 0.04f, cy - r * 0.36f))
            drawCircle(color = goldStroke, radius = r * 0.16f, center = Offset(cx - r * 0.04f, cy - r * 0.36f), style = Stroke(width = strokeW))
            // Coral Crown Spikes
            drawLine(goldStroke, Offset(cx - r * 0.12f, cy - r * 0.52f), Offset(cx - r * 0.20f, cy - r * 0.72f), fineGoldW * 1.3f, StrokeCap.Round)
            drawLine(goldStroke, Offset(cx - r * 0.04f, cy - r * 0.54f), Offset(cx - r * 0.04f, cy - r * 0.78f), strokeW, StrokeCap.Round)
            drawLine(goldStroke, Offset(cx + r * 0.04f, cy - r * 0.52f), Offset(cx + r * 0.12f, cy - r * 0.72f), fineGoldW * 1.3f, StrokeCap.Round)
            drawCircle(cinnabarAccent, radius = r * 0.045f, center = Offset(cx - r * 0.04f, cy - r * 0.78f))

            // C. Luminous Weeping Tear Pearls with Water Ripples (泣泪成珠)
            val pearls = listOf(
                Offset(cx - r * 0.48f, cy - r * 0.14f),
                Offset(cx + r * 0.38f, cy - r * 0.26f),
                Offset(cx - r * 0.34f, cy + r * 0.52f),
                Offset(cx + r * 0.18f, cy - r * 0.04f)
            )
            pearls.forEachIndexed { idx, pt ->
                val pulseR = r * (0.055f + (idx % 2) * 0.015f)
                drawCircle(color = Color.White, radius = pulseR, center = pt)
                drawCircle(color = goldStroke, radius = pulseR * 1.45f, center = pt, style = Stroke(width = fineGoldW))
            }
        }

        "kunpeng" -> {
            // 逍遥鲲鹏: 北冥化鹏，太极阴阳双生构图（上为垂天金鹏展翼，下为北冥巨鲲潜渊）
            // A. Upper Yang: Colossal Golden Roc Wings Spanning the Nine Heavens (垂天大鹏)
            val pengWings = Path().apply {
                moveTo(cx - r * 0.86f, cy - r * 0.04f)
                cubicTo(cx - r * 0.48f, cy - r * 0.88f * breath, cx + r * 0.48f, cy - r * 0.88f * breath, cx + r * 0.86f, cy - r * 0.04f)
                quadraticTo(cx + r * 0.35f, cy - r * 0.42f, cx, cy - r * 0.22f)
                quadraticTo(cx - r * 0.35f, cy - r * 0.42f, cx - r * 0.86f, cy - r * 0.04f)
                close()
            }
            drawPath(
                pengWings,
                brush = Brush.linearGradient(
                    colors = listOf(GoldLight, cinnabarAccent, GoldSecondary),
                    start = Offset(cx - r * 0.8f, cy - r * 0.5f),
                    end = Offset(cx + r * 0.8f, cy - r * 0.1f)
                )
            )
            drawPath(pengWings, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            // Peng Crown & Golden Eye
            drawSpiritEye(Offset(cx, cy - r * 0.46f), r * 0.052f, cinnabarAccent, goldStroke, verticalSlit = false)

            // B. Lower Yin: Deep-Sea Leviathan Whale-Fish Kun (北冥巨鲲)
            val kunBody = Path().apply {
                moveTo(cx + r * 0.82f, cy + r * 0.12f)
                cubicTo(cx + r * 0.45f, cy + r * 0.88f, cx - r * 0.45f, cy + r * 0.88f, cx - r * 0.82f, cy + r * 0.12f)
                quadraticTo(cx - r * 0.28f, cy + r * 0.44f, cx + r * 0.22f, cy + r * 0.32f)
                close()
            }
            drawPath(
                kunBody,
                brush = Brush.linearGradient(
                    colors = listOf(primaryColor, Color(0xFF03045E), secondaryColor),
                    start = Offset(cx - r * 0.7f, cy + r * 0.6f),
                    end = Offset(cx + r * 0.7f, cy + r * 0.2f)
                )
            )
            drawPath(kunBody, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            // Bioluminescent Runes on Kun's Back
            for (b in -2..2) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = r * 0.028f,
                    center = Offset(cx + b * r * 0.18f, cy + r * 0.52f)
                )
            }

            // C. Central Taiji Metamorphosis Core (鲲鹏化生太极眼)
            drawCircle(color = inkBody, radius = r * 0.13f, center = Offset(cx, cy))
            drawCircle(color = goldStroke, radius = r * 0.13f, center = Offset(cx, cy), style = Stroke(width = strokeW))
            drawCircle(color = cinnabarAccent, radius = r * 0.06f, center = Offset(cx, cy))
        }

        "diting" -> {
            // 幽冥谛听: 地藏座下瑞兽，虎头、独角、犬耳、龙身、破妄双金瞳、九幽音波金莲
            // A. Concentric Acoustic Truth-Listening Ripples (九幽辨妄音波环)
            for (ring in 1..3) {
                drawCircle(
                    color = goldStroke.copy(alpha = 0.45f - ring * 0.10f),
                    radius = r * (0.42f + ring * 0.14f),
                    center = Offset(cx, cy + r * 0.08f),
                    style = Stroke(
                        width = fineGoldW,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.12f, r * 0.06f), 0f)
                    )
                )
            }

            // B. Oversized Fanned Canine Listening Ears (伏地大犬耳)
            for (side in listOf(-1f, 1f)) {
                val ear = Path().apply {
                    moveTo(cx + side * r * 0.20f, cy - r * 0.18f)
                    quadraticTo(cx + side * r * 0.82f, cy - r * 0.52f, cx + side * r * 0.74f, cy + r * 0.04f)
                    quadraticTo(cx + side * r * 0.52f, cy + r * 0.24f, cx + side * r * 0.26f, cy + r * 0.12f)
                    close()
                }
                drawPath(ear, color = inkBody)
                drawPath(ear, color = primaryColor.copy(alpha = 0.58f))
                drawPath(ear, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            }

            // C. Sculpted Tiger-Dragon Head & Towering Single Crystal Rhino Horn (通天独犀角)
            val head = Path().apply {
                moveTo(cx - r * 0.34f, cy - r * 0.24f)
                lineTo(cx + r * 0.34f, cy - r * 0.24f)
                lineTo(cx + r * 0.38f, cy + r * 0.26f)
                lineTo(cx, cy + r * 0.56f)
                lineTo(cx - r * 0.38f, cy + r * 0.26f)
                close()
            }
            drawPath(head, color = inkBody)
            drawPath(head, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // Single Towering Rhino Horn
            val rhinoHorn = Path().apply {
                moveTo(cx - r * 0.12f, cy - r * 0.20f)
                lineTo(cx, cy - r * 0.84f)
                lineTo(cx + r * 0.12f, cy - r * 0.20f)
                close()
            }
            drawPath(
                rhinoHorn,
                brush = Brush.verticalGradient(listOf(GoldLight, cinnabarAccent, inkBody))
            )
            drawPath(rhinoHorn, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // Twin Truth-Piercing Golden Eyes (破妄金瞳)
            drawSpiritEye(Offset(cx - r * 0.16f, cy + r * 0.08f), r * 0.072f, GoldLight, cinnabarAccent)
            drawSpiritEye(Offset(cx + r * 0.16f, cy + r * 0.08f), r * 0.072f, GoldLight, cinnabarAccent)
        }

        "lushou" -> {
            // 瑶林鹿蜀: 杻阳山瑞兽，状如马而白首，其文如虎而赤尾，佩之宜子孙
            // A. Leaping Tiger-Striped Steed Body (状如马，其文如虎)
            val body = Path().apply {
                moveTo(cx - r * 0.48f, cy + r * 0.36f)
                quadraticTo(cx - r * 0.32f, cy - r * 0.06f, cx + r * 0.14f, cy + r * 0.02f)
                lineTo(cx + r * 0.32f, cy + r * 0.38f)
                close()
            }
            drawPath(body, color = primaryColor.copy(alpha = 0.78f))
            drawPath(body, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            // Tiger Stripes across Back
            for (s in -1..1) {
                drawLine(
                    color = inkBody,
                    start = Offset(cx + s * r * 0.12f, cy + r * 0.04f),
                    end = Offset(cx + s * r * 0.10f, cy + r * 0.24f),
                    strokeWidth = fineGoldW * 1.6f,
                    cap = StrokeCap.Round
                )
            }

            // B. Snow-White Crowned Head & Branching Golden Antlers (白首金角)
            val whiteHead = Path().apply {
                moveTo(cx - r * 0.22f, cy + r * 0.06f)
                quadraticTo(cx - r * 0.34f, cy - r * 0.36f, cx - r * 0.08f, cy - r * 0.38f)
                lineTo(cx - r * 0.38f, cy - r * 0.22f)
                close()
            }
            drawCircle(color = Color.White, radius = r * 0.21f, center = Offset(cx - r * 0.16f, cy - r * 0.14f))
            drawCircle(color = goldStroke, radius = r * 0.21f, center = Offset(cx - r * 0.16f, cy - r * 0.14f), style = Stroke(width = strokeW))
            drawSpiritEye(Offset(cx - r * 0.20f, cy - r * 0.16f), r * 0.042f, cinnabarAccent, goldStroke, verticalSlit = false)

            // Branching Antlers
            for (side in listOf(-1f, 1f)) {
                val antler = Path().apply {
                    moveTo(cx - r * 0.14f + side * r * 0.06f, cy - r * 0.32f)
                    quadraticTo(cx - r * 0.14f + side * r * 0.32f, cy - r * 0.56f, cx - r * 0.14f + side * r * 0.24f, cy - r * 0.78f)
                }
                drawPath(antler, color = goldStroke, style = Stroke(width = strokeW, cap = StrokeCap.Round))
            }

            // C. Dramatic Flowing Vermilion-Red Tail (赤尾如霞)
            val crimsonTail = Path().apply {
                moveTo(cx + r * 0.14f, cy + r * 0.10f)
                cubicTo(
                    cx + r * 0.68f, cy - r * 0.12f,
                    cx + r * 0.86f, cy + r * 0.48f,
                    cx + r * 0.28f, cy + r * 0.76f
                )
            }
            drawPath(crimsonTail, color = cinnabarAccent, style = Stroke(width = strokeW * 2.2f, cap = StrokeCap.Round))
            drawPath(crimsonTail, color = goldStroke, style = Stroke(width = fineGoldW * 1.2f, cap = StrokeCap.Round))
        }

        "zhujian" -> {
            // 单耳诸犍: 北山经凶猛异兽，人面豹身，牛耳一目，长尾盘环周身，啸声裂金石
            // A. Coiled Armored Serpentine Leopard Tail Looping Around Perimeter (居则盘其尾)
            drawCircle(
                color = inkBody,
                radius = r * 0.62f,
                center = Offset(cx, cy + r * 0.04f),
                style = Stroke(width = strokeW * 2.4f)
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.85f),
                radius = r * 0.62f,
                center = Offset(cx, cy + r * 0.04f),
                style = Stroke(
                    width = strokeW * 1.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.18f, r * 0.08f), 0f)
                )
            )
            drawCircle(
                color = goldStroke,
                radius = r * 0.62f,
                center = Offset(cx, cy + r * 0.04f),
                style = Stroke(width = fineGoldW * 1.2f)
            )

            // B. Asymmetrical Giant Single Ox-Ear on Left (单耳)
            val singleEar = Path().apply {
                moveTo(cx - r * 0.18f, cy - r * 0.22f)
                quadraticTo(cx - r * 0.76f, cy - r * 0.68f, cx - r * 0.64f, cy - r * 0.12f)
                close()
            }
            drawPath(singleEar, color = primaryColor)
            drawPath(singleEar, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // C. Fierce Leopard-Deity Mask & Hypnotic Cyclops Eye (一目金睛)
            drawCircle(color = inkBody, radius = r * 0.34f, center = Offset(cx, cy))
            drawCircle(color = goldStroke, radius = r * 0.34f, center = Offset(cx, cy), style = Stroke(width = strokeW * 1.2f))
            // Central Cyclops Eye
            drawSpiritEye(Offset(cx, cy - r * 0.04f), r * 0.15f, cinnabarAccent, goldStroke, verticalSlit = true)
            // Roaring Fangs at Lower Jaw
            drawLine(goldStroke, Offset(cx - r * 0.16f, cy + r * 0.22f), Offset(cx + r * 0.16f, cy + r * 0.22f), strokeW, StrokeCap.Round)
        }

        "eshou" -> {
            // 巧言讹兽: 西南荒仙兔，状若菟，人面能言，真假太极幻泡，玉耳生辉
            // A. Long Translucent Jade-Gold Rabbit Ears with Cinnabar Inner Veins
            for (side in listOf(-1f, 1f)) {
                val ear = Path().apply {
                    moveTo(cx + side * r * 0.10f, cy - r * 0.02f)
                    cubicTo(
                        cx + side * r * 0.48f, cy - r * 0.56f,
                        cx + side * r * 0.32f, cy - r * 0.88f,
                        cx + side * r * 0.06f, cy - r * 0.78f
                    )
                    quadraticTo(cx + side * r * 0.02f, cy - r * 0.42f, cx + side * r * 0.10f, cy - r * 0.02f)
                    close()
                }
                drawPath(ear, color = primaryColor.copy(alpha = 0.76f))
                drawPath(ear, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
                drawLine(
                    color = cinnabarAccent.copy(alpha = 0.75f),
                    start = Offset(cx + side * r * 0.12f, cy - r * 0.14f),
                    end = Offset(cx + side * r * 0.18f, cy - r * 0.64f),
                    strokeWidth = fineGoldW * 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // B. Jade Rabbit Spirit Face & Mystic Smile
            drawCircle(color = inkBody, radius = r * 0.32f, center = Offset(cx, cy + r * 0.20f))
            drawCircle(color = primaryColor.copy(alpha = 0.35f), radius = r * 0.32f, center = Offset(cx, cy + r * 0.20f))
            drawCircle(color = goldStroke, radius = r * 0.32f, center = Offset(cx, cy + r * 0.20f), style = Stroke(width = strokeW))
            drawSpiritEye(Offset(cx - r * 0.12f, cy + r * 0.16f), r * 0.048f, cinnabarAccent, goldStroke, verticalSlit = false)
            drawSpiritEye(Offset(cx + r * 0.12f, cy + r * 0.16f), r * 0.048f, GoldLight, goldStroke, verticalSlit = false)

            // C. Twin Swirling Truth/Illusion Mirage Bubbles (真妄双生幻泡)
            val bubbleLeft = Offset(cx - r * 0.56f, cy - r * 0.08f)
            val bubbleRight = Offset(cx + r * 0.56f, cy - r * 0.18f)
            drawCircle(color = cinnabarAccent.copy(alpha = 0.45f), radius = r * 0.15f, center = bubbleRight)
            drawCircle(color = goldStroke, radius = r * 0.15f, center = bubbleRight, style = Stroke(width = fineGoldW * 1.3f))
            drawCircle(color = primaryColor.copy(alpha = 0.45f), radius = r * 0.12f, center = bubbleLeft)
            drawCircle(color = goldStroke, radius = r * 0.12f, center = bubbleLeft, style = Stroke(width = fineGoldW * 1.3f))
        }

        "chiyanhu" -> {
            // 赤焰赤狐: 南山经灵火赤狐，跃火流光身姿，尾尖盛开三层红莲业火
            // A. Voluminous Upturned Flame Tail Erupting into a Lotus Fire-Bloom
            val flameTail = Path().apply {
                moveTo(cx - r * 0.18f, cy + r * 0.46f)
                cubicTo(
                    cx + r * 0.78f, cy + r * 0.52f,
                    cx + r * 0.76f, cy - r * 0.42f,
                    cx + r * 0.06f, cy - r * 0.78f
                )
                cubicTo(
                    cx - r * 0.22f, cy - r * 0.36f,
                    cx + r * 0.18f, cy + r * 0.08f,
                    cx - r * 0.18f, cy + r * 0.46f
                )
                close()
            }
            drawPath(
                flameTail,
                brush = Brush.verticalGradient(listOf(GoldLight, cinnabarAccent, primaryColor))
            )
            drawPath(flameTail, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // B. Sleek Crimson Fox Head & Alert Ears in Foreground
            val foxHead = Path().apply {
                moveTo(cx - r * 0.22f, cy + r * 0.52f)
                lineTo(cx - r * 0.46f, cy + r * 0.08f)
                lineTo(cx - r * 0.48f, cy - r * 0.28f)
                lineTo(cx - r * 0.24f, cy - r * 0.08f)
                lineTo(cx - r * 0.04f, cy - r * 0.26f)
                lineTo(cx + r * 0.02f, cy + r * 0.12f)
                close()
            }
            drawPath(foxHead, color = inkBody)
            drawPath(foxHead, color = primaryColor.copy(alpha = 0.72f))
            drawPath(foxHead, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            drawSpiritEye(Offset(cx - r * 0.22f, cy + r * 0.16f), r * 0.048f, GoldLight, goldStroke)

            // C. Blazing Lotus Fire-Pearl at Tail Tip (尾尖红莲灵火)
            val fireTip = Offset(cx + r * 0.06f, cy - r * 0.66f)
            drawCircle(color = GoldLight.copy(alpha = 0.55f), radius = r * 0.18f * breath, center = fireTip)
            drawCircle(color = cinnabarAccent, radius = r * 0.10f, center = fireTip)
            drawCircle(color = goldStroke, radius = r * 0.13f, center = fireTip, style = Stroke(width = fineGoldW * 1.2f))
        }

        "handixiong" -> {
            // 撼地灵熊: 昆仑玄岩巨熊，六棱重装山岳岩甲，熔金地脉裂纹，咆哮震地波
            // A. Layered Hexagonal Basalt-Gold Mountain Armor Silhouette
            val armor = Path().apply {
                moveTo(cx, cy - r * 0.68f)
                lineTo(cx + r * 0.66f, cy - r * 0.20f)
                lineTo(cx + r * 0.54f, cy + r * 0.60f)
                lineTo(cx - r * 0.54f, cy + r * 0.60f)
                lineTo(cx - r * 0.66f, cy - r * 0.20f)
                close()
            }
            drawPath(armor, color = inkBody)
            drawPath(
                armor,
                brush = Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.72f), inkShade, InkBlack))
            )
            drawPath(armor, color = goldStroke, style = Stroke(width = strokeW * 1.35f, join = StrokeJoin.Bevel))

            // Round armored bear ears
            drawCircle(color = inkBody, radius = r * 0.14f, center = Offset(cx - r * 0.40f, cy - r * 0.50f))
            drawCircle(color = goldStroke, radius = r * 0.14f, center = Offset(cx - r * 0.40f, cy - r * 0.50f), style = Stroke(width = strokeW))
            drawCircle(color = inkBody, radius = r * 0.14f, center = Offset(cx + r * 0.40f, cy - r * 0.50f))
            drawCircle(color = goldStroke, radius = r * 0.14f, center = Offset(cx + r * 0.40f, cy - r * 0.50f), style = Stroke(width = strokeW))

            // B. Glowing Magma-Gold Tectonic Fissures & Kunlun Mountain Sigil on Chest
            val mountainRune = Path().apply {
                moveTo(cx - r * 0.34f, cy + r * 0.38f)
                lineTo(cx - r * 0.18f, cy + r * 0.12f)
                lineTo(cx, cy + r * 0.28f)
                lineTo(cx, cy - r * 0.04f)
                lineTo(cx + r * 0.18f, cy + r * 0.28f)
                lineTo(cx + r * 0.34f, cy + r * 0.12f)
            }
            drawPath(mountainRune, color = cinnabarAccent, style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(mountainRune, color = goldStroke, style = Stroke(width = fineGoldW, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Fierce Amber Eyes
            drawSpiritEye(Offset(cx - r * 0.20f, cy - r * 0.18f), r * 0.058f, GoldLight, cinnabarAccent, verticalSlit = false)
            drawSpiritEye(Offset(cx + r * 0.20f, cy - r * 0.18f), r * 0.058f, GoldLight, cinnabarAccent, verticalSlit = false)
        }

        else -> {
            // youmingmao (幽冥夜猫): 九幽踏影灵猫，双尾摇曳，额刻弦月，双瞳一金一蓝，暗影三爪裂痕
            // A. Twin Forked Shadow Tails Swaying Behind
            for (side in listOf(-1f, 1f)) {
                val shadowTail = Path().apply {
                    moveTo(cx + side * r * 0.15f, cy + r * 0.42f)
                    cubicTo(
                        cx + side * r * 0.78f, cy + r * 0.35f,
                        cx + side * r * 0.84f, cy - r * 0.25f,
                        cx + side * r * 0.58f, cy - r * 0.66f
                    )
                }
                drawPath(shadowTail, color = primaryColor.copy(alpha = 0.65f), style = Stroke(width = strokeW * 1.4f, cap = StrokeCap.Round))
                drawPath(shadowTail, color = goldStroke, style = Stroke(width = fineGoldW, cap = StrokeCap.Round))
            }

            // B. Sleek Lynx-Cat Head with Tufted Ears
            val catHead = Path().apply {
                moveTo(cx - r * 0.44f, cy + r * 0.16f)
                lineTo(cx - r * 0.52f, cy - r * 0.62f) // Left tufted ear
                lineTo(cx - r * 0.14f, cy - r * 0.26f)
                lineTo(cx + r * 0.14f, cy - r * 0.26f)
                lineTo(cx + r * 0.52f, cy - r * 0.62f) // Right tufted ear
                lineTo(cx + r * 0.44f, cy + r * 0.16f)
                quadraticTo(cx, cy + r * 0.64f, cx - r * 0.44f, cy + r * 0.16f)
                close()
            }
            drawPath(catHead, color = inkBody)
            drawPath(
                catHead,
                brush = Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.52f), inkBody))
            )
            drawPath(catHead, color = goldStroke, style = Stroke(width = strokeW, join = StrokeJoin.Round))

            // Forehead Crescent Moon Sigil (额间幽冥弦月)
            drawCircle(
                color = goldStroke,
                radius = r * 0.085f,
                center = Offset(cx, cy - r * 0.14f),
                style = Stroke(width = fineGoldW * 1.3f)
            )

            // C. Iconic Heterochromatic Eyes: Left Imperial Gold, Right Netherworld Icy-Cyan (双瞳一金一蓝)
            drawSpiritEye(Offset(cx - r * 0.18f, cy + r * 0.06f), r * 0.095f, GoldLight, goldStroke, verticalSlit = true)
            drawSpiritEye(Offset(cx + r * 0.18f, cy + r * 0.06f), r * 0.095f, Color(0xFF00F5D4), goldStroke, verticalSlit = true)

            // D. Three Phantom Shadow-Claw Slash Marks Across Bottom
            for (c in -1..1) {
                drawLine(
                    color = cinnabarAccent,
                    start = Offset(cx - r * 0.28f + c * r * 0.08f, cy + r * 0.36f + c * r * 0.06f),
                    end = Offset(cx + r * 0.28f + c * r * 0.08f, cy + r * 0.58f + c * r * 0.06f),
                    strokeWidth = fineGoldW * 1.35f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


