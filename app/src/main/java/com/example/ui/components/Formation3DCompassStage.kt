package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CapturedPetEntity
import com.example.data.model.SpiritPet
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Interactive 3D Perspective Five-Element Formation Compass Stage (天罡五极阵 · 3D立体莲台阵盘).
 * Supports horizontal drag to orbit all 5 lotus plinths in 360°, tap on any 3D plinth to assign
 * a spirit, renders 3D mini-figurines hovering above occupied slots, and links active synergies
 * with luminous 3D parabolic energy arcs!
 */
@Composable
fun Formation3DCompassStage(
    slotMap: Map<Int, Pair<CapturedPetEntity, SpiritPet>?>,
    synergyCount: Int,
    onSelectSlot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var userYaw by remember { mutableFloatStateOf(0.28f) }
    var isDragging by remember { mutableStateOf(false) }
    val divineBitmaps = rememberDivineFigurineBitmaps()

    LaunchedEffect(isDragging) {
        if (!isDragging) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    lastNanos = now
                    userYaw += dt * 0.20f
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "formation_3d_stage")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing)
        ),
        label = "formation_phase"
    )

    // Store latest projected slot screen positions for accurate tap-to-assign hit testing (non-snapshot map avoids draw-phase writes)
    val slotScreenAnchors = remember { HashMap<Int, Offset>() }

    val effectiveYaw = userYaw
    val stageCamera = Camera3DState(
        yawRad = effectiveYaw,
        pitchRad = 0.56f,
        zoom = 1.0f,
        fovDistance = 5.4f
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(228.dp)
            .testTag("formation_3d_compass_stage"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkBlack),
        border = BorderStroke(
            width = 1.4.dp,
            brush = Brush.linearGradient(
                listOf(GoldLight.copy(alpha = 0.8f), JadePrimary.copy(alpha = 0.7f), GoldDark)
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false }
                        ) { change, dragAmount ->
                            change.consume()
                            userYaw += dragAmount.x * 0.0085f
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val hit = slotScreenAnchors.entries
                                .minByOrNull { (_, pos) -> hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) }
                            if (hit != null && hypot(tapOffset.x - hit.value.x, tapOffset.y - hit.value.y) <= 72f) {
                                onSelectSlot(hit.key)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w * 0.5f, h * 0.56f)
                val unitPx = minOf(w, h) * 0.34f

                // 1. Deep Mystic Void & Golden Celestial Halo Backdrop
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            JadePrimary.copy(alpha = 0.24f),
                            GoldSecondary.copy(alpha = 0.12f),
                            InkSurface.copy(alpha = 0.94f),
                            InkBlack
                        ),
                        center = center,
                        radius = w * 0.65f
                    )
                )

                // 2. Giant Tilted 3D Bagua Floor Disc & Rotating Outer Rune Rings
                draw3DOccludedRing(
                    centerWorld = Vec3(0f, 0.32f, 0f),
                    radius = 1.62f,
                    tiltXRad = 0f,
                    tiltZRad = 0f,
                    spinRad = animPhase * 0.35f,
                    camera = stageCamera,
                    viewportCenter = center,
                    unitPixels = unitPx,
                    color = GoldLight.copy(alpha = 0.58f),
                    strokeWidth = 2.0f,
                    drawBackHalf = true,
                    dashed = true,
                    pivotZCam = -100f // draw full ring on floor
                )
                draw3DOccludedRing(
                    centerWorld = Vec3(0f, 0.32f, 0f),
                    radius = 1.62f,
                    tiltXRad = 0f,
                    tiltZRad = 0f,
                    spinRad = animPhase * 0.35f,
                    camera = stageCamera,
                    viewportCenter = center,
                    unitPixels = unitPx,
                    color = GoldLight.copy(alpha = 0.58f),
                    strokeWidth = 2.0f,
                    drawBackHalf = false,
                    dashed = true,
                    pivotZCam = -100f
                )
                draw3DOccludedRing(
                    centerWorld = Vec3(0f, 0.32f, 0f),
                    radius = 1.16f,
                    tiltXRad = 0f,
                    tiltZRad = 0f,
                    spinRad = -animPhase * 0.5f,
                    camera = stageCamera,
                    viewportCenter = center,
                    unitPixels = unitPx,
                    color = JadeLight.copy(alpha = 0.45f),
                    strokeWidth = 1.5f,
                    drawBackHalf = false,
                    dashed = false,
                    pivotZCam = -100f
                )

                // 3. Compute the 5 Pentagram Lotus Plinth World Positions
                val slotWorlds = (1..5).associateWith { slotIdx ->
                    val angle = ((slotIdx - 1) * 72.0 - 90.0) * (PI / 180.0)
                    Vec3(
                        x = cos(angle).toFloat() * 1.24f,
                        y = 0.28f,
                        z = sin(angle).toFloat() * 1.24f
                    )
                }

                // Draw Pentagram Star Etching on Floor connecting all 5 Plinths
                val starOrder = listOf(1, 3, 5, 2, 4, 1)
                val starPath = Path()
                starOrder.forEachIndexed { idx, slotId ->
                    val pt = projectPoint3D(slotWorlds[slotId]!!, stageCamera, center, unitPx).screenPos
                    if (idx == 0) starPath.moveTo(pt.x, pt.y) else starPath.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = starPath,
                    color = GoldSecondary.copy(alpha = if (synergyCount > 0) 0.52f else 0.24f),
                    style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                )

                // 4. Draw 3D Parabolic Synergy Energy Arcs between Occupied Plinths!
                val occupiedSlots = (1..5).filter { slotMap[it] != null }
                if (occupiedSlots.size >= 2) {
                    for (i in occupiedSlots.indices) {
                        val sA = occupiedSlots[i]
                        val sB = occupiedSlots[(i + 1) % occupiedSlots.size]
                        val wA = slotWorlds[sA]!!
                        val wB = slotWorlds[sB]!!
                        val colorA = slotMap[sA]!!.second.element.color
                        val colorB = slotMap[sB]!!.second.element.color
                        val arcPath = Path()
                        val steps = 16
                        for (st in 0..steps) {
                            val t = st / steps.toFloat()
                            val archHeight = sin(t * PI.toFloat()) * 0.44f
                            val pWorld = Vec3(
                                x = wA.x + (wB.x - wA.x) * t,
                                y = wA.y - 0.14f - archHeight,
                                z = wA.z + (wB.z - wA.z) * t
                            )
                            val scr = projectPoint3D(pWorld, stageCamera, center, unitPx).screenPos
                            if (st == 0) arcPath.moveTo(scr.x, scr.y) else arcPath.lineTo(scr.x, scr.y)
                        }
                        drawPath(
                            path = arcPath,
                            brush = Brush.linearGradient(
                                colors = listOf(colorA.copy(alpha = 0.72f), GoldLight.copy(alpha = 0.85f), colorB.copy(alpha = 0.72f))
                            ),
                            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                        )
                        // Traveling luminous energy orb along the 3D arc
                        val sparkT = ((animPhase / (2f * PI.toFloat())) + i * 0.2f) % 1f
                        val sparkWorld = Vec3(
                            x = wA.x + (wB.x - wA.x) * sparkT,
                            y = wA.y - 0.14f - sin(sparkT * PI.toFloat()) * 0.44f,
                            z = wA.z + (wB.z - wA.z) * sparkT
                        )
                        val sparkProj = projectPoint3D(sparkWorld, stageCamera, center, unitPx)
                        drawCircle(color = GoldLight, radius = 3.5f * sparkProj.scale, center = sparkProj.screenPos)
                    }
                }

                // 5. Depth-Sort all 5 Plinths (Back-to-Front Painter's Algorithm) and Draw 3D Figurines!
                val sortedSlots = (1..5).map { slotId ->
                    val wPos = slotWorlds[slotId]!!
                    val proj = projectPoint3D(wPos, stageCamera, center, unitPx)
                    Triple(slotId, wPos, proj)
                }.sortedByDescending { it.third.zCam }

                sortedSlots.forEach { (slotId, _, proj) ->
                    val pair = slotMap[slotId]
                    val pCenter = proj.screenPos
                    slotScreenAnchors[slotId] = pCenter
                    val plinthR = 26f * proj.scale
                    val plinthRy = plinthR * 0.48f
                    val elemColor = pair?.second?.element?.color ?: GoldSecondary

                    // Cast ground shadow
                    drawOval(
                        color = InkBlack.copy(alpha = 0.72f),
                        topLeft = Offset(pCenter.x - plinthR * 1.12f, pCenter.y - plinthRy * 0.8f + 7f * proj.scale),
                        size = Size(plinthR * 2.24f, plinthRy * 1.9f)
                    )
                    // 3D Extruded Jade Plinth Side Cylinder
                    drawOval(
                        color = blendColor(InkCardElevated, elemColor, 0.25f),
                        topLeft = Offset(pCenter.x - plinthR, pCenter.y - plinthRy + 5f * proj.scale),
                        size = Size(plinthR * 2f, plinthRy * 2f)
                    )
                    // Plinth Top Deck
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (pair != null) elemColor.copy(alpha = 0.45f) else InkSurfaceVariant,
                                InkCard,
                                InkBlack
                            ),
                            center = pCenter,
                            radius = plinthR
                        ),
                        topLeft = Offset(pCenter.x - plinthR, pCenter.y - plinthRy),
                        size = Size(plinthR * 2f, plinthRy * 2f)
                    )
                    drawOval(
                        color = if (pair != null) GoldLight.copy(alpha = 0.88f) else InkBorder,
                        topLeft = Offset(pCenter.x - plinthR, pCenter.y - plinthRy),
                        size = Size(plinthR * 2f, plinthRy * 2f),
                        style = Stroke(width = if (pair != null) 1.8f else 1.1f)
                    )

                    // Render Hovering 3D Mini-Figurine standing on the Lotus Plinth!
                    if (pair != null) {
                        val (pet, spirit) = pair
                        val miniCam = Camera3DState(
                            yawRad = effectiveYaw + slotId * 0.6f,
                            pitchRad = 0.22f,
                            zoom = proj.scale,
                            fovDistance = 4.6f
                        )
                        drawSpiritFigurine3D(
                            spirit = spirit,
                            camera = miniCam,
                            viewportCenter = pCenter - Offset(0f, 24f * proj.scale),
                            unitPixels = 26f,
                            animPhase = animPhase + slotId * 0.8f,
                            isMutated = pet.isMutatedVariant,
                            detailLevel = FigurineDetailLevel.ARENA_MINI,
                            divineBitmaps = divineBitmaps
                        )
                    } else {
                        // Empty slot glowing center jewel
                        drawCircle(
                            color = GoldSecondary.copy(alpha = 0.45f),
                            radius = 4f * proj.scale,
                            center = pCenter
                        )
                    }
                }
            }

            // Top-left 3D Stage Title Plaque
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = InkBlack.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, GoldSecondary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "✦ 3D 天罡五极莲台",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "· 拖动旋转 · 点击莲台换阵",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }

            // Bottom-right active synergy count badge
            if (synergyCount > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = JadePrimary.copy(alpha = 0.22f),
                    border = BorderStroke(0.8.dp, JadeLight.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "灵脉共鸣 ×$synergyCount",
                        color = JadeLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
