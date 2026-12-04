package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.model.SpiritPet
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.CinnabarTertiary
import com.example.ui.theme.ElementThunder
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkCardElevated
import com.example.ui.theme.InkSurface
import com.example.ui.viewmodel.WanlingViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Detail level for Museum Collectible Figurine Rendering so Hero Showcase, Cards, Formation & Arena stay 60fps.
 */
enum class FigurineDetailLevel {
    HERO_COLLECTIBLE,  // Full museum studio showcase + carved 3D pedestal + Z-occluded halo + DOF particles
    PORTRAIT_RELIEF,   // Compact collectible studio medallion with dynamic studio rim-light
    ARENA_MINI         // Crisp high-contrast sculpted token for Arena battlefield & Formation 3D plinths
}

/**
 * Renders the BACK layers of the 3D Museum Showcase Stage (behind the figurine body):
 * 1. 3D Carved Rosewood & Jade Turntable Pedestal
 * 2. Back-half of 3D Celestial Halo & Multi-Ring Capture Vortex (`drawBackHalf = true`)
 * 3. Back-depth orbiting 3D spirit motes
 */
fun DrawScope.drawFigurineShowcaseBack3D(
    spirit: SpiritPet,
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float,
    animPhase: Float,
    isMutated: Boolean = false,
    detailLevel: FigurineDetailLevel = FigurineDetailLevel.HERO_COLLECTIBLE,
    captureRitualState: WanlingViewModel.CaptureRitualState? = null
) {
    val hoverBob = sin(animPhase * 1.4f) * 0.045f
    val rimGlowColor = if (isMutated) CinnabarLight else spirit.element.color
    val activeRitual = captureRitualState?.takeIf { it.spiritId == spirit.id && it.isRunning }
    val ritualProgress = activeRitual?.progress ?: 0f

    // 1. 3D Carved Rosewood & Jade Collectible Turntable Pedestal
    if (detailLevel != FigurineDetailLevel.ARENA_MINI) {
        drawCarvedFigurinePedestal3D(
            camera = camera,
            viewportCenter = viewportCenter,
            unitPixels = unitPixels,
            accentColor = rimGlowColor,
            phase = animPhase,
            baseY = if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) 0.76f else 0.72f,
            radius = if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) 0.80f else 0.68f,
            height = if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) 0.24f else 0.16f
        )
    }

    val centerWorld = Vec3(0f, -0.02f + hoverBob, 0f)
    val pivotZ = projectPoint3D(centerWorld, camera, viewportCenter, unitPixels).zCam

    // 2. Back-Half of 3D Celestial Halo Ring (genuinely occluded behind the figurine!)
    if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) {
        draw3DOccludedRing(
            centerWorld = Vec3(0f, -0.04f + hoverBob, 0f),
            radius = 0.94f,
            tiltXRad = 1.24f,
            tiltZRad = 0.24f * sin(animPhase * 0.5f),
            spinRad = animPhase * 0.65f,
            camera = camera,
            viewportCenter = viewportCenter,
            unitPixels = unitPixels,
            color = (if (isMutated) CinnabarLight else GoldLight).copy(alpha = 0.76f),
            strokeWidth = 2.2f,
            drawBackHalf = true,
            dashed = true,
            pivotZCam = pivotZ
        )
    }

    // 3. Back-Half of 3D Multi-Ring Capture Vortex
    if (activeRitual != null) {
        draw3DCaptureVortexLayer(
            centerWorld = centerWorld,
            ritualState = activeRitual,
            progress = ritualProgress,
            elementColor = rimGlowColor,
            camera = camera,
            viewportCenter = viewportCenter,
            unitPixels = unitPixels,
            drawBackHalf = true,
            pivotZCam = pivotZ
        )
    }

    // 4. Back-depth orbiting 3D DOF spirit motes
    if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) {
        for (m in 0 until 10) {
            val orbitAng = animPhase * (0.65f + (m % 3) * 0.22f) + m * 0.63f
            val orbitR = 0.84f + (m % 3) * 0.18f
            val orbitY = -0.60f + (m % 5) * 0.28f + sin(animPhase * 1.4f + m) * 0.08f
            val wPos = Vec3(cos(orbitAng) * orbitR, orbitY + hoverBob, sin(orbitAng) * orbitR)
            val p = projectPoint3D(wPos, camera, viewportCenter, unitPixels)
            if (p.zCam > pivotZ) {
                val moteR = (2.4f + (m % 3) * 1.1f) * p.scale
                val moteColor = if (m % 2 == 0) GoldLight else rimGlowColor
                drawCircle(
                    color = moteColor.copy(alpha = 0.36f),
                    radius = moteR * 1.8f,
                    center = p.screenPos
                )
            }
        }
    }
}

/**
 * Renders the FRONT layers of the 3D Museum Showcase Stage (genuinely crossing in front of the figurine!):
 * 1. Front-half of 3D Celestial Halo Ring (`drawBackHalf = false`)
 * 2. Front-half of 3D Multi-Ring Capture Vortex + Stage-3 Shockwave
 * 3. Front-depth orbiting bright DOF spirit motes
 */
fun DrawScope.drawFigurineShowcaseFront3D(
    spirit: SpiritPet,
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float,
    animPhase: Float,
    isMutated: Boolean = false,
    detailLevel: FigurineDetailLevel = FigurineDetailLevel.HERO_COLLECTIBLE,
    captureRitualState: WanlingViewModel.CaptureRitualState? = null
) {
    val hoverBob = sin(animPhase * 1.4f) * 0.045f
    val rimGlowColor = if (isMutated) CinnabarLight else spirit.element.color
    val activeRitual = captureRitualState?.takeIf { it.spiritId == spirit.id && it.isRunning }
    val ritualProgress = activeRitual?.progress ?: 0f
    val centerWorld = Vec3(0f, -0.02f + hoverBob, 0f)
    val pivotZ = projectPoint3D(centerWorld, camera, viewportCenter, unitPixels).zCam

    // 1. Front-Half of 3D Celestial Halo Ring
    if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) {
        draw3DOccludedRing(
            centerWorld = Vec3(0f, -0.04f + hoverBob, 0f),
            radius = 0.94f,
            tiltXRad = 1.24f,
            tiltZRad = 0.24f * sin(animPhase * 0.5f),
            spinRad = animPhase * 0.65f,
            camera = camera,
            viewportCenter = viewportCenter,
            unitPixels = unitPixels,
            color = (if (isMutated) CinnabarLight else GoldLight).copy(alpha = 0.88f),
            strokeWidth = 2.4f,
            drawBackHalf = false,
            dashed = true,
            pivotZCam = pivotZ
        )
    }

    // 2. Front-Half of 3D Multi-Ring Capture Vortex
    if (activeRitual != null) {
        draw3DCaptureVortexLayer(
            centerWorld = centerWorld,
            ritualState = activeRitual,
            progress = ritualProgress,
            elementColor = rimGlowColor,
            camera = camera,
            viewportCenter = viewportCenter,
            unitPixels = unitPixels,
            drawBackHalf = false,
            pivotZCam = pivotZ
        )
    }

    // 3. Front-depth orbiting bright DOF spirit motes
    if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) {
        for (m in 0 until 10) {
            val orbitAng = animPhase * (0.65f + (m % 3) * 0.22f) + m * 0.63f
            val orbitR = 0.84f + (m % 3) * 0.18f
            val orbitY = -0.60f + (m % 5) * 0.28f + sin(animPhase * 1.4f + m) * 0.08f
            val wPos = Vec3(cos(orbitAng) * orbitR, orbitY + hoverBob, sin(orbitAng) * orbitR)
            val p = projectPoint3D(wPos, camera, viewportCenter, unitPixels)
            if (p.zCam <= pivotZ) {
                val moteR = (2.6f + (m % 3) * 1.2f) * p.scale
                val moteColor = if (m % 2 == 0) GoldLight else rimGlowColor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), moteColor.copy(alpha = 0.52f), Color.Transparent),
                        center = p.screenPos,
                        radius = moteR * 2.4f
                    ),
                    radius = moteR * 2.4f,
                    center = p.screenPos
                )
            }
        }
    }
}

/**
 * Unified Entry Point for Canvas-based Figurine Rendering (Arena, Formation 3D Stage, Portraits & Sculpted Hero):
 * - Automatically uses the ultra-HD dark-studio photorealistic ImageBitmap for the 5 flagship Divine Beasts
 *   when `divineBitmaps` is provided.
 * - Uses the completely redesigned Multi-Layer Carved Nephrite-Jade & 24K Gold Bas-Relief Sculpture Engine
 *   for the remaining 13 Bestiary spirits and bespoke Dark-Bronze Relief Sculptures for the 4 World Bosses!
 */
fun DrawScope.drawSpiritFigurine3D(
    spirit: SpiritPet,
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float,
    animPhase: Float,
    isMutated: Boolean = false,
    detailLevel: FigurineDetailLevel = FigurineDetailLevel.HERO_COLLECTIBLE,
    captureRitualState: WanlingViewModel.CaptureRitualState? = null,
    divineBitmaps: Map<String, ImageBitmap> = emptyMap(),
    spotlightEnabled: Boolean = true
) {
    val hoverBobPx = sin(animPhase * 1.4f) * unitPixels * (if (detailLevel == FigurineDetailLevel.ARENA_MINI) 0.06f else 0.055f)

    // 1. Back 3D Layers (Pedestal + Back-half Halo + Back-half Capture Vortex)
    drawFigurineShowcaseBack3D(
        spirit = spirit,
        camera = camera,
        viewportCenter = viewportCenter,
        unitPixels = unitPixels,
        animPhase = animPhase,
        isMutated = isMutated,
        detailLevel = detailLevel,
        captureRitualState = captureRitualState
    )

    // 2. Centerpiece Figurine: Ultra-HD Photorealistic Studio Statue (5 Divine Beasts) OR Museum Jade-Gold Relief (17 Others)
    val figurineCenter = Offset(
        x = viewportCenter.x,
        y = viewportCenter.y - (if (detailLevel == FigurineDetailLevel.ARENA_MINI) 0f else unitPixels * 0.05f) + hoverBobPx
    )
    val baseRadius = when (detailLevel) {
        FigurineDetailLevel.HERO_COLLECTIBLE -> unitPixels * 0.90f * camera.zoom
        FigurineDetailLevel.PORTRAIT_RELIEF -> unitPixels * 0.94f * camera.zoom
        FigurineDetailLevel.ARENA_MINI -> unitPixels * 0.88f * camera.zoom
    }.coerceAtLeast(8f)

    val divineBmp = if (!spirit.name.contains("凶神")) divineBitmaps[spirit.id] else null
    if (divineBmp != null) {
        drawStudioFigurineBitmapInCanvas(
            bitmap = divineBmp,
            spirit = spirit,
            center = figurineCenter,
            radiusPx = baseRadius,
            animPhase = animPhase,
            isMutated = isMutated,
            yawHintRad = camera.yawRad,
            showMedallionRim = detailLevel != FigurineDetailLevel.HERO_COLLECTIBLE
        )
    } else {
        drawSculptedJadeReliefFigurine(
            spirit = spirit,
            center = figurineCenter,
            radiusPx = baseRadius,
            camera = camera,
            animPhase = animPhase,
            isMutated = isMutated,
            detailLevel = detailLevel,
            spotlightEnabled = spotlightEnabled
        )
    }

    // 3. Front 3D Layers (Front-half Halo + Front-half Capture Vortex + Foreground DOF Particles)
    drawFigurineShowcaseFront3D(
        spirit = spirit,
        camera = camera,
        viewportCenter = viewportCenter,
        unitPixels = unitPixels,
        animPhase = animPhase,
        isMutated = isMutated,
        detailLevel = detailLevel,
        captureRitualState = captureRitualState
    )
}

private val RELIEF_FACE_CLIP_PATH = ThreadLocalScratch { Path() }
private val RELIEF_SCRATCH_PATH = ThreadLocalScratch { Path() }

private fun populateCarvedPlaquePath(target: Path, cx: Float, cy: Float, radX: Float, radY: Float): Path {
    val sides = 8
    target.rewind()
    for (i in 0 until sides) {
        val a = (i * 45.0 - 22.5) * (PI / 180.0)
        val px = cx + cos(a).toFloat() * radX
        val py = cy + sin(a).toFloat() * radY
        if (i == 0) target.moveTo(px, py) else target.lineTo(px, py)
    }
    target.close()
    return target
}

/**
 * Museum-Grade Multi-Layer Carved Nephrite-Jade, Obsidian Lacquer & 24K Gold Bas-Relief Sculpture Engine
 * (博物馆级多层精雕玉石描金手办引擎) for the 13 Bestiary Spirits & 4 World Bosses.
 *
 * Replaces all crude geometric spheres/lines with:
 * - Physical 3D extruded octagonal bronze-and-jade relief plaque reacting to camera yaw/pitch
 * - Multi-plane parallax depth separation (back halo -> extruded relief shadow -> gilded sculpt -> studio glaze)
 * - Bespoke terrifying ancient-bronze sculpted masks for the 4 World Bosses (饕餮/穷奇/浑沌/梼杌)
 * - Dynamic museum three-point spotlight sweep & porcelain lacquer specular reflections
 */
fun DrawScope.drawSculptedJadeReliefFigurine(
    spirit: SpiritPet,
    center: Offset,
    radiusPx: Float,
    camera: Camera3DState,
    animPhase: Float,
    isMutated: Boolean,
    detailLevel: FigurineDetailLevel,
    spotlightEnabled: Boolean = true
) {
    val r = radiusPx.coerceAtLeast(8f)
    val isWorldBoss = spirit.name.contains("凶神")
    val elemColor = when {
        isMutated -> CinnabarLight
        isWorldBoss -> CinnabarTertiary
        else -> spirit.element.color
    }
    val secondaryColor = if (isMutated || isWorldBoss) ElementThunder else GoldLight

    // Subtle 3D tilt-foreshortening & parallax offsets derived cleanly from camera yaw/pitch
    val yawSin = sin(camera.yawRad).coerceIn(-0.65f, 0.65f)
    val pitchSin = sin(camera.pitchRad - 0.18f).coerceIn(-0.45f, 0.45f)
    val scaleX3D = (1f - kotlin.math.abs(yawSin) * 0.18f).coerceIn(0.80f, 1.0f)
    val scaleY3D = (1f - kotlin.math.abs(pitchSin) * 0.10f).coerceIn(0.88f, 1.0f)

    // Physical extrusion thickness shifts opposite tilt angle (creating real sculpted plaque depth!)
    val extrudeX = -yawSin * r * 0.16f
    val extrudeY = (r * 0.08f) - pitchSin * r * 0.12f

    // Parallax shifts per depth layer
    val backParallax = Offset(-yawSin * r * 0.08f, -pitchSin * r * 0.06f)
    val frontParallax = Offset(yawSin * r * 0.07f, pitchSin * r * 0.05f)

    val plaqueRx = r * 0.96f * scaleX3D
    val plaqueRy = r * 0.98f * scaleY3D
    val scratchPath = RELIEF_SCRATCH_PATH.obtain()
    val facePath = RELIEF_FACE_CLIP_PATH.obtain()

    // 1. Soft Studio Back-Rim Glow & Ambient Occlusion Halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                elemColor.copy(alpha = 0.40f),
                secondaryColor.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = center + backParallax,
            radius = r * 1.40f
        ),
        radius = r * 1.40f,
        center = center + backParallax
    )

    // 2. Multi-Step 3D Extruded Rosewood & Gilded Bronze Slab Side Thickness (真实立体浮雕厚度)
    populateCarvedPlaquePath(scratchPath, center.x + extrudeX * 1.45f, center.y + extrudeY * 1.55f, plaqueRx * 1.02f, plaqueRy * 1.02f)
    drawPath(scratchPath, color = InkBlack.copy(alpha = 0.80f))

    val rimSteps = if (detailLevel == FigurineDetailLevel.ARENA_MINI) 2 else 4
    for (s in rimSteps downTo 1) {
        val frac = s / rimSteps.toFloat()
        populateCarvedPlaquePath(
            target = scratchPath,
            cx = center.x + extrudeX * frac,
            cy = center.y + extrudeY * frac,
            radX = plaqueRx * (1f + 0.025f * frac),
            radY = plaqueRy * (1f + 0.025f * frac)
        )
        drawPath(
            path = scratchPath,
            color = blendColor(
                if (isWorldBoss) Color(0xFF471A14) else Color(0xFF5A401E),
                InkBlack,
                frac * 0.58f
            )
        )
    }

    // 3. Carved Nephrite-Jade / Obsidian Lacquer Medallion Face (温润青玉与黑曜底托)
    populateCarvedPlaquePath(facePath, center.x, center.y, plaqueRx, plaqueRy)
    val keyLightOffset = Offset(center.x - plaqueRx * 0.34f + frontParallax.x, center.y - plaqueRy * 0.38f + frontParallax.y)
    drawPath(
        path = facePath,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to blendColor(elemColor, Color.White, 0.22f).copy(alpha = 0.44f),
                0.42f to blendColor(InkCardElevated, elemColor, 0.34f),
                0.78f to InkCard,
                1.0f to InkBlack
            ),
            center = keyLightOffset,
            radius = r * 1.32f
        )
    )

    // 4. Sculpted Interior Layered Relief Anatomy (clipped cleanly inside the carved jade medallion)
    clipPath(facePath) {
        // 4a. Back-layer engraved celestial ring (slower parallax)
        if (detailLevel != FigurineDetailLevel.ARENA_MINI) {
            drawCircle(
                color = GoldLight.copy(alpha = 0.24f),
                radius = r * 0.74f,
                center = center + backParallax,
                style = Stroke(
                    width = (r * 0.024f).coerceAtLeast(1.0f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.14f, r * 0.07f), animPhase * 12f)
                )
            )
        }

        // 4b. Sculpted Cast Shadow Pass (creates unmistakable bas-relief depth!)
        val sculptBox = r * 1.66f
        val shadowShiftX = (r * 0.055f) - yawSin * r * 0.06f
        val shadowShiftY = (r * 0.075f) - pitchSin * r * 0.04f

        withTransform({
            translate(
                left = center.x - sculptBox * 0.5f + shadowShiftX,
                top = center.y - sculptBox * 0.5f + shadowShiftY
            )
            scale(scaleX = scaleX3D, scaleY = scaleY3D, pivot = Offset(sculptBox * 0.5f, sculptBox * 0.5f))
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(InkBlack.copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(sculptBox * 0.5f, sculptBox * 0.5f),
                    radius = sculptBox * 0.44f
                ),
                radius = sculptBox * 0.44f,
                center = Offset(sculptBox * 0.5f, sculptBox * 0.5f)
            )
        }

        // 4c. Main Precision Sculpted Relief Figure (bespoke World Bosses OR detailed Gongbi spirits)
        withTransform({
            translate(
                left = center.x - sculptBox * 0.5f + frontParallax.x,
                top = center.y - sculptBox * 0.5f + frontParallax.y
            )
            scale(scaleX = scaleX3D, scaleY = scaleY3D, pivot = Offset(sculptBox * 0.5f, sculptBox * 0.5f))
        }) {
            if (isWorldBoss) {
                drawWorldBossSculptedRelief(
                    spirit = spirit,
                    boxWidth = sculptBox,
                    boxHeight = sculptBox,
                    animPhase = animPhase
                )
            } else {
                drawShanHaiSpiritTotemAt(
                    spirit = spirit,
                    boxWidth = sculptBox,
                    boxHeight = sculptBox,
                    isMutated = isMutated,
                    includeScrollBackdrop = false,
                    animPhase = animPhase
                )
            }
        }

        // 4d. Museum Studio 3-Point Lacquer Glaze & Dynamic Sweeping Spotlight (动态棚拍追光)
        if (spotlightEnabled) {
            val spotX = center.x + (yawSin * 0.58f + cos(animPhase * 0.85f) * 0.28f) * plaqueRx
            val spotY = center.y - plaqueRy * 0.36f + pitchSin * plaqueRy * 0.25f

            // Glossy porcelain-jade studio key highlight
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (detailLevel == FigurineDetailLevel.HERO_COLLECTIBLE) 0.28f else 0.22f),
                        GoldLight.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(spotX, spotY),
                    radius = r * 0.72f
                ),
                topLeft = Offset(center.x - plaqueRx, center.y - plaqueRy),
                size = Size(plaqueRx * 2f, plaqueRy * 2f),
                blendMode = BlendMode.Screen
            )

            // Diagonal moving studio softbox glass reflection band
            val bandShift = (yawSin * 0.45f + sin(animPhase * 0.7f) * 0.22f) * plaqueRx
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.22f),
                        GoldLight.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    start = Offset(center.x - plaqueRx + bandShift, center.y - plaqueRy),
                    end = Offset(center.x + plaqueRx * 0.4f + bandShift, center.y + plaqueRy)
                ),
                start = Offset(center.x - plaqueRx * 0.5f + bandShift, center.y - plaqueRy * 1.1f),
                end = Offset(center.x + plaqueRx * 0.45f + bandShift, center.y + plaqueRy * 1.1f),
                strokeWidth = r * 0.28f,
                blendMode = BlendMode.Screen
            )
        }

        // Subtle warm lower-right elemental bounce light
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(elemColor.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(center.x + plaqueRx * 0.45f, center.y + plaqueRy * 0.55f),
                radius = r * 0.75f
            ),
            radius = r * 0.75f,
            center = Offset(center.x + plaqueRx * 0.45f, center.y + plaqueRy * 0.55f),
            blendMode = BlendMode.Screen
        )
    }

    // 5. Outer 24K Gilded Bevel Frame + Inner Filigree Rim (描金浮雕双层边框)
    drawPath(
        path = facePath,
        brush = Brush.linearGradient(
            colors = listOf(
                GoldLight,
                elemColor.copy(alpha = 0.90f),
                GoldDark,
                GoldLight
            ),
            start = Offset(center.x - plaqueRx, center.y - plaqueRy),
            end = Offset(center.x + plaqueRx, center.y + plaqueRy)
        ),
        style = Stroke(
            width = (r * 0.075f).coerceIn(1.5f, 3.2f),
            join = StrokeJoin.Round
        )
    )

    if (detailLevel != FigurineDetailLevel.ARENA_MINI) {
        populateCarvedPlaquePath(scratchPath, center.x, center.y, plaqueRx * 0.90f, plaqueRy * 0.90f)
        drawPath(
            path = scratchPath,
            color = GoldLight.copy(alpha = 0.45f),
            style = Stroke(width = 1.0f, join = StrokeJoin.Round)
        )
    }
}

/**
 * Bespoke Museum Dark-Bronze & Cinnabar-Obsidian Sculpted Relief Artwork for the 4 Shan Hai World Bosses
 * (凶神·饕餮 / 凶神·穷奇 / 凶神·浑沌 / 凶神·梼杌) so bosses look ancient, ominous, and museum-grade.
 */
private fun DrawScope.drawWorldBossSculptedRelief(
    spirit: SpiritPet,
    boxWidth: Float,
    boxHeight: Float,
    animPhase: Float
) {
    val scratchPath = RELIEF_SCRATCH_PATH.obtain()
    val cx = boxWidth * 0.5f
    val cy = boxHeight * 0.5f
    val r = minOf(boxWidth, boxHeight) * 0.44f
    val strokeW = (r * 0.052f).coerceIn(1.2f, 3.2f)
    val fineW = (r * 0.026f).coerceIn(0.8f, 1.8f)
    val bronzeDark = Color(0xFF1F1612)
    val bronzeMid = Color(0xFF5A3F2B)
    val crimson = CinnabarLight
    val gold = GoldLight
    val pulse = 1f + sin(animPhase * 2.2f) * 0.04f

    when {
        spirit.name.contains("饕餮") -> {
            // 商周青铜饕餮纹巨尊：双卷羊角、狞厉铜面、獠牙巨口、中央黑洞吞天核
            for (side in listOf(-1f, 1f)) {
                scratchPath.apply {
                    rewind()
                    moveTo(cx + side * r * 0.16f, cy - r * 0.32f)
                    cubicTo(
                        cx + side * r * 0.85f, cy - r * 0.96f,
                        cx + side * r * 1.04f, cy - r * 0.16f,
                        cx + side * r * 0.62f, cy - r * 0.02f
                    )
                }
                drawPath(scratchPath, color = bronzeMid, style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
                drawPath(scratchPath, color = gold, style = Stroke(width = strokeW, cap = StrokeCap.Round))
            }
            scratchPath.apply {
                rewind()
                moveTo(cx, cy - r * 0.56f)
                lineTo(cx + r * 0.62f, cy - r * 0.24f)
                lineTo(cx + r * 0.50f, cy + r * 0.52f)
                lineTo(cx, cy + r * 0.72f)
                lineTo(cx - r * 0.50f, cy + r * 0.52f)
                lineTo(cx - r * 0.62f, cy - r * 0.24f)
                close()
            }
            drawPath(scratchPath, brush = Brush.verticalGradient(listOf(bronzeMid, bronzeDark, InkBlack)))
            drawPath(scratchPath, color = gold, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            // Devouring vortex maw
            drawCircle(
                brush = Brush.radialGradient(listOf(InkBlack, crimson.copy(alpha = 0.85f), Color.Transparent), Offset(cx, cy + r * 0.28f), r * 0.34f * pulse),
                radius = r * 0.34f * pulse,
                center = Offset(cx, cy + r * 0.28f)
            )
            // Twin glowing bronze-gold demon eyes
            for (side in listOf(-1f, 1f)) {
                drawCircle(color = crimson, radius = r * 0.11f, center = Offset(cx + side * r * 0.26f, cy - r * 0.12f))
                drawCircle(color = gold, radius = r * 0.05f, center = Offset(cx + side * r * 0.26f, cy - r * 0.12f))
            }
        }
        spirit.name.contains("穷奇") -> {
            // 邽山裂空魔虎：双展紫电骨翼、狰狞雷虎头铠、额刻闪电王纹
            for (side in listOf(-1f, 1f)) {
                scratchPath.apply {
                    rewind()
                    moveTo(cx + side * r * 0.14f, cy - r * 0.06f)
                    lineTo(cx + side * r * 0.94f, cy - r * 0.66f * pulse)
                    lineTo(cx + side * r * 0.84f, cy + r * 0.18f)
                    lineTo(cx + side * r * 0.44f, cy + r * 0.04f)
                    close()
                }
                drawPath(scratchPath, brush = Brush.linearGradient(listOf(ElementThunder.copy(alpha = 0.85f), bronzeDark)))
                drawPath(scratchPath, color = gold, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            }
            scratchPath.apply {
                rewind()
                moveTo(cx, cy - r * 0.58f)
                lineTo(cx + r * 0.48f, cy - r * 0.28f)
                lineTo(cx + r * 0.38f, cy + r * 0.44f)
                lineTo(cx, cy + r * 0.62f)
                lineTo(cx - r * 0.38f, cy + r * 0.44f)
                lineTo(cx - r * 0.48f, cy - r * 0.28f)
                close()
            }
            drawPath(scratchPath, brush = Brush.verticalGradient(listOf(Color(0xFF3E2A6E), InkBlack)))
            drawPath(scratchPath, color = gold, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            for (side in listOf(-1f, 1f)) {
                drawCircle(color = ElementThunder, radius = r * 0.095f, center = Offset(cx + side * r * 0.20f, cy - r * 0.04f))
                drawCircle(color = Color.White, radius = r * 0.04f, center = Offset(cx + side * r * 0.20f, cy - r * 0.04f))
            }
        }
        spirit.name.contains("浑沌") -> {
            // 天山六翼浑沌祖魔：六片丹火赤金羽翼环抱无面鸿蒙日轮核心
            for (wIdx in 0 until 6) {
                val a = (wIdx * 60.0 + animPhase * 12.0) * (PI / 180.0)
                val tip = Offset(cx + cos(a).toFloat() * r * 0.96f * pulse, cy + sin(a).toFloat() * r * 0.96f * pulse)
                val left = Offset(cx + cos(a - 0.35).toFloat() * r * 0.46f, cy + sin(a - 0.35).toFloat() * r * 0.46f)
                val right = Offset(cx + cos(a + 0.35).toFloat() * r * 0.46f, cy + sin(a + 0.35).toFloat() * r * 0.46f)
                scratchPath.apply {
                    rewind()
                    moveTo(cx, cy)
                    lineTo(left.x, left.y)
                    lineTo(tip.x, tip.y)
                    lineTo(right.x, right.y)
                    close()
                }
                drawPath(scratchPath, brush = Brush.radialGradient(listOf(crimson, bronzeDark), Offset(cx, cy), r))
                drawPath(scratchPath, color = gold, style = Stroke(width = fineW * 1.2f, join = StrokeJoin.Round))
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(gold, crimson, InkBlack), Offset(cx, cy), r * 0.46f),
                radius = r * 0.46f,
                center = Offset(cx, cy)
            )
            drawCircle(color = gold, radius = r * 0.46f, center = Offset(cx, cy), style = Stroke(width = strokeW))
            drawCircle(color = gold.copy(alpha = 0.7f), radius = r * 0.24f, center = Offset(cx, cy), style = Stroke(width = fineW))
        }
        else -> {
            // 西荒傲狠梼杌：豪猪铁棘背刺、獠牙巨吻、青铜战甲头冠
            for (s in -3..3) {
                val ang = (-90.0 + s * 24.0) * (PI / 180.0)
                val end = Offset(cx + cos(ang).toFloat() * r * 0.94f, cy + sin(ang).toFloat() * r * 0.94f)
                drawLine(color = gold, start = Offset(cx, cy), end = end, strokeWidth = strokeW * 1.1f, cap = StrokeCap.Round)
            }
            scratchPath.apply {
                rewind()
                moveTo(cx, cy - r * 0.56f)
                lineTo(cx + r * 0.60f, cy - r * 0.14f)
                lineTo(cx + r * 0.48f, cy + r * 0.56f)
                lineTo(cx - r * 0.48f, cy + r * 0.56f)
                lineTo(cx - r * 0.60f, cy - r * 0.14f)
                close()
            }
            drawPath(scratchPath, brush = Brush.verticalGradient(listOf(Color(0xFF284D3C), bronzeDark, InkBlack)))
            drawPath(scratchPath, color = gold, style = Stroke(width = strokeW, join = StrokeJoin.Bevel))
            // Twin ivory tusks curving upward
            for (side in listOf(-1f, 1f)) {
                scratchPath.apply {
                    rewind()
                    moveTo(cx + side * r * 0.16f, cy + r * 0.36f)
                    quadraticTo(cx + side * r * 0.46f, cy + r * 0.32f, cx + side * r * 0.38f, cy + r * 0.04f)
                }
                drawPath(scratchPath, color = Color(0xFFF4EFE4), style = Stroke(width = strokeW * 1.4f, cap = StrokeCap.Round))
                drawCircle(color = crimson, radius = r * 0.085f, center = Offset(cx + side * r * 0.22f, cy - r * 0.12f))
            }
        }
    }
}

/**
 * Draws the 3-Stage Z-Occluded 3D Multi-Ring Capture Ritual Vortex wrapping genuinely
 * BEHIND (`drawBackHalf = true`) and IN FRONT OF (`drawBackHalf = false`) the collectible figurine!
 */
private fun DrawScope.draw3DCaptureVortexLayer(
    centerWorld: Vec3,
    ritualState: WanlingViewModel.CaptureRitualState,
    progress: Float,
    elementColor: Color,
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float,
    drawBackHalf: Boolean,
    pivotZCam: Float
) {
    val p = progress.coerceIn(0f, 1f)
    val squeeze = when {
        p < 0.30f -> 1.18f - (p / 0.30f) * 0.16f
        p < 0.82f -> 1.02f - ((p - 0.30f) / 0.52f) * 0.54f
        else -> 0.48f + ((p - 0.82f) / 0.18f) * (if (ritualState.isSuccess) 0.92f else 0.72f)
    }

    val ringColorA = if (p > 0.78f && ritualState.isSuccess) GoldLight else elementColor
    val ringColorB = if (p > 0.78f && !ritualState.isSuccess) CinnabarLight else GoldLight

    // Ring 1: Outer Tilted Bagua Rune Orbit
    draw3DOccludedRing(
        centerWorld = centerWorld,
        radius = 1.06f * squeeze,
        tiltXRad = 0.45f + p * 0.7f,
        tiltZRad = 0.28f,
        spinRad = p * 9.5f,
        camera = camera,
        viewportCenter = viewportCenter,
        unitPixels = unitPixels,
        color = ringColorA.copy(alpha = 0.88f),
        strokeWidth = 2.8f,
        drawBackHalf = drawBackHalf,
        dashed = true,
        pivotZCam = pivotZCam
    )
    // Ring 2: Counter-Rotating Cinnabar-Gold Seal Orbit
    draw3DOccludedRing(
        centerWorld = centerWorld,
        radius = 0.86f * squeeze,
        tiltXRad = -0.68f - p * 0.5f,
        tiltZRad = -0.52f,
        spinRad = -p * 12.0f,
        camera = camera,
        viewportCenter = viewportCenter,
        unitPixels = unitPixels,
        color = ringColorB.copy(alpha = 0.84f),
        strokeWidth = 2.2f,
        drawBackHalf = drawBackHalf,
        dashed = false,
        pivotZCam = pivotZCam
    )
    // Ring 3: High-Energy Equatorial Locking Ring
    draw3DOccludedRing(
        centerWorld = centerWorld,
        radius = 0.70f * squeeze,
        tiltXRad = 1.42f,
        tiltZRad = 0.42f * sin(p * 12f),
        spinRad = p * 15.0f,
        camera = camera,
        viewportCenter = viewportCenter,
        unitPixels = unitPixels,
        color = CinnabarTertiary.copy(alpha = 0.80f),
        strokeWidth = 2.0f,
        drawBackHalf = drawBackHalf,
        dashed = true,
        pivotZCam = pivotZCam
    )

    // Stage-3 Dramatic Shockwave Burst in Front Layer
    if (!drawBackHalf && p >= 0.82f) {
        val burstT = ((p - 0.82f) / 0.18f).coerceIn(0f, 1f)
        val centerProj = projectPoint3D(centerWorld, camera, viewportCenter, unitPixels)
        val burstR = unitPixels * (0.4f + burstT * 1.45f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (ritualState.isSuccess) GoldLight else CinnabarLight).copy(alpha = (1f - burstT) * 0.65f),
                    Color.Transparent
                ),
                center = centerProj.screenPos,
                radius = burstR.coerceAtLeast(10f)
            ),
            radius = burstR.coerceAtLeast(10f),
            center = centerProj.screenPos
        )
    }
}
