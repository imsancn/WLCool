package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel
import kotlin.math.*

/**
 * Miniature Weather Archetypes derived from Celestial Shichen & Shan Hai Jing Realms
 */
enum class MiniatureWeatherType(
    val title: String,
    val poeticTag: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val skyTint: Color
) {
    RAIN_MIST(
        title = "玄冥灵雨",
        poeticTag = "寒雨斜织 · 沧溟水墨生涟漪",
        primaryColor = ElementWater,
        secondaryColor = Color(0xFF7DD3FC),
        skyTint = Color(0xFF0C2233)
    ),
    FIREFLY_POLLEN(
        title = "仙木流萤",
        poeticTag = "紫气东来 · 青丘花雾浮灵萤",
        primaryColor = ElementWood,
        secondaryColor = Color(0xFFA7F3D0),
        skyTint = Color(0xFF0B241E)
    ),
    EMBER_ASH(
        title = "离火焚风",
        poeticTag = "大日凌空 · 南明朱焰舞流灰",
        primaryColor = ElementFire,
        secondaryColor = GoldLight,
        skyTint = Color(0xFF28130B)
    ),
    SAND_STAR(
        title = "星陨流沙",
        poeticTag = "山岳凝罡 · 不周玄黄浮星砂",
        primaryColor = ElementEarth,
        secondaryColor = Color(0xFFFDE68A),
        skyTint = Color(0xFF231B0B)
    ),
    FROST_BLADE(
        title = "庚金剑霜",
        poeticTag = "太白金芒 · 昆仑凛霜化剑气",
        primaryColor = ElementMetal,
        secondaryColor = Color(0xFFCBD5E1),
        skyTint = Color(0xFF141C24)
    ),
    THUNDER_STORM(
        title = "九霄雷暴",
        poeticTag = "紫电惊雷 · 雷泽万钧裂玄穹",
        primaryColor = ElementThunder,
        secondaryColor = CinnabarLight,
        skyTint = Color(0xFF1B1029)
    )
}

/**
 * Secondary Realm Micro-Climate derived from a SpiritPet's realm and spawnCondition
 */
enum class RealmMicroClimate(
    val realmTitle: String,
    val effectDesc: String,
    val accentColor: Color
) {
    KUNLUN_SNOW("昆仑寒巅 · 瑶池瑞雪", "冰晶雪花与云海瑞气交织", Color(0xFFE0F2FE)),
    BEIMING_ABYSS("北冥寒渊 · 鲲鹏涡流", "深海灵泡与幽冥暗流涌动", Color(0xFF38BDF8)),
    NANMING_VOLCANO("南明离火 · 梧桐金烬", "涅槃金羽与火山赤霞升腾", Color(0xFFFB923C)),
    QINGQIU_BLOSSOM("青丘桃源 · 狐火落英", "绯红花瓣与青碧狐火飘摇", Color(0xFFF472B6)),
    LEIZE_TEMPEST("雷泽幽谷 · 龙吟电弧", "球形雷珠与古篆雷纹闪烁", Color(0xFFC084FC)),
    BUZHOU_GRAVITY("不周天柱 · 混沌浮石", "失重玄黄微尘与星辰碎片悬浮", Color(0xFFFBBF24))
}

/**
 * Represents a passive touch-triggered water-ink ripple on the Xuan paper backdrop
 */
data class TouchInkRipple(
    val position: Offset,
    val createdAtMs: Long
)

/**
 * Non-consuming pointer observer that records taps to emit ethereal ink-water ripples
 * without interfering with LazyColumn scrolling or Card click events.
 */
fun Modifier.observeInkRipples(
    onEmitRipple: (Offset) -> Unit
): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val downChange = event.changes.firstOrNull { it.pressed && !it.previousPressed }
            if (downChange != null) {
                onEmitRipple(downChange.position)
            }
        }
    }
}

/**
 * Resolves the primary MiniatureWeatherType from CelestialState
 */
fun resolveWeatherFromCelestial(celestialState: WanlingViewModel.CelestialState): MiniatureWeatherType {
    return when (celestialState.elementAffinity) {
        SpiritElement.WATER -> MiniatureWeatherType.RAIN_MIST
        SpiritElement.WOOD -> MiniatureWeatherType.FIREFLY_POLLEN
        SpiritElement.FIRE -> MiniatureWeatherType.EMBER_ASH
        SpiritElement.EARTH -> MiniatureWeatherType.SAND_STAR
        SpiritElement.METAL -> MiniatureWeatherType.FROST_BLADE
        SpiritElement.THUNDER -> MiniatureWeatherType.THUNDER_STORM
    }
}

/**
 * Resolves the secondary RealmMicroClimate from a SpiritPet's realm and spawnCondition
 */
fun resolveRealmMicroClimate(spirit: SpiritPet): RealmMicroClimate {
    val combined = "${spirit.realm} ${spirit.spawnCondition}"
    return when {
        combined.contains("北冥") || combined.contains("东海") || combined.contains("碧波") || combined.contains("渊") ->
            RealmMicroClimate.BEIMING_ABYSS
        combined.contains("火山") || combined.contains("南明") || combined.contains("赤") || combined.contains("炎") || combined.contains("大日") ->
            RealmMicroClimate.NANMING_VOLCANO
        combined.contains("青丘") || combined.contains("建木") || combined.contains("桃") || combined.contains("林") || combined.contains("春") ->
            RealmMicroClimate.QINGQIU_BLOSSOM
        combined.contains("雷") || combined.contains("电") || combined.contains("九霄") ->
            RealmMicroClimate.LEIZE_TEMPEST
        combined.contains("不周") || combined.contains("大荒") || combined.contains("岳") || combined.contains("土") ->
            RealmMicroClimate.BUZHOU_GRAVITY
        else -> RealmMicroClimate.KUNLUN_SNOW
    }
}

/**
 * Animated rotating Taiji & 8-Star Astrolabe Canvas Emblem for CelestialBanner
 */
@Composable
fun CelestialTaijiEmblem(
    accentColor: Color,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "taiji_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing)
        ),
        label = "taiji_angle"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val r = minOf(cx, cy)

        // Outer luminous aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = Offset(cx, cy)
        )

        // Outer rotating dashed Bagua ring
        rotate(degrees = -spinAngle * 0.6f, pivot = Offset(cx, cy)) {
            drawCircle(
                color = GoldLight.copy(alpha = 0.72f),
                radius = r * 0.94f,
                center = Offset(cx, cy),
                style = Stroke(
                    width = 1.3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3.5f), 0f)
                )
            )
        }

        // Inner spinning Yin-Yang Taiji symbol
        rotate(degrees = spinAngle, pivot = Offset(cx, cy)) {
            val innerR = r * 0.72f
            // Yin dark half
            drawCircle(color = InkBlack, radius = innerR, center = Offset(cx, cy))
            // Yang luminous half (right semicircle)
            drawArc(
                color = accentColor.copy(alpha = 0.88f),
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - innerR, cy - innerR),
                size = Size(innerR * 2f, innerR * 2f)
            )
            // Upper Yang bulge
            drawCircle(
                color = accentColor.copy(alpha = 0.88f),
                radius = innerR * 0.5f,
                center = Offset(cx, cy - innerR * 0.5f)
            )
            // Lower Yin bulge
            drawCircle(
                color = InkBlack,
                radius = innerR * 0.5f,
                center = Offset(cx, cy + innerR * 0.5f)
            )
            // Upper Yin eye & Lower Yang eye
            drawCircle(
                color = InkBlack,
                radius = innerR * 0.16f,
                center = Offset(cx, cy - innerR * 0.5f)
            )
            drawCircle(
                color = GoldLight,
                radius = innerR * 0.16f,
                center = Offset(cx, cy + innerR * 0.5f)
            )
            // Crisp golden rim
            drawCircle(
                color = GoldLight.copy(alpha = 0.85f),
                radius = innerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f)
            )
        }
    }
}

/**
 * Full-screen Canvas backdrop combining gold-flecked Xuan-paper texture, multi-layered ink-wash diffusion blotches,
 * celestial heavenly orb, volumetric god-rays, 3-layer Song-Yuan mountain-mist silhouettes,
 * dual-linked miniature weather particles, and interactive touch ink-ripples.
 */
@Composable
fun ShanHaiInkWeatherBackdrop(
    celestialState: WanlingViewModel.CelestialState,
    activeElementFilter: SpiritElement? = null,
    focusedSpirit: SpiritPet? = null,
    captureRitualState: WanlingViewModel.CaptureRitualState? = null,
    touchRipples: List<TouchInkRipple> = emptyList(),
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shanhai_ink_weather_backdrop")

    val continuousPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13500, easing = LinearEasing)
        ),
        label = "continuous_phase"
    )

    val weatherProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing)
        ),
        label = "weather_progress"
    )

    val primaryWeather = resolveWeatherFromCelestial(celestialState)
    val secondaryElement = activeElementFilter ?: focusedSpirit?.element ?: celestialState.elementAffinity
    val realmClimate = focusedSpirit?.let { resolveRealmMicroClimate(it) }

    // Smoothly animate ritual vortex intensity when capturing
    val isRitualActive = captureRitualState != null && captureRitualState.isRunning
    val ritualVortexPull by animateFloatAsState(
        targetValue = if (isRitualActive) 1f else 0f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "ritual_vortex_pull"
    )

    // Frame clock for smooth touch ripple expansion
    var rippleClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(touchRipples.size) {
        if (touchRipples.isNotEmpty()) {
            val endAt = System.currentTimeMillis() + 1300L
            while (System.currentTimeMillis() < endAt) {
                rippleClockMs = System.currentTimeMillis()
                kotlinx.coroutines.delay(16L)
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("shanhai_ink_weather_backdrop")
    ) {
        // 1. Gold-Flecked Xuan-Paper Base & Organic Capillary Ink Blotches (洒金宣纸宿墨晕染层)
        drawXuanPaperInkWashFilter(
            primaryAccent = primaryWeather.primaryColor,
            secondaryAccent = secondaryElement.color,
            skyTint = primaryWeather.skyTint,
            phase = continuousPhase,
            vortexIntensity = ritualVortexPull
        )

        // 2. Celestial Heavenly Orb & Volumetric God-Rays (天穹日月星仪与丁达尔天光)
        drawCelestialHeavenlyBody(
            weatherType = primaryWeather,
            phase = continuousPhase,
            vortexPull = ritualVortexPull
        )
        drawCelestialLightShafts(
            accentColor = primaryWeather.primaryColor,
            secondaryColor = secondaryElement.color,
            phase = continuousPhase
        )

        // 3. Three-Layer Song-Yuan Ink-Wash Mountains with Gilded Ridges & Drifting Cloud Ribbons
        drawBreathingInkMountains(
            primaryAccent = primaryWeather.primaryColor,
            secondaryAccent = secondaryElement.color,
            phase = continuousPhase
        )

        // 4. Primary Celestial Miniature Weather Particles (天道时辰主天象层)
        drawMiniatureWeatherField(
            weatherType = primaryWeather,
            progress = weatherProgress,
            phase = continuousPhase,
            vortexPull = ritualVortexPull,
            vortexCenter = Offset(size.width * 0.5f, size.height * 0.28f),
            densityMultiplier = 1.15f
        )

        // 5. Secondary Realm / Element Filter Resonance Micro-Climate (秘境/筛选双重联动层)
        if (realmClimate != null) {
            drawRealmMicroClimateOverlay(
                climate = realmClimate,
                progress = weatherProgress,
                phase = continuousPhase,
                vortexPull = ritualVortexPull,
                vortexCenter = Offset(size.width * 0.5f, size.height * 0.28f)
            )
        } else if (activeElementFilter != null && activeElementFilter != celestialState.elementAffinity) {
            val filterWeather = when (activeElementFilter) {
                SpiritElement.WATER -> MiniatureWeatherType.RAIN_MIST
                SpiritElement.WOOD -> MiniatureWeatherType.FIREFLY_POLLEN
                SpiritElement.FIRE -> MiniatureWeatherType.EMBER_ASH
                SpiritElement.EARTH -> MiniatureWeatherType.SAND_STAR
                SpiritElement.METAL -> MiniatureWeatherType.FROST_BLADE
                SpiritElement.THUNDER -> MiniatureWeatherType.THUNDER_STORM
            }
            drawMiniatureWeatherField(
                weatherType = filterWeather,
                progress = (weatherProgress + 0.37f) % 1f,
                phase = continuousPhase + 1.2f,
                vortexPull = ritualVortexPull,
                vortexCenter = Offset(size.width * 0.5f, size.height * 0.35f),
                densityMultiplier = 0.6f
            )
        }

        // 6. Interactive Touch Water-Ink Ripples (指尖轻触水墨涟漪)
        if (touchRipples.isNotEmpty()) {
            drawTouchInkRipples(
                ripples = touchRipples,
                nowMs = rippleClockMs,
                accentColor = primaryWeather.primaryColor
            )
        }

        // 7. Outer Ink-Wash Vignette & Dry-Brush Feibai Margin Strokes (四周宿墨暗角与飞白笔韵)
        drawInkVignetteBorder(
            accentColor = primaryWeather.primaryColor,
            phase = continuousPhase
        )
    }
}

/**
 * Draws gold-flecked Xuan-paper grain, capillary ink diffusion blotches, and dry-brush moss splatters
 */
fun DrawScope.drawXuanPaperInkWashFilter(
    primaryAccent: Color,
    secondaryAccent: Color,
    phase: Float,
    vortexIntensity: Float = 0f,
    skyTint: Color = Color(0xFF0D1714)
) {
    val w = size.width
    val h = size.height

    // Deep tinted atmospheric Xuan-paper base gradient
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to skyTint.copy(alpha = 0.92f),
            0.32f to Color(0xFF0C1513),
            0.68f to InkSurface,
            1.0f to InkBlack
        )
    )

    // 6 Multi-layered Organic Diffusing Ink Blotches with capillary water-edge rings (五色宿墨水线洇散)
    for (i in 0 until 6) {
        val seed = i * 1.45f
        val driftX = cos(phase * 0.65f + seed) * (w * 0.075f)
        val driftY = sin(phase * 0.5f + seed) * (h * 0.045f)
        val baseCx = w * (0.14f + (i * 0.17f) % 0.78f) + driftX
        val baseCy = h * (0.12f + (i * 0.21f) % 0.78f) + driftY

        val cx = baseCx + (w * 0.5f - baseCx) * vortexIntensity * 0.58f
        val cy = baseCy + (h * 0.28f - baseCy) * vortexIntensity * 0.58f
        val blobRadius = minOf(w, h) * (0.34f + (i % 3) * 0.15f) * (1f + 0.06f * sin(phase + i))

        val tint = if (i % 2 == 0) primaryAccent else secondaryAccent
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to tint.copy(alpha = 0.13f + vortexIntensity * 0.09f),
                0.42f to tint.copy(alpha = 0.065f),
                0.76f to Color(0xFF040706).copy(alpha = 0.30f),
                0.89f to tint.copy(alpha = 0.055f), // Capillary ink-water edge ring
                0.95f to GoldLight.copy(alpha = 0.025f), // Subtle gilded mineral halo
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = blobRadius
            ),
            radius = blobRadius,
            center = Offset(cx, cy)
        )
    }

    // Gold-Leaf Flecked Xuan Paper (洒金宣纸 · 细碎流金箔片)
    val fleckCount = 26
    for (f in 0 until fleckCount) {
        val fx = w * (((f * 0.317f + 0.07f) % 0.94f) + 0.03f)
        val fy = h * (((f * 0.523f + 0.05f) % 0.92f) + 0.04f)
        val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(phase * 1.4f + f * 1.7f))
        val fw = 1.6f + (f % 3) * 1.1f
        val fh = 1.2f + ((f + 1) % 3) * 0.8f
        rotate(degrees = (f * 37f) % 180f, pivot = Offset(fx, fy)) {
            drawRect(
                color = GoldLight.copy(alpha = 0.07f + 0.09f * twinkle),
                topLeft = Offset(fx - fw * 0.5f, fy - fh * 0.5f),
                size = Size(fw, fh)
            )
        }
    }

    // Subtle Xuan-paper bamboo-screen weave lines (古宣纸竹帘纹)
    val fiberColor = GoldLight.copy(alpha = 0.022f)
    val stepY = (h / 30f).coerceAtLeast(16f)
    var y = stepY
    var rowIdx = 0
    while (y < h) {
        val waveOffset = sin(phase * 0.35f + rowIdx * 0.45f) * 5f
        drawLine(
            color = fiberColor,
            start = Offset(0f, y + waveOffset),
            end = Offset(w, y - waveOffset),
            strokeWidth = 0.75f
        )
        y += stepY
        rowIdx++
    }
}

/**
 * Draws the atmospheric celestial body (Moon, Dawn Sun, Blazing Sun, Armillary Star, Sword Crescent, Storm Eye)
 */
private fun DrawScope.drawCelestialHeavenlyBody(
    weatherType: MiniatureWeatherType,
    phase: Float,
    vortexPull: Float
) {
    val w = size.width
    val h = size.height
    val orbX = w * 0.80f - vortexPull * w * 0.25f
    val orbY = h * 0.11f + sin(phase * 0.5f) * 4f
    val baseR = minOf(w, h) * 0.095f

    // Atmospheric halo bloom
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to weatherType.secondaryColor.copy(alpha = 0.34f),
            0.40f to weatherType.primaryColor.copy(alpha = 0.16f),
            0.78f to weatherType.primaryColor.copy(alpha = 0.04f),
            1.0f to Color.Transparent,
            center = Offset(orbX, orbY),
            radius = baseR * 3.4f
        ),
        radius = baseR * 3.4f,
        center = Offset(orbX, orbY)
    )

    when (weatherType) {
        MiniatureWeatherType.RAIN_MIST -> {
            // Misty pale jade-silver Full Moon with double moon-halo (玄冥冷月重晕)
            drawCircle(
                color = Color(0xFFE0F2FE).copy(alpha = 0.28f),
                radius = baseR * 0.78f,
                center = Offset(orbX, orbY)
            )
            drawCircle(
                color = ElementWater.copy(alpha = 0.22f),
                radius = baseR * 1.45f,
                center = Offset(orbX, orbY),
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = GoldLight.copy(alpha = 0.14f),
                radius = baseR * 1.95f,
                center = Offset(orbX, orbY),
                style = Stroke(
                    width = 0.9f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase * 20f)
                )
            )
        }
        MiniatureWeatherType.FIREFLY_POLLEN -> {
            // Rising Dawn Emerald-Violet Sun with radiating purple-gold auspicious aura (紫气东来朝阳)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldLight.copy(alpha = 0.42f), ElementWood.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(orbX, orbY),
                    radius = baseR * 1.35f
                ),
                radius = baseR * 1.35f,
                center = Offset(orbX, orbY)
            )
            for (r in 0 until 8) {
                val a = (r * 45.0) * (PI / 180.0) + phase * 0.2
                drawLine(
                    color = GoldLight.copy(alpha = 0.16f),
                    start = Offset(orbX + cos(a).toFloat() * baseR * 0.85f, orbY + sin(a).toFloat() * baseR * 0.85f),
                    end = Offset(orbX + cos(a).toFloat() * baseR * 1.85f, orbY + sin(a).toFloat() * baseR * 1.85f),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round
                )
            }
        }
        MiniatureWeatherType.EMBER_ASH -> {
            // Blazing Crimson Solar Disc with solar corona ring (大日凌空赤阳)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.45f), ElementFire.copy(alpha = 0.35f), CinnabarTertiary.copy(alpha = 0.14f)),
                    center = Offset(orbX, orbY),
                    radius = baseR * 0.92f
                ),
                radius = baseR * 0.92f,
                center = Offset(orbX, orbY)
            )
            drawCircle(
                color = GoldLight.copy(alpha = 0.32f),
                radius = baseR * 1.25f,
                center = Offset(orbX, orbY),
                style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f), -phase * 30f))
            )
        }
        MiniatureWeatherType.SAND_STAR -> {
            // Ancient Gilded Armillary Astrolabe (浑天星仪金环)
            for (ring in listOf(0.85f, 1.32f)) {
                drawCircle(
                    color = GoldLight.copy(alpha = 0.28f),
                    radius = baseR * ring,
                    center = Offset(orbX, orbY),
                    style = Stroke(width = 1.2f)
                )
            }
            rotate(degrees = (phase * 25f) % 360f, pivot = Offset(orbX, orbY)) {
                drawOval(
                    color = ElementEarth.copy(alpha = 0.34f),
                    topLeft = Offset(orbX - baseR * 1.32f, orbY - baseR * 0.48f),
                    size = Size(baseR * 2.64f, baseR * 0.96f),
                    style = Stroke(width = 1.3f)
                )
            }
        }
        MiniatureWeatherType.FROST_BLADE -> {
            // Silver-White Crescent Sword-Moon (太白寒霜残月)
            drawCircle(
                color = ElementMetal.copy(alpha = 0.32f),
                radius = baseR * 0.76f,
                center = Offset(orbX, orbY)
            )
            drawCircle(
                color = weatherType.skyTint.copy(alpha = 0.92f),
                radius = baseR * 0.66f,
                center = Offset(orbX - baseR * 0.32f, orbY - baseR * 0.12f)
            )
            // Crossing star-glint
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(orbX + baseR * 0.45f, orbY - baseR * 0.6f),
                end = Offset(orbX + baseR * 0.45f, orbY + baseR * 0.6f),
                strokeWidth = 1.1f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(orbX - baseR * 0.1f, orbY),
                end = Offset(orbX + baseR * 1.0f, orbY),
                strokeWidth = 1.1f
            )
        }
        MiniatureWeatherType.THUNDER_STORM -> {
            // Swirling Celestial Thunder Eye (九霄雷云气眼)
            for (s in 0 until 3) {
                val r = baseR * (0.6f + s * 0.48f)
                drawCircle(
                    color = (if (s % 2 == 0) ElementThunder else GoldLight).copy(alpha = 0.28f - s * 0.05f),
                    radius = r,
                    center = Offset(orbX, orbY),
                    style = Stroke(
                        width = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), phase * (35f + s * 18f))
                    )
                )
            }
        }
    }
}

/**
 * Draws gentle slanting atmospheric light shafts (丁达尔天光灵柱)
 */
fun DrawScope.drawCelestialLightShafts(
    accentColor: Color,
    secondaryColor: Color,
    phase: Float
) {
    val w = size.width
    val h = size.height
    for (i in 0 until 3) {
        val sway = sin(phase * 0.55f + i * 1.4f) * (w * 0.05f)
        val topX = w * (0.58f + i * 0.15f) + sway
        val botX = topX - w * 0.48f
        val shaftWidthTop = w * 0.07f
        val shaftWidthBot = w * 0.20f
        val shaftPath = Path().apply {
            moveTo(topX, 0f)
            lineTo(topX + shaftWidthTop, 0f)
            lineTo(botX + shaftWidthBot, h * 0.68f)
            lineTo(botX, h * 0.68f)
            close()
        }
        val alphaPulse = 0.045f + 0.025f * sin(phase + i * 1.1f).coerceAtLeast(0f)
        drawPath(
            path = shaftPath,
            brush = Brush.verticalGradient(
                0.0f to (if (i == 1) GoldLight else accentColor).copy(alpha = alphaPulse * 1.4f),
                0.55f to secondaryColor.copy(alpha = alphaPulse * 0.6f),
                1.0f to Color.Transparent,
                startY = 0f,
                endY = h * 0.68f
            )
        )
    }
}

/**
 * Draws 3 parallax-breathing layers of Song-Yuan ink-wash mountains with gilded ridge contours and cloud ribbons
 */
private fun DrawScope.drawBreathingInkMountains(
    primaryAccent: Color,
    secondaryAccent: Color,
    phase: Float
) {
    val w = size.width
    val h = size.height

    // Layer 1: Distant misty peaks (远山青黛淡墨)
    val farMountain = Path().apply {
        moveTo(0f, h * 0.32f)
        cubicTo(
            w * 0.18f, h * (0.20f + 0.012f * sin(phase * 0.5f)),
            w * 0.42f, h * (0.35f - 0.012f * cos(phase * 0.45f)),
            w * 0.68f, h * 0.22f
        )
        cubicTo(
            w * 0.84f, h * 0.15f,
            w * 0.93f, h * 0.28f,
            w, h * 0.24f
        )
        lineTo(w, h * 0.52f)
        lineTo(0f, h * 0.52f)
        close()
    }
    drawPath(
        path = farMountain,
        brush = Brush.verticalGradient(
            colors = listOf(
                primaryAccent.copy(alpha = 0.12f),
                InkSurfaceVariant.copy(alpha = 0.22f),
                Color.Transparent
            ),
            startY = h * 0.14f,
            endY = h * 0.52f
        )
    )

    // Layer 2: Midground craggy mountain ridge with fine gilded contour (中峦金碧山水描金脊)
    val midMountain = Path().apply {
        moveTo(0f, h * 0.46f)
        cubicTo(
            w * 0.15f, h * 0.36f,
            w * 0.30f, h * (0.48f + 0.01f * sin(phase * 0.7f)),
            w * 0.52f, h * 0.38f
        )
        cubicTo(
            w * 0.72f, h * (0.28f - 0.01f * cos(phase * 0.6f)),
            w * 0.88f, h * 0.44f,
            w, h * 0.39f
        )
        lineTo(w, h * 0.66f)
        lineTo(0f, h * 0.66f)
        close()
    }
    drawPath(
        path = midMountain,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A1411).copy(alpha = 0.62f),
                secondaryAccent.copy(alpha = 0.08f),
                Color.Transparent
            ),
            startY = h * 0.28f,
            endY = h * 0.66f
        )
    )
    // Delicate gilded ridge line (金丝勾勒山脊)
    val midRidge = Path().apply {
        moveTo(0f, h * 0.46f)
        cubicTo(
            w * 0.15f, h * 0.36f,
            w * 0.30f, h * (0.48f + 0.01f * sin(phase * 0.7f)),
            w * 0.52f, h * 0.38f
        )
        cubicTo(
            w * 0.72f, h * (0.28f - 0.01f * cos(phase * 0.6f)),
            w * 0.88f, h * 0.44f,
            w, h * 0.39f
        )
    }
    drawPath(
        path = midRidge,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                GoldLight.copy(alpha = 0.24f),
                primaryAccent.copy(alpha = 0.22f),
                GoldLight.copy(alpha = 0.18f),
                Color.Transparent
            )
        ),
        style = Stroke(width = 1.25f, cap = StrokeCap.Round)
    )

    // Layer 3: Foreground drifting ink-mist valley & golden cloud ribbon (近景流云墨浪)
    val midCloud = Path().apply {
        val yBase = h * 0.68f
        moveTo(0f, yBase)
        cubicTo(
            w * 0.28f, yBase - h * 0.055f * sin(phase * 0.75f),
            w * 0.66f, yBase + h * 0.055f * cos(phase * 0.65f),
            w, yBase - h * 0.025f
        )
        lineTo(w, h * 0.90f)
        lineTo(0f, h * 0.90f)
        close()
    }
    drawPath(
        path = midCloud,
        brush = Brush.verticalGradient(
            colors = listOf(
                secondaryAccent.copy(alpha = 0.08f),
                Color(0xFF050807).copy(alpha = 0.38f),
                Color.Transparent
            ),
            startY = h * 0.60f,
            endY = h * 0.90f
        )
    )
}

/**
 * Draws the 6 Miniature Weather particle systems on any Canvas (Full-screen, Banner, or Hero Scroll).
 * Enhanced with layered depth, richer atmospheric flourishes, and dynamic spiral vortex attraction.
 */
fun DrawScope.drawMiniatureWeatherField(
    weatherType: MiniatureWeatherType,
    progress: Float,
    phase: Float,
    vortexPull: Float = 0f,
    vortexCenter: Offset = Offset(size.width * 0.5f, size.height * 0.5f),
    densityMultiplier: Float = 1.0f
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    when (weatherType) {
        MiniatureWeatherType.RAIN_MIST -> {
            // Two depth layers of slanted silver-cyan spirit rain + double-ring ink ripples
            val dropCount = (34 * densityMultiplier).toInt().coerceAtLeast(10)
            for (i in 0 until dropCount) {
                val isForeground = i % 3 == 0
                val speed = if (isForeground) 1.85f else 1.25f
                val seed = i * 0.173f
                val t = (progress * speed + seed) % 1f
                var x = ((i * 0.137f + t * 0.20f) % 1.08f) * w
                var y = t * h

                if (vortexPull > 0.01f) {
                    val angle = phase * 3.8f + i * 0.5f
                    val spiralR = (1f - vortexPull * 0.78f) * minOf(w, h) * 0.45f
                    x += (vortexCenter.x + cos(angle) * spiralR - x) * vortexPull
                    y += (vortexCenter.y + sin(angle) * spiralR - y) * vortexPull
                }

                val len = (if (isForeground) 20f else 12f) + (i % 4) * 4f * (1f - vortexPull * 0.4f)
                val alphaMul = if (isForeground) 0.85f else 0.45f
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            weatherType.primaryColor.copy(alpha = 0.55f * alphaMul),
                            weatherType.secondaryColor.copy(alpha = 0.90f * alphaMul)
                        ),
                        start = Offset(x, y),
                        end = Offset(x - len * 0.26f, y + len)
                    ),
                    start = Offset(x, y),
                    end = Offset(x - len * 0.26f, y + len),
                    strokeWidth = if (isForeground) 1.7f else 1.0f,
                    cap = StrokeCap.Round
                )
            }

            // Concentric Double-Ring Ink-Water Ripples (沧水墨晕双涟漪)
            val rippleCount = (6 * densityMultiplier).toInt().coerceAtLeast(2)
            for (rIdx in 0 until rippleCount) {
                val rProg = (progress + rIdx * 0.19f) % 1f
                val rx = w * (0.12f + (rIdx * 0.21f) % 0.76f)
                val ry = h * (0.24f + (rIdx * 0.27f) % 0.66f)
                val maxR = minOf(w, h) * 0.095f
                val fade = (1f - rProg).coerceIn(0f, 1f)
                drawOval(
                    color = weatherType.secondaryColor.copy(alpha = fade * 0.44f),
                    topLeft = Offset(rx - maxR * rProg, ry - maxR * rProg * 0.40f),
                    size = Size(maxR * rProg * 2f, maxR * rProg * 0.80f),
                    style = Stroke(width = 1.3f)
                )
                if (rProg > 0.22f) {
                    val innerProg = (rProg - 0.22f) / 0.78f
                    drawOval(
                        color = GoldLight.copy(alpha = (1f - innerProg) * 0.22f),
                        topLeft = Offset(rx - maxR * innerProg * 0.65f, ry - maxR * innerProg * 0.26f),
                        size = Size(maxR * innerProg * 1.30f, maxR * innerProg * 0.52f),
                        style = Stroke(width = 0.9f)
                    )
                }
            }
        }

        MiniatureWeatherType.FIREFLY_POLLEN -> {
            // Soft rising emerald qi ribbons + glowing emerald-gold fireflies + curling willow leaves
            val count = (26 * densityMultiplier).toInt().coerceAtLeast(10)
            for (i in 0 until count) {
                val seed = i * 1.19f
                val t = (progress + i * 0.079f) % 1f
                var x = w * ((0.05f + i * 0.093f) % 0.93f) + sin(phase * 1.4f + seed) * 20f
                var y = h * (1f - t) + cos(phase + seed) * 10f

                if (vortexPull > 0.01f) {
                    val angle = phase * 4.2f + seed
                    val dist = (1f - vortexPull * 0.84f) * minOf(w, h) * 0.4f
                    x += (vortexCenter.x + cos(angle) * dist - x) * vortexPull
                    y += (vortexCenter.y + sin(angle) * dist - y) * vortexPull
                }

                val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin(phase * 2.6f + seed))
                if (i % 5 == 0) {
                    // Drifting jade willow leaf silhouette (青木飘叶)
                    val leafLen = 8f + (i % 3) * 2.5f
                    rotate(degrees = (phase * 40f + i * 35f) % 360f, pivot = Offset(x, y)) {
                        drawOval(
                            color = weatherType.primaryColor.copy(alpha = 0.55f * pulse),
                            topLeft = Offset(x - leafLen * 0.5f, y - leafLen * 0.22f),
                            size = Size(leafLen, leafLen * 0.44f)
                        )
                    }
                } else {
                    val radius = (2.4f + (i % 3) * 1.3f) * (0.85f + 0.3f * pulse)
                    // Soft radial light bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (i % 3 == 0) GoldLight else weatherType.primaryColor).copy(alpha = 0.36f * pulse),
                                Color.Transparent
                            ),
                            center = Offset(x, y),
                            radius = radius * 4.2f
                        ),
                        radius = radius * 4.2f,
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = (if (i % 3 == 0) Color(0xFFFEF9C3) else weatherType.secondaryColor).copy(alpha = 0.92f * pulse),
                        radius = radius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        MiniatureWeatherType.EMBER_ASH -> {
            // Warm bottom furnace glow + rising luminous embers + floating ink-char ash flakes
            drawRect(
                brush = Brush.verticalGradient(
                    0.65f to Color.Transparent,
                    1.0f to ElementFire.copy(alpha = 0.14f + 0.05f * sin(phase))
                )
            )
            val count = (28 * densityMultiplier).toInt().coerceAtLeast(10)
            for (i in 0 until count) {
                val seed = i * 0.93f
                val t = (progress * 1.35f + i * 0.067f) % 1f
                var x = w * ((0.04f + i * 0.087f) % 0.94f) + sin(t * 7f + seed) * 18f
                var y = h * (1f - t)

                if (vortexPull > 0.01f) {
                    val angle = -phase * 4.0f + seed
                    val dist = (1f - vortexPull * 0.82f) * minOf(w, h) * 0.42f
                    x += (vortexCenter.x + cos(angle) * dist - x) * vortexPull
                    y += (vortexCenter.y + sin(angle) * dist - y) * vortexPull
                }

                val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                if (i % 4 == 0) {
                    // Drifting dark-gold ink ash flake (焚风墨烬)
                    val ashSize = 3.5f + (i % 3) * 1.5f
                    rotate(degrees = (phase * 70f + i * 45f) % 360f, pivot = Offset(x, y)) {
                        drawOval(
                            color = CinnabarTertiary.copy(alpha = 0.42f * alpha),
                            topLeft = Offset(x - ashSize, y - ashSize * 0.45f),
                            size = Size(ashSize * 2f, ashSize * 0.9f)
                        )
                    }
                } else {
                    val emberColor = if (i % 3 == 0) GoldLight else weatherType.primaryColor
                    val r = 2.0f + (i % 3) * 1.1f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(emberColor.copy(alpha = 0.55f * alpha), Color.Transparent),
                            center = Offset(x, y),
                            radius = r * 3.4f
                        ),
                        radius = r * 3.4f,
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = Color(0xFFFFFBEB).copy(alpha = 0.88f * alpha),
                        radius = r * 0.72f,
                        center = Offset(x, y)
                    )
                    // Curved flame tail
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(emberColor.copy(alpha = 0.62f * alpha), Color.Transparent),
                            start = Offset(x, y),
                            end = Offset(x - cos(t * 7f + seed) * 7f, y + 12f)
                        ),
                        start = Offset(x, y),
                        end = Offset(x - cos(t * 7f + seed) * 7f, y + 12f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        MiniatureWeatherType.SAND_STAR -> {
            // Sweeping golden sand-wind ribbons + rotating stardust + occasional shooting meteor streak
            for (band in 0 until 2) {
                val by = h * (0.36f + band * 0.34f)
                val windPath = Path().apply {
                    moveTo(0f, by)
                    cubicTo(
                        w * 0.33f, by - 18f * sin(phase + band),
                        w * 0.66f, by + 18f * cos(phase + band),
                        w, by - 8f
                    )
                }
                drawPath(
                    path = windPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, weatherType.primaryColor.copy(alpha = 0.14f), GoldLight.copy(alpha = 0.18f), Color.Transparent)
                    ),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
            }

            val count = (26 * densityMultiplier).toInt().coerceAtLeast(10)
            for (i in 0 until count) {
                val seed = i * 1.31f
                val t = (progress + i * 0.063f) % 1f
                var x = w * t
                var y = h * ((0.08f + i * 0.085f) % 0.86f) + sin(t * 5f + seed) * 10f

                if (vortexPull > 0.01f) {
                    val angle = phase * 3.4f + seed
                    val dist = (1f - vortexPull * 0.82f) * minOf(w, h) * 0.4f
                    x += (vortexCenter.x + cos(angle) * dist - x) * vortexPull
                    y += (vortexCenter.y + sin(angle) * dist - y) * vortexPull
                }

                if (i % 7 == 0) {
                    // Shooting golden starlight streak (陨星流芒)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, GoldLight.copy(alpha = 0.78f)),
                            start = Offset(x - 22f, y - 6f),
                            end = Offset(x, y)
                        ),
                        start = Offset(x - 22f, y - 6f),
                        end = Offset(x, y),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                } else {
                    val sizePx = 2.6f + (i % 3) * 1.5f
                    rotate(degrees = (phase * 50f + i * 30f) % 360f, pivot = Offset(x, y)) {
                        drawRect(
                            color = (if (i % 2 == 0) weatherType.primaryColor else GoldLight).copy(alpha = 0.68f),
                            topLeft = Offset(x - sizePx / 2f, y - sizePx / 2f),
                            size = Size(sizePx, sizePx)
                        )
                    }
                }
            }
        }

        MiniatureWeatherType.FROST_BLADE -> {
            // Crisp diagonal silver-gold sword-qi slashes + 4-pointed diamond starlight sparkles
            val count = (22 * densityMultiplier).toInt().coerceAtLeast(8)
            for (i in 0 until count) {
                val seed = i * 1.57f
                val t = (progress * 1.45f + i * 0.085f) % 1f
                var x = w * ((1.05f - t + i * 0.11f) % 1f)
                var y = h * ((t + i * 0.07f) % 1f)

                if (vortexPull > 0.01f) {
                    val angle = phase * 4.4f + seed
                    val dist = (1f - vortexPull * 0.82f) * minOf(w, h) * 0.4f
                    x += (vortexCenter.x + cos(angle) * dist - x) * vortexPull
                    y += (vortexCenter.y + sin(angle) * dist - y) * vortexPull
                }

                if (i % 3 == 0) {
                    // 4-pointed metallic star glint (太白十字剑星)
                    val glintR = 4.5f + (i % 3) * 2f
                    val alpha = 0.45f + 0.45f * sin(phase * 3f + seed).coerceAtLeast(0f)
                    drawLine(GoldLight.copy(alpha = alpha), Offset(x - glintR, y), Offset(x + glintR, y), 1.2f, StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = alpha), Offset(x, y - glintR), Offset(x, y + glintR), 1.2f, StrokeCap.Round)
                } else {
                    val bladeLen = 14f + (i % 3) * 7f
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                ElementMetal.copy(alpha = 0.90f),
                                GoldLight.copy(alpha = 0.72f),
                                Color.Transparent
                            ),
                            start = Offset(x - bladeLen, y - bladeLen * 0.52f),
                            end = Offset(x + bladeLen, y + bladeLen * 0.52f)
                        ),
                        start = Offset(x - bladeLen, y - bladeLen * 0.52f),
                        end = Offset(x + bladeLen, y + bladeLen * 0.52f),
                        strokeWidth = 1.8f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        MiniatureWeatherType.THUNDER_STORM -> {
            // Crackling plasma orbs + forked branching celestial lightning with sky flash bloom
            val orbCount = (18 * densityMultiplier).toInt().coerceAtLeast(6)
            for (i in 0 until orbCount) {
                val seed = i * 1.41f
                val t = (progress + i * 0.085f) % 1f
                var x = w * ((0.06f + i * 0.105f) % 0.89f) + cos(phase * 2.3f + seed) * 14f
                var y = h * ((0.10f + t * 0.82f) % 0.92f)

                if (vortexPull > 0.01f) {
                    val angle = phase * 4.8f + seed
                    val dist = (1f - vortexPull * 0.84f) * minOf(w, h) * 0.38f
                    x += (vortexCenter.x + cos(angle) * dist - x) * vortexPull
                    y += (vortexCenter.y + sin(angle) * dist - y) * vortexPull
                }

                val r = 2.6f + (i % 3)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElementThunder.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(x, y),
                        radius = r * 3.5f
                    ),
                    radius = r * 3.5f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color(0xFFF3E8FF).copy(alpha = 0.85f),
                    radius = r * 0.65f,
                    center = Offset(x, y)
                )
            }

            // Periodic multi-branching forked lightning bolt + brief sky flash
            val flashWindow = sin(phase * 3.0f)
            if (flashWindow > 0.52f || vortexPull > 0.18f) {
                val boltAlpha = if (vortexPull > 0.18f) 0.85f else ((flashWindow - 0.52f) / 0.48f).coerceIn(0f, 0.9f)
                val startX = if (vortexPull > 0.18f) vortexCenter.x - w * 0.20f else w * (0.22f + 0.52f * abs(sin(phase)))
                val startY = 0f
                val endX = if (vortexPull > 0.18f) vortexCenter.x else startX + (sin(phase * 5f) * w * 0.16f)
                val endY = if (vortexPull > 0.18f) vortexCenter.y else h * 0.46f

                // Atmospheric thunder-flash cloud glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElementThunder.copy(alpha = boltAlpha * 0.24f), Color.Transparent),
                        center = Offset(startX, h * 0.12f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(startX, h * 0.12f)
                )

                val points = mutableListOf(Offset(startX, startY))
                val segs = 6
                for (s in 1..segs) {
                    val frac = s / segs.toFloat()
                    val jitter = if (s < segs) sin(phase * 10f + s * 2.3f) * 20f else 0f
                    points.add(Offset(startX + (endX - startX) * frac + jitter, startY + (endY - startY) * frac))
                }

                val boltPath = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (k in 1 until points.size) lineTo(points[k].x, points[k].y)
                }
                // Secondary fork branch off segment 2 & 4
                val forkPath = Path().apply {
                    val p2 = points[2]
                    moveTo(p2.x, p2.y)
                    lineTo(p2.x + 24f, p2.y + 22f)
                    lineTo(p2.x + 14f, p2.y + 42f)
                    val p4 = points[4]
                    moveTo(p4.x, p4.y)
                    lineTo(p4.x - 22f, p4.y + 18f)
                }

                drawPath(boltPath, ElementThunder.copy(alpha = boltAlpha * 0.55f), style = Stroke(5.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(boltPath, Color(0xFFFAF5FF).copy(alpha = boltAlpha), style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(forkPath, ElementThunder.copy(alpha = boltAlpha * 0.48f), style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(forkPath, GoldLight.copy(alpha = boltAlpha * 0.85f), style = Stroke(1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/**
 * Draws the Spirit's specific Realm Micro-Climate with luminous halos and crisp detail
 */
fun DrawScope.drawRealmMicroClimateOverlay(
    climate: RealmMicroClimate,
    progress: Float,
    phase: Float,
    vortexPull: Float = 0f,
    vortexCenter: Offset = Offset(size.width * 0.5f, size.height * 0.5f)
) {
    val w = size.width
    val h = size.height
    val particleCount = 14

    for (i in 0 until particleCount) {
        val seed = i * 1.63f
        val t = (progress + i * 0.071f) % 1f
        var px = w * ((0.06f + i * 0.079f) % 0.90f) + sin(phase * 1.25f + seed) * 15f
        var py = when (climate) {
            RealmMicroClimate.BEIMING_ABYSS, RealmMicroClimate.NANMING_VOLCANO, RealmMicroClimate.BUZHOU_GRAVITY ->
                h * (1f - t)
            else -> h * t
        }

        if (vortexPull > 0.01f) {
            val angle = -phase * 3.8f + seed
            val dist = (1f - vortexPull * 0.86f) * minOf(w, h) * 0.35f
            px += (vortexCenter.x + cos(angle) * dist - px) * vortexPull
            py += (vortexCenter.y + sin(angle) * dist - py) * vortexPull
        }

        val fade = sin(t * PI.toFloat()).coerceIn(0.2f, 1f)
        when (climate) {
            RealmMicroClimate.KUNLUN_SNOW -> {
                val r = 3.4f + (i % 3) * 1.2f
                drawCircle(
                    color = climate.accentColor.copy(alpha = 0.16f * fade),
                    radius = r * 2.1f,
                    center = Offset(px, py)
                )
                for (arm in 0 until 3) {
                    val a = arm * (PI / 3.0) + phase * 0.6
                    val dx = cos(a).toFloat() * r
                    val dy = sin(a).toFloat() * r
                    drawLine(
                        color = climate.accentColor.copy(alpha = 0.78f * fade),
                        start = Offset(px - dx, py - dy),
                        end = Offset(px + dx, py + dy),
                        strokeWidth = 1.15f,
                        cap = StrokeCap.Round
                    )
                }
            }
            RealmMicroClimate.BEIMING_ABYSS -> {
                val r = 3.2f + (i % 4) * 1.5f
                drawCircle(
                    color = climate.accentColor.copy(alpha = 0.58f * fade),
                    radius = r,
                    center = Offset(px, py),
                    style = Stroke(width = 1.15f)
                )
                // Crescent specular bubble highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f * fade),
                    radius = r * 0.24f,
                    center = Offset(px - r * 0.32f, py - r * 0.32f)
                )
            }
            RealmMicroClimate.QINGQIU_BLOSSOM -> {
                val r = 3.8f + (i % 3) * 1.3f
                rotate(degrees = (phase * 60f + i * 42f) % 360f, pivot = Offset(px, py)) {
                    drawOval(
                        brush = Brush.linearGradient(
                            colors = listOf(climate.accentColor.copy(alpha = 0.75f * fade), Color(0xFFFDF2F8).copy(alpha = 0.65f * fade)),
                            start = Offset(px - r, py),
                            end = Offset(px + r, py)
                        ),
                        topLeft = Offset(px - r, py - r * 0.52f),
                        size = Size(r * 2f, r * 1.04f)
                    )
                }
            }
            RealmMicroClimate.NANMING_VOLCANO -> {
                val r = 3.6f + (i % 3) * 1.3f
                rotate(degrees = -25f + sin(phase + i) * 15f, pivot = Offset(px, py)) {
                    drawOval(
                        brush = Brush.linearGradient(
                            colors = listOf(GoldLight.copy(alpha = 0.80f * fade), climate.accentColor.copy(alpha = 0.75f * fade)),
                            start = Offset(px, py - r),
                            end = Offset(px, py + r)
                        ),
                        topLeft = Offset(px - r * 0.42f, py - r),
                        size = Size(r * 0.84f, r * 2f)
                    )
                }
            }
            RealmMicroClimate.LEIZE_TEMPEST -> {
                val r = 3.4f + (i % 3) * 1.4f
                drawCircle(
                    color = climate.accentColor.copy(alpha = 0.68f * fade),
                    radius = r,
                    center = Offset(px, py),
                    style = Stroke(width = 1.25f)
                )
                drawLine(
                    color = GoldLight.copy(alpha = 0.72f * fade),
                    start = Offset(px - r * 0.8f, py - r * 0.4f),
                    end = Offset(px + r * 0.8f, py + r * 0.4f),
                    strokeWidth = 1.0f
                )
            }
            RealmMicroClimate.BUZHOU_GRAVITY -> {
                val r = 3.8f + (i % 3) * 1.3f
                rotate(degrees = 45f + phase * 18f + i * 15f, pivot = Offset(px, py)) {
                    drawRect(
                        color = InkCardElevated.copy(alpha = 0.8f * fade),
                        topLeft = Offset(px - r * 0.5f, py - r * 0.5f),
                        size = Size(r, r)
                    )
                    drawRect(
                        color = climate.accentColor.copy(alpha = 0.78f * fade),
                        topLeft = Offset(px - r * 0.5f, py - r * 0.5f),
                        size = Size(r, r),
                        style = Stroke(width = 1.1f)
                    )
                }
            }
        }
    }
}

/**
 * Renders passive touch-triggered water-ink & gold-dust ripples (指尖水墨涟漪)
 */
private fun DrawScope.drawTouchInkRipples(
    ripples: List<TouchInkRipple>,
    nowMs: Long,
    accentColor: Color
) {
    val maxDurationMs = 1150f
    ripples.forEach { ripple ->
        val age = (nowMs - ripple.createdAtMs).toFloat()
        if (age in 0f..maxDurationMs) {
            val t = (age / maxDurationMs).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t)
            val radius = 18f + eased * 135f
            val alpha = (1f - t) * 0.55f

            // Outer ink-jade water ring
            drawCircle(
                color = accentColor.copy(alpha = alpha),
                radius = radius,
                center = ripple.position,
                style = Stroke(width = 2.4f * (1f - t * 0.6f))
            )
            // Inner golden capillary ring
            if (t > 0.12f) {
                val innerR = radius * 0.68f
                drawCircle(
                    color = GoldLight.copy(alpha = alpha * 0.7f),
                    radius = innerR,
                    center = ripple.position,
                    style = Stroke(width = 1.2f * (1f - t * 0.5f))
                )
            }
        }
    }
}

/**
 * Draws traditional Chinese ink-wash dark corners and dry-brush feibai margin strokes
 */
fun DrawScope.drawInkVignetteBorder(
    accentColor: Color,
    phase: Float
) {
    val w = size.width
    val h = size.height

    // Top and bottom deep ink wash vignette
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to InkBlack.copy(alpha = 0.70f),
            0.09f to Color.Transparent,
            0.89f to Color.Transparent,
            1.0f to InkBlack.copy(alpha = 0.80f)
        )
    )

    // Dry-brush Feibai side wash framing (两侧飞白墨韵)
    drawRect(
        brush = Brush.horizontalGradient(
            0.0f to InkBlack.copy(alpha = 0.42f),
            0.06f to Color.Transparent,
            0.94f to Color.Transparent,
            1.0f to InkBlack.copy(alpha = 0.42f)
        )
    )

    // Corner ink-wash blotches (四角宿墨晕染)
    val cornerRadius = minOf(w, h) * 0.30f
    val corners = listOf(
        Offset(0f, 0f),
        Offset(w, 0f),
        Offset(0f, h),
        Offset(w, h)
    )
    corners.forEachIndexed { idx, corner ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    InkBlack.copy(alpha = 0.62f),
                    accentColor.copy(alpha = 0.09f + 0.03f * sin(phase + idx)),
                    Color.Transparent
                ),
                center = corner,
                radius = cornerRadius
            ),
            radius = cornerRadius,
            center = corner
        )
    }
}

/**
 * Draws Card-level Ink-Wash Edge Diffusion Filter, rarity spine, animated celestial shimmer sweep,
 * gilded double-corner filigree, and uncaptured dark ink-mist veil.
 */
fun DrawScope.drawCardInkWashDiffusion(
    elementColor: Color,
    rarityColor: Color = GoldLight,
    isCaptured: Boolean,
    isCelestialMatched: Boolean,
    phase: Float
) {
    val w = size.width
    val h = size.height

    // 1. Subtle Xuan-paper organic ink stains at card left & right
    val leftBlobCenter = Offset(w * 0.14f, h * 0.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                elementColor.copy(alpha = if (isCaptured) 0.20f else 0.10f),
                InkBlack.copy(alpha = 0.32f),
                Color.Transparent
            ),
            center = leftBlobCenter,
            radius = h * 1.05f
        ),
        radius = h * 1.05f,
        center = leftBlobCenter
    )

    val rightBlobCenter = Offset(w * 0.88f + cos(phase) * 9f, h * 0.34f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (isCelestialMatched) GoldLight else elementColor).copy(alpha = 0.15f),
                InkBlack.copy(alpha = 0.38f),
                Color.Transparent
            ),
            center = rightBlobCenter,
            radius = h * 0.90f
        ),
        radius = h * 0.90f,
        center = rightBlobCenter
    )

    // 1b. Gilded Rarity Spine Accent Bar on Left Edge (古籍线装品阶书脊)
    drawLine(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                rarityColor.copy(alpha = if (isCaptured) 0.85f else 0.40f),
                GoldLight.copy(alpha = if (isCelestialMatched) 0.92f else 0.45f),
                Color.Transparent
            )
        ),
        start = Offset(2.5f, h * 0.12f),
        end = Offset(2.5f, h * 0.88f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )

    // 2. If uncaptured: drifting layered dark ink-mist veil (未收服灵兽双层浓墨迷雾)
    if (!isCaptured) {
        val mistPath = Path().apply {
            moveTo(w * 0.28f, h)
            cubicTo(
                w * 0.48f, h * (0.56f + 0.09f * sin(phase)),
                w * 0.74f, h * (0.86f - 0.09f * cos(phase)),
                w, h * 0.36f
            )
            lineTo(w, h)
            close()
        }
        drawPath(
            path = mistPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    InkBlack.copy(alpha = 0.50f),
                    elementColor.copy(alpha = 0.10f)
                )
            )
        )
    }

    // 3. If celestial time matches spirit element: diagonal golden-ink shimmer sweep + bottom spirit wave!
    if (isCelestialMatched) {
        val sweepFrac = (phase / (2f * PI.toFloat()))
        val sweepX = w * (-0.3f + sweepFrac * 1.6f)
        val shimmerPath = Path().apply {
            moveTo(sweepX, 0f)
            lineTo(sweepX + w * 0.18f, 0f)
            lineTo(sweepX + w * 0.05f, h)
            lineTo(sweepX - w * 0.13f, h)
            close()
        }
        drawPath(
            path = shimmerPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    GoldLight.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                startX = sweepX - w * 0.13f,
                endX = sweepX + w * 0.18f
            )
        )

        val wavePath = Path().apply {
            moveTo(0f, h - 2f)
            quadraticTo(
                w * (0.5f + 0.22f * sin(phase)),
                h - 11f,
                w,
                h - 2f
            )
        }
        drawPath(
            path = wavePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    GoldLight.copy(alpha = 0.68f),
                    elementColor.copy(alpha = 0.72f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
        )
    }

    // 4. Classical double-corner filigree brackets (古籍描金双折角)
    val tickLen = 11f
    val pad = 4.5f
    val strokeColor = when {
        isCelestialMatched -> GoldLight.copy(alpha = 0.68f)
        isCaptured -> JadeLight.copy(alpha = 0.48f)
        else -> elementColor.copy(alpha = 0.30f)
    }
    // Top-left
    drawLine(strokeColor, Offset(pad, pad), Offset(pad + tickLen, pad), 1.5f)
    drawLine(strokeColor, Offset(pad, pad), Offset(pad, pad + tickLen), 1.5f)
    // Top-right
    drawLine(strokeColor, Offset(w - pad, pad), Offset(w - pad - tickLen, pad), 1.5f)
    drawLine(strokeColor, Offset(w - pad, pad), Offset(w - pad, pad + tickLen), 1.5f)
    // Bottom-right
    drawLine(strokeColor, Offset(w - pad, h - pad), Offset(w - pad - tickLen, h - pad), 1.5f)
    drawLine(strokeColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - tickLen), 1.5f)
}

/**
 * Draws the 8 authentic Bagua Trigrams (乾☰ 兑☱ 离☲ 震☳ 巽☴ 坎☵ 艮☶ 坤☷) geometrically around a circle!
 */
private fun DrawScope.drawBaguaTrigramRing(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    alpha: Float
) {
    // Each trigram is 3 lines (outer, middle, inner): true = solid Yang (—), false = broken Yin (- -)
    val trigrams = listOf(
        Triple(true, true, true),    // 乾 Qian
        Triple(false, true, true),   // 兑 Dui
        Triple(true, false, true),   // 离 Li
        Triple(false, false, true),  // 震 Zhen
        Triple(true, true, false),   // 巽 Xun
        Triple(false, true, false),  // 坎 Kan
        Triple(true, false, false),  // 艮 Gen
        Triple(false, false, false)  // 坤 Kun
    )
    val barHalfWidth = (radius * 0.16f).coerceIn(7f, 18f)
    val lineGap = (radius * 0.065f).coerceIn(3.5f, 7f)
    val strokeW = (radius * 0.032f).coerceIn(1.6f, 2.8f)

    trigrams.forEachIndexed { idx, (l1, l2, l3) ->
        val deg = idx * 45f + rotationDeg
        rotate(degrees = deg, pivot = center) {
            val lines = listOf(l1, l2, l3)
            lines.forEachIndexed { row, isYang ->
                val yPos = center.y - radius + row * lineGap
                if (isYang) {
                    drawLine(
                        color = color.copy(alpha = alpha),
                        start = Offset(center.x - barHalfWidth, yPos),
                        end = Offset(center.x + barHalfWidth, yPos),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                } else {
                    val splitGap = barHalfWidth * 0.28f
                    drawLine(
                        color = color.copy(alpha = alpha),
                        start = Offset(center.x - barHalfWidth, yPos),
                        end = Offset(center.x - splitGap, yPos),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color.copy(alpha = alpha),
                        start = Offset(center.x + splitGap, yPos),
                        end = Offset(center.x + barHalfWidth, yPos),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/**
 * Draws the Upgraded 3-Stage Capture Seal & Ink Vortex Ritual directly over the Spirit Hero Scroll!
 * Stage 1 (0.0..0.45): 墨龙聚渊 (6 Ink-dragon vortex arms spiral inward + gold stardust pull)
 * Stage 2 (0.45..0.82): 锁灵法印 (Authentic rotating 8-Bagua Trigram array + Heaven-Earth Pillar + Octagram)
 * Stage 3 (0.82..1.0): 乾坤定鼎 (Radial ink-splash & gold-leaf burst + double shockwave ring)
 */
fun DrawScope.drawCaptureRitualVortex(
    ritualState: WanlingViewModel.CaptureRitualState,
    progress: Float,
    elementColor: Color
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.27f
    val cy = h * 0.5f
    val maxR = minOf(w, h) * 0.66f

    val primaryGold = if (ritualState.useMasterGourd) GoldLight else JadeLight
    val accentCinnabar = CinnabarLight

    // Darken surrounding scroll edges as ink concentrates toward the spirit totem
    val edgeDarkness = sin(progress * PI.toFloat()).coerceIn(0f, 1f) * 0.74f
    drawRect(
        brush = Brush.radialGradient(
            0.0f to Color.Transparent,
            0.42f to InkBlack.copy(alpha = edgeDarkness * 0.55f),
            1.0f to InkBlack.copy(alpha = edgeDarkness),
            center = Offset(cx, cy),
            radius = maxR * 1.45f
        )
    )

    // Stage 1 & 2: Spiraling Ink-Wash Dragon Vortex Arms (水墨龙卷漩涡)
    if (progress < 0.88f) {
        val collapseFactor = (1f - (progress / 0.88f).coerceIn(0f, 1f))
        val armCount = 6
        for (arm in 0 until armCount) {
            val baseAngle = (arm * (2.0 * PI / armCount)).toFloat() + progress * 11f
            val spiralPath = Path()
            val steps = 20
            for (s in 0..steps) {
                val frac = s / steps.toFloat()
                val curR = maxR * (0.10f + 1.18f * frac * (0.30f + 0.70f * collapseFactor))
                val curAngle = baseAngle + frac * 2.8f
                val px = cx + cos(curAngle) * curR
                val py = cy + sin(curAngle) * curR
                if (s == 0) spiralPath.moveTo(px, py) else spiralPath.lineTo(px, py)
            }
            drawPath(
                path = spiralPath,
                color = InkBlack.copy(alpha = 0.78f),
                style = Stroke(width = 9.5f * (1f - progress * 0.42f), cap = StrokeCap.Round)
            )
            drawPath(
                path = spiralPath,
                color = (if (arm % 2 == 0) primaryGold else elementColor).copy(alpha = 0.84f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
        }
    }

    // Stage 2: Nine-Heavens Authentic Bagua Trigram Array & Descending Pillar (九天八卦锁灵阵)
    if (progress in 0.22f..0.92f) {
        val sealIntensity = sin(((progress - 0.22f) / 0.70f).coerceIn(0f, 1f) * PI.toFloat())
        val sealRadius = maxR * (0.82f - 0.30f * progress)

        // Descending Celestial Light Pillar for Master Gourd
        if (ritualState.useMasterGourd) {
            val pillarHalfW = sealRadius * 0.26f * sealIntensity
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, GoldLight.copy(alpha = 0.42f * sealIntensity), Color.White.copy(alpha = 0.55f * sealIntensity), GoldLight.copy(alpha = 0.42f * sealIntensity), Color.Transparent),
                    startX = cx - pillarHalfW,
                    endX = cx + pillarHalfW
                ),
                topLeft = Offset(cx - pillarHalfW, 0f),
                size = Size(pillarHalfW * 2f, cy + sealRadius * 0.4f)
            )
        }

        // Authentic Geometric Bagua Trigrams spinning around the array!
        drawBaguaTrigramRing(
            center = Offset(cx, cy),
            radius = sealRadius * 1.06f,
            rotationDeg = progress * 220f,
            color = primaryGold,
            alpha = 0.90f * sealIntensity
        )

        // Outer rotating golden seal ring
        drawCircle(
            color = primaryGold.copy(alpha = 0.88f * sealIntensity),
            radius = sealRadius * 0.84f,
            center = Offset(cx, cy),
            style = Stroke(
                width = 2.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 7f), -progress * 180f)
            )
        )

        // Inner Cinnabar Octagram (朱砂八角镇灵阵)
        for (spoke in 0 until 8) {
            val a1 = (spoke * 45.0 + progress * 190.0) * (PI / 180.0)
            val a2 = ((spoke + 3) * 45.0 + progress * 190.0) * (PI / 180.0)
            val p1 = Offset(cx + cos(a1).toFloat() * sealRadius * 0.80f, cy + sin(a1).toFloat() * sealRadius * 0.80f)
            val p2 = Offset(cx + cos(a2).toFloat() * sealRadius * 0.80f, cy + sin(a2).toFloat() * sealRadius * 0.80f)
            drawLine(
                color = accentCinnabar.copy(alpha = 0.78f * sealIntensity),
                start = p1,
                end = p2,
                strokeWidth = 1.6f
            )
            drawCircle(
                color = GoldLight.copy(alpha = 0.94f * sealIntensity),
                radius = 3.6f,
                center = p1
            )
        }
    }

    // Stage 3: Final Radial Burst + Splattering Ink-Gold Droplets (乾坤定鼎 · 泼墨金芒飞溅)
    if (progress >= 0.70f) {
        val burstT = ((progress - 0.70f) / 0.30f).coerceIn(0f, 1f)
        val burstRadius = maxR * (0.24f + 1.25f * burstT)
        val burstColor = if (ritualState.isSuccess) GoldLight else TextSecondary

        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = (1f - burstT) * 0.90f),
                0.42f to burstColor.copy(alpha = (1f - burstT) * 0.72f),
                0.78f to elementColor.copy(alpha = (1f - burstT) * 0.48f),
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = burstRadius
            ),
            radius = burstRadius,
            center = Offset(cx, cy)
        )

        // Radial splattering ink & gold droplets
        for (d in 0 until 14) {
            val angle = (d * (2.0 * PI / 14.0)).toFloat() + 0.3f
            val dist = maxR * (0.25f + 0.95f * burstT) * (0.8f + (d % 3) * 0.18f)
            val dx = cx + cos(angle) * dist
            val dy = cy + sin(angle) * dist
            val dropColor = when {
                !ritualState.isSuccess -> if (d % 2 == 0) InkBlack else TextSecondary
                d % 3 == 0 -> GoldLight
                d % 3 == 1 -> JadeLight
                else -> CinnabarLight
            }
            drawCircle(
                color = dropColor.copy(alpha = (1f - burstT) * 0.88f),
                radius = (2.5f + (d % 4) * 1.4f) * (1f - burstT * 0.35f),
                center = Offset(dx, dy)
            )
        }

        // Dual expanding shockwave rings
        drawCircle(
            color = (if (ritualState.isSuccess) JadeLight else CinnabarLight).copy(alpha = (1f - burstT) * 0.92f),
            radius = burstRadius * 0.92f,
            center = Offset(cx, cy),
            style = Stroke(width = 3.4f * (1f - burstT * 0.5f))
        )
        drawCircle(
            color = GoldLight.copy(alpha = (1f - burstT) * 0.70f),
            radius = burstRadius * 0.68f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8f * (1f - burstT * 0.5f))
        )
    }
}

/**
 * Interactive Dual-Linked Miniature Weather & Realm Resonance Observation Card
 * for SpiritDetailBottomSheet.
 */
@Composable
fun MiniatureWeatherResonanceCard(
    spirit: SpiritPet,
    celestialState: WanlingViewModel.CelestialState,
    onCycleWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryWeather = resolveWeatherFromCelestial(celestialState)
    val realmClimate = resolveRealmMicroClimate(spirit)
    val isTimeMatched = spirit.element == celestialState.elementAffinity

    val infiniteTransition = rememberInfiniteTransition(label = "resonance_preview")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing)
        ),
        label = "resonance_prog"
    )
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing)
        ),
        label = "resonance_phase"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("miniature_weather_resonance_card"),
        shape = RoundedCornerShape(14.dp),
        color = InkSurfaceVariant.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isTimeMatched) 1.3.dp else 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    primaryWeather.primaryColor.copy(alpha = 0.72f),
                    if (isTimeMatched) GoldLight.copy(alpha = 0.92f) else InkBorder,
                    realmClimate.accentColor.copy(alpha = 0.72f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Live Canvas Miniature Weather + Realm Micro-Climate Preview Window
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                drawXuanPaperInkWashFilter(
                    primaryAccent = primaryWeather.primaryColor,
                    secondaryAccent = realmClimate.accentColor,
                    skyTint = primaryWeather.skyTint,
                    phase = animPhase
                )
                drawCelestialLightShafts(
                    accentColor = primaryWeather.primaryColor,
                    secondaryColor = realmClimate.accentColor,
                    phase = animPhase
                )
                drawMiniatureWeatherField(
                    weatherType = primaryWeather,
                    progress = animProgress,
                    phase = animPhase,
                    densityMultiplier = 0.65f
                )
                drawRealmMicroClimateOverlay(
                    climate = realmClimate,
                    progress = animProgress,
                    phase = animPhase
                )
            }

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = primaryWeather.primaryColor.copy(alpha = 0.24f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, primaryWeather.primaryColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "天时 · ${primaryWeather.title}",
                                color = primaryWeather.primaryColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(text = "×", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = realmClimate.accentColor.copy(alpha = 0.20f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, realmClimate.accentColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = realmClimate.realmTitle,
                                color = realmClimate.accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Button to cycle celestial weather directly inside the capture sheet
                    Surface(
                        onClick = onCycleWeather,
                        shape = RoundedCornerShape(14.dp),
                        color = InkCardElevated,
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, GoldSecondary.copy(alpha = 0.75f)),
                        modifier = Modifier.testTag("btn_sheet_cycle_weather")
                    ) {
                        Text(
                            text = "☯ 流转天时",
                            color = GoldLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "【微缩天象演生】${primaryWeather.poeticTag}，叠合「${spirit.realm}」之${realmClimate.effectDesc}。",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "出没机缘：${spirit.spawnCondition}",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (isTimeMatched) "✦ 天道时辰大契合 (捕获率+25%)" else "◇ 寻常气机 (可流转天时寻契机)",
                        color = if (isTimeMatched) JadeLight else GoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
