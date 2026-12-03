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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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

    val animPhase = if (animated) {
        val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "portrait_aura_${spirit.id}")
        val animatedPhase by infiniteTransition.animateFloat(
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
        animatedPhase
    } else {
        0f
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
                tiltYawDeg = if (animated) sin(animPhase) * 6.5f else 0f,
                tiltPitchDeg = if (animated) cos(animPhase * 0.75f) * 3.5f else 0f,
                zoomScale = 1.08f,
                hoverOffsetYPx = 0f,
                spotlightPhase = animPhase,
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

