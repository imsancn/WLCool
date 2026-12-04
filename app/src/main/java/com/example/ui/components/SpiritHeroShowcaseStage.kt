package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritPet
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.CinnabarTertiary
import com.example.ui.theme.ElementThunder
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkCardElevated
import com.example.ui.theme.InkSurface
import com.example.ui.theme.InkSurfaceVariant
import com.example.ui.theme.JadeLight
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.WanlingViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HERO_ZOOM_LEVELS = listOf(0.85f, 1.05f, 1.45f)
private val HERO_ZOOM_LABELS = listOf("0.8x", "1.0x", "1.45x")

/**
 * Large Horizontal Museum-Grade 3D Figurine Showcase Stage for SpiritDetailBottomSheet & Capture Rituals.
 *
 * Performance architecture:
 * - All 60fps animation & turntable state reads (`turntableYawState`, `animPhaseState`, `weatherProgressState`,
 *   `smoothZoomState`, and spring-blended drag/auto tilt) are strictly deferred to `Canvas`, `graphicsLayer`,
 *   and `drawWithContent` scopes, keeping idle showcase recompositions at **0/sec** and eliminating per-frame
 *   spring solver restarts.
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
    val turntableYawState = remember(spirit.id) { mutableFloatStateOf(0.24f) }
    var targetTiltYawDeg by remember(spirit.id) { mutableFloatStateOf(0f) }
    var targetTiltPitchDeg by remember(spirit.id) { mutableFloatStateOf(0f) }
    var autoShowcase by rememberSaveable(spirit.id) { mutableStateOf(true) }
    var spotlightEnabled by rememberSaveable(spirit.id) { mutableStateOf(true) }
    var isDragging by remember { mutableStateOf(false) }
    var zoomIndex by rememberSaveable(spirit.id) { mutableIntStateOf(1) } // 0: 0.85x, 1: 1.05x, 2: 1.45x

    val smoothZoomState = animateFloatAsState(
        targetValue = HERO_ZOOM_LEVELS[zoomIndex.coerceIn(0, HERO_ZOOM_LEVELS.lastIndex)],
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "figurine_3d_zoom"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "hero_scroll_${spirit.id}")
    val animPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing)
        ),
        label = "scroll_phase"
    )
    val weatherProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing)
        ),
        label = "scroll_weather_prog"
    )

    // Smooth continuous turntable pedestal spin when autoShowcase is active (never snaps on touch, 0 recompositions!)
    LaunchedEffect(spirit.id, autoShowcase, isDragging) {
        if (autoShowcase && !isDragging) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    lastNanos = now
                    turntableYawState.floatValue += dt * 0.58f
                }
            }
        }
    }

    // Spring-settle user drag tilt & smooth blend weight ONLY when gesture/mode changes (0 spring restarts/sec when idle!)
    val userTiltYawState = animateFloatAsState(
        targetValue = if (isDragging || !autoShowcase) targetTiltYawDeg else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_user_tilt_yaw"
    )
    val userTiltPitchState = animateFloatAsState(
        targetValue = if (isDragging || !autoShowcase) targetTiltPitchDeg else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_user_tilt_pitch"
    )
    val autoTiltBlendState = animateFloatAsState(
        targetValue = if (!isDragging && autoShowcase) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "hero_auto_tilt_blend"
    )

    val effectiveTiltYawProvider: () -> Float = {
        userTiltYawState.value + sin(animPhaseState.value) * 11f * autoTiltBlendState.value
    }
    val effectiveTiltPitchProvider: () -> Float = {
        userTiltPitchState.value + cos(animPhaseState.value * 0.7f) * 5f * autoTiltBlendState.value
    }

    val realmClimate = remember(spirit.id) { resolveRealmMicroClimate(spirit) }
    val primaryWeather = celestialState?.let { resolveWeatherFromCelestial(it) }
    val activeRitual = captureRitualState?.takeIf { it.spiritId == spirit.id }
    val vortexPull = if (activeRitual != null && activeRitual.isRunning) {
        (activeRitual.progress / 0.85f).coerceIn(0f, 1f)
    } else 0f

    val sealBadgeScaleState = animateFloatAsState(
        targetValue = if (activeRitual != null && !activeRitual.isRunning) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cinnabar_seal_scale"
    )

    val mountainScratchPath = remember { Path() }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(268.dp)
            .testTag("shanhai_hero_scroll_${spirit.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF040406)),
        border = BorderStroke(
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
                        turntableYawState.floatValue += dragAmount.x * 0.011f
                        targetTiltYawDeg = (targetTiltYawDeg + dragAmount.x * 0.22f).coerceIn(-25f, 25f)
                        targetTiltPitchDeg = (targetTiltPitchDeg - dragAmount.y * 0.16f).coerceIn(-15f, 15f)
                    }
                }
        ) {
            val stageW = maxWidth
            val stageH = maxHeight

            // LAYER 1: Obsidian Museum Studio Backdrop + Parallax Mountains + Weather + 3D Pedestal + Back 3D Rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val animPhase = animPhaseState.value
                val weatherProgress = weatherProgressState.value
                val smoothZoom = smoothZoomState.value
                val effectiveTiltYawDeg = effectiveTiltYawProvider()
                val effectiveTiltPitchDeg = effectiveTiltPitchProvider()
                val camera3D = Camera3DState(
                    yawRad = turntableYawState.floatValue,
                    pitchRad = (0.20f + effectiveTiltPitchDeg * 0.012f).coerceIn(-0.18f, 0.62f),
                    zoom = smoothZoom,
                    fovDistance = 4.6f
                )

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

                // 1c. Layered Gilded Shan-Shui Mountains with subtle counter-parallax (reusing scratch Path)
                mountainScratchPath.apply {
                    rewind()
                    moveTo(-24f, h * 0.74f)
                    cubicTo(w * 0.18f + bgParallaxX, h * 0.48f, w * 0.36f + bgParallaxX, h * 0.70f, w * 0.56f + bgParallaxX, h * 0.52f)
                    cubicTo(w * 0.75f + bgParallaxX, h * 0.36f, w * 0.88f + bgParallaxX, h * 0.64f, w + 24f, h * 0.54f)
                    lineTo(w + 24f, h)
                    lineTo(-24f, h)
                    close()
                }
                drawPath(
                    mountainScratchPath,
                    brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), Color(0xFF040406).copy(alpha = 0.92f)))
                )
                drawPath(mountainScratchPath, color = GoldLight.copy(alpha = 0.22f), style = Stroke(width = 1.1f))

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
                    tiltYawProvider = effectiveTiltYawProvider,
                    tiltPitchProvider = effectiveTiltPitchProvider,
                    zoomScaleProvider = { smoothZoomState.value },
                    hoverOffsetYProvider = { sin(animPhaseState.value * 1.4f) * 5.5f },
                    spotlightPhaseProvider = { animPhaseState.value },
                    spotlightEnabled = spotlightEnabled,
                    isCompactPortrait = false,
                    modifier = Modifier
                        .offset(x = centerXOffset, y = centerYOffset)
                        .size(statueSize)
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val animPhase = animPhaseState.value
                    val smoothZoom = smoothZoomState.value
                    val effectiveTiltYawDeg = effectiveTiltYawProvider()
                    val effectiveTiltPitchDeg = effectiveTiltPitchProvider()
                    val reliefCamera3D = Camera3DState(
                        yawRad = (effectiveTiltYawDeg * (PI.toFloat() / 180f)) * 1.4f,
                        pitchRad = (0.18f + effectiveTiltPitchDeg * 0.014f).coerceIn(-0.18f, 0.56f),
                        zoom = smoothZoom,
                        fovDistance = 4.6f
                    )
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
                val animPhase = animPhaseState.value
                val smoothZoom = smoothZoomState.value
                val effectiveTiltPitchDeg = effectiveTiltPitchProvider()
                val camera3D = Camera3DState(
                    yawRad = turntableYawState.floatValue,
                    pitchRad = (0.20f + effectiveTiltPitchDeg * 0.012f).coerceIn(-0.18f, 0.62f),
                    zoom = smoothZoom,
                    fovDistance = 4.6f
                )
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
                        .graphicsLayer {
                            val s = sealBadgeScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .testTag("capture_ritual_badge"),
                    shape = RoundedCornerShape(6.dp),
                    color = if (activeRitual.isRunning) {
                        InkBlack.copy(alpha = 0.88f)
                    } else if (activeRitual.isSuccess) {
                        CinnabarTertiary.copy(alpha = 0.95f)
                    } else {
                        InkSurfaceVariant.copy(alpha = 0.94f)
                    },
                    border = BorderStroke(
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
                    border = BorderStroke(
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
                    border = BorderStroke(0.9.dp, if (autoShowcase) JadeLight else InkBorder),
                    modifier = Modifier
                        .clickable(role = Role.Button) { autoShowcase = !autoShowcase }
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
                    border = BorderStroke(0.9.dp, GoldSecondary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clickable(role = Role.Button) { zoomIndex = (zoomIndex + 1) % HERO_ZOOM_LEVELS.size }
                        .testTag("btn_3d_zoom")
                ) {
                    Text(
                        text = "🔍 ${HERO_ZOOM_LABELS[zoomIndex.coerceIn(0, HERO_ZOOM_LABELS.lastIndex)]}",
                        color = GoldLight,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (spotlightEnabled) GoldSecondary.copy(alpha = 0.28f) else InkBlack.copy(alpha = 0.78f),
                    border = BorderStroke(0.9.dp, if (spotlightEnabled) GoldLight else InkBorder),
                    modifier = Modifier
                        .clickable(role = Role.Button) { spotlightEnabled = !spotlightEnabled }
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
                    border = BorderStroke(0.9.dp, InkBorder),
                    modifier = Modifier
                        .clickable(role = Role.Button) {
                            turntableYawState.floatValue = 0.24f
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
                        border = BorderStroke(0.9.dp, GoldLight.copy(alpha = 0.78f))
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
                        border = BorderStroke(0.6.dp, realmClimate.accentColor.copy(alpha = 0.6f))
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
                    border = BorderStroke(
                        1.2.dp,
                        if (isMutated) CinnabarLight else JadePrimary
                    ),
                    modifier = Modifier
                        .clickable(role = Role.Button) { onToggleMutatedPreview() }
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
