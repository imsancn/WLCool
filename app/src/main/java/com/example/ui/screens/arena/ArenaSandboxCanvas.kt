package com.example.ui.screens.arena

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BattlefieldHazardType
import com.example.data.model.SkillTrajectoryPattern
import com.example.domain.arena.ArenaFighter
import com.example.domain.arena.ArenaMatchState
import com.example.ui.components.ArenaCameraMode
import com.example.ui.components.Camera3DState
import com.example.ui.components.FigurineDetailLevel
import com.example.ui.components.arenaScreenToWorld
import com.example.ui.components.arenaWorldToScreen
import com.example.ui.components.drawArena3DPillar
import com.example.ui.components.drawArena3DStageFloor
import com.example.ui.components.drawSpiritFigurine3D
import com.example.ui.components.rememberDivineFigurineBitmaps
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.CinnabarTertiary
import com.example.ui.theme.ElementEarth
import com.example.ui.theme.ElementFire
import com.example.ui.theme.ElementThunder
import com.example.ui.theme.ElementWater
import com.example.ui.theme.ElementWood
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.JadeLight
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val INK_BLOOM_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)

@Composable
internal fun ArenaSandboxCanvas(
    state: ArenaMatchState,
    cameraMode: ArenaCameraMode = ArenaCameraMode.PERSPECTIVE_3D,
    isManualMode: Boolean = false,
    onTapArena: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val realm = state.battlefieldRealm
    val realmColor = realm.primaryElement.color
    val secondaryRealmColor = realm.secondaryElement.color
    val divineBitmaps = rememberDivineFigurineBitmaps()
    val sortedObstacles = remember(state.obstacles) { state.obstacles.sortedBy { it.y } }
    val scratchPath = remember { Path() }

    val targetPerspective = when (cameraMode) {
        ArenaCameraMode.PERSPECTIVE_3D -> 1.0f
        ArenaCameraMode.ISOMETRIC_25D -> 0.56f
        ArenaCameraMode.TOP_DOWN_TACTICAL -> 0.0f
    }
    val perspectiveFactor by animateFloatAsState(
        targetValue = targetPerspective,
        animationSpec = tween(durationMillis = 380),
        label = "arena_3d_perspective"
    )
    // Keep gesture recognizer stable across camera animations instead of restarting pointerInput
    val latestPerspective by rememberUpdatedState(perspectiveFactor)
    val latestOnTapArena by rememberUpdatedState(onTapArena)

    // Dynamic Impact Camera Micro-Shake triggered on heavy HP drops, combo blooms & tribulations
    var shakeOffset by remember { mutableStateOf(Offset.Zero) }
    var lastTotalHp by remember(state.matchNumber) { mutableFloatStateOf(state.fighterBlue.hp + state.fighterRed.hp) }
    var lastBloomCount by remember(state.matchNumber) { mutableIntStateOf(state.inkBlooms.size) }
    var shakeTriggerId by remember { mutableIntStateOf(0) }
    var shakeStrength by remember { mutableFloatStateOf(0f) }

    val curTotalHp = state.fighterBlue.hp + state.fighterRed.hp
    LaunchedEffect(curTotalHp, state.inkBlooms.size) {
        val hpDrop = lastTotalHp - curTotalHp
        val newBloom = state.inkBlooms.size > lastBloomCount
        if (hpDrop > 18f || newBloom) {
            shakeStrength = when {
                hpDrop > 140f || newBloom -> 8.5f
                hpDrop > 65f -> 5.5f
                else -> 3.2f
            }
            shakeTriggerId++
        }
        lastTotalHp = curTotalHp
        lastBloomCount = state.inkBlooms.size
    }

    LaunchedEffect(shakeTriggerId) {
        if (shakeTriggerId > 0 && shakeStrength > 0.5f) {
            val frames = 10
            for (f in 0 until frames) {
                val decay = 1f - (f.toFloat() / frames)
                val sx = sin(f * 2.7f) * shakeStrength * decay
                val sy = cos(f * 3.1f) * shakeStrength * 0.72f * decay
                shakeOffset = Offset(sx, sy)
                delay(18L)
            }
            shakeOffset = Offset.Zero
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "arena_sandbox_fx")
    val animPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing)
        ),
        label = "sandbox_phase"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(InkBlack)
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(GoldLight.copy(alpha = 0.8f), realmColor.copy(alpha = 0.7f), secondaryRealmColor.copy(alpha = 0.6f), GoldDark)
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val worldPt = arenaScreenToWorld(
                        screenPos = offset,
                        canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                        perspectiveFactor = latestPerspective
                    )
                    latestOnTapArena(worldPt.x, worldPt.y)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val animPhase = animPhaseState.value
            val scaleX = size.width / 1000f
            val center = arenaWorldToScreen(500f, 310f, 0f, size, perspectiveFactor, shakeOffset).pos

            // 0. 3D Perspective Floating Jade/Obsidian Arena Slab, Grid & Tilted Bagua Compass
            drawArena3DStageFloor(
                realmColor = realmColor,
                secondaryRealmColor = secondaryRealmColor,
                perspectiveFactor = perspectiveFactor,
                animPhase = animPhase,
                shakeOffset = shakeOffset
            )

            // Realm-Specific Environmental Art Details (六大秘境专属地貌纹理)
            when (realm.id) {
                "realm_kunlun" -> {
                    for (c in 0..3) {
                        val cxCloud = size.width * (0.18f + c * 0.22f) + sin(animPhase + c) * 12f
                        val cyCloud = size.height * (if (c % 2 == 0) 0.16f else 0.84f)
                        drawCircle(
                            color = GoldLight.copy(alpha = 0.12f),
                            radius = 28f,
                            center = Offset(cxCloud, cyCloud),
                            style = Stroke(width = 1.2f)
                        )
                    }
                }
                "realm_buzhou" -> {
                    for (rIdx in -1..1) {
                        scratchPath.apply {
                            rewind()
                            moveTo(size.width * (0.22f + rIdx * 0.12f), size.height * 0.12f)
                            lineTo(size.width * (0.45f + rIdx * 0.08f), size.height * 0.44f)
                            lineTo(size.width * (0.38f + rIdx * 0.10f), size.height * 0.62f)
                            lineTo(size.width * (0.68f + rIdx * 0.12f), size.height * 0.88f)
                        }
                        drawPath(scratchPath, color = realmColor.copy(alpha = 0.25f), style = Stroke(width = 3.2f))
                        drawPath(scratchPath, color = GoldLight.copy(alpha = 0.38f), style = Stroke(width = 1.1f))
                    }
                }
                "realm_guixu" -> {
                    for (wRow in 1..4) {
                        val wy = size.height * (wRow / 5f)
                        scratchPath.apply {
                            rewind()
                            moveTo(0f, wy)
                            cubicTo(
                                size.width * 0.33f, wy + sin(animPhase + wRow) * 18f,
                                size.width * 0.66f, wy - cos(animPhase + wRow) * 18f,
                                size.width, wy
                            )
                        }
                        drawPath(scratchPath, color = ElementWater.copy(alpha = 0.22f), style = Stroke(width = 1.6f))
                    }
                }
                "realm_nanming" -> {
                    for (v in 0..5) {
                        val ang = v * (PI.toFloat() / 3f)
                        scratchPath.apply {
                            rewind()
                            moveTo(center.x, center.y)
                            quadraticTo(
                                center.x + cos(ang + 0.3f) * size.width * 0.22f,
                                center.y + sin(ang + 0.3f) * size.height * 0.22f,
                                center.x + cos(ang) * size.width * 0.46f,
                                center.y + sin(ang) * size.height * 0.46f
                            )
                        }
                        drawPath(scratchPath, color = CinnabarLight.copy(alpha = 0.22f), style = Stroke(width = 2.4f))
                        drawPath(scratchPath, color = GoldLight.copy(alpha = 0.30f), style = Stroke(width = 0.9f))
                    }
                }
                "realm_qingqiu" -> {
                    for (p in 0 until 14) {
                        val px = (size.width * ((p * 0.077f + animPhase * 0.05f) % 1f))
                        val py = (size.height * ((p * 0.13f + sin(animPhase + p) * 0.04f).coerceIn(0.05f, 0.95f)))
                        drawCircle(color = Color(0xFFFF758F).copy(alpha = 0.45f), radius = 3.5f, center = Offset(px, py))
                        drawCircle(color = GoldLight.copy(alpha = 0.35f), radius = 1.6f, center = Offset(px + 2f, py - 1f))
                    }
                }
                "realm_leichi" -> {
                    for (cornerX in listOf(0.12f, 0.88f)) {
                        for (cornerY in listOf(0.16f, 0.84f)) {
                            val cPt = Offset(size.width * cornerX, size.height * cornerY)
                            drawCircle(color = ElementThunder.copy(alpha = 0.28f), radius = 26f, center = cPt, style = Stroke(width = 1.5f))
                            drawCircle(color = GoldLight.copy(alpha = 0.35f), radius = 16f, center = cPt, style = Stroke(width = 1f))
                        }
                    }
                }
            }

            // 1b. Draw Interactive Battlefield Hazards projected onto 3D Floor
            for (hazard in state.hazards) {
                val hProj = arenaWorldToScreen(hazard.x, hazard.y, 0f, size, perspectiveFactor, shakeOffset)
                val hCenter = hProj.pos
                val hRad = hazard.radius * scaleX * hProj.depthScale
                val pulse = (hazard.pulseTicks % 48) / 48f

                when (hazard.type) {
                    BattlefieldHazardType.SPIRIT_SPRING -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    JadeLight.copy(alpha = 0.45f),
                                    ElementWater.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.1f
                            ),
                            radius = hRad * 1.1f,
                            center = hCenter
                        )
                        drawCircle(
                            color = JadeLight.copy(alpha = 0.72f * (1f - pulse * 0.6f)),
                            radius = hRad * (0.38f + pulse * 0.62f),
                            center = hCenter,
                            style = Stroke(width = 1.8f)
                        )
                        for (petal in 0 until 8) {
                            val pAngle = animPhase * 0.3f + petal * (PI.toFloat() / 4f)
                            val tipX = hCenter.x + cos(pAngle) * (hRad * 0.72f)
                            val tipY = hCenter.y + sin(pAngle) * (hRad * 0.72f)
                            val leftA = pAngle - 0.28f
                            val rightA = pAngle + 0.28f
                            scratchPath.apply {
                                rewind()
                                moveTo(hCenter.x, hCenter.y)
                                quadraticTo(
                                    hCenter.x + cos(leftA) * (hRad * 0.46f),
                                    hCenter.y + sin(leftA) * (hRad * 0.46f),
                                    tipX,
                                    tipY
                                )
                                quadraticTo(
                                    hCenter.x + cos(rightA) * (hRad * 0.46f),
                                    hCenter.y + sin(rightA) * (hRad * 0.46f),
                                    hCenter.x,
                                    hCenter.y
                                )
                                close()
                            }
                            drawPath(scratchPath, color = JadeLight.copy(alpha = 0.28f))
                            drawPath(scratchPath, color = GoldLight.copy(alpha = 0.68f), style = Stroke(width = 1.1f))
                        }
                        drawCircle(color = GoldLight, radius = hRad * 0.14f, center = hCenter)
                    }

                    BattlefieldHazardType.ERUPTION_HAZARD -> {
                        val chargeAlpha = 0.24f + pulse * 0.58f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GoldLight.copy(alpha = chargeAlpha),
                                    CinnabarLight.copy(alpha = chargeAlpha * 0.85f),
                                    ElementFire.copy(alpha = chargeAlpha * 0.4f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.08f
                            ),
                            radius = hRad * 1.08f,
                            center = hCenter
                        )
                        for (s in 0 until 8) {
                            val sAng = s * (PI.toFloat() / 4f) - animPhase * 0.4f
                            drawLine(
                                color = GoldLight.copy(alpha = 0.55f),
                                start = Offset(hCenter.x + cos(sAng) * hRad * 0.2f, hCenter.y + sin(sAng) * hRad * 0.2f),
                                end = Offset(hCenter.x + cos(sAng) * hRad * (0.5f + 0.45f * pulse), hCenter.y + sin(sAng) * hRad * (0.5f + 0.45f * pulse)),
                                strokeWidth = 1.8f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(
                            color = CinnabarLight.copy(alpha = 0.85f),
                            radius = hRad * pulse.coerceIn(0.18f, 1f),
                            center = hCenter,
                            style = Stroke(width = 2.4f)
                        )
                        drawCircle(
                            color = GoldLight.copy(alpha = 0.65f),
                            radius = hRad,
                            center = hCenter,
                            style = Stroke(
                                width = 1.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), animPhase * 16f)
                            )
                        )
                    }

                    BattlefieldHazardType.VORTEX_CURRENT -> {
                        val vColor = if (state.gravityInverted) CinnabarLight else ElementEarth
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    InkBlack.copy(alpha = 0.88f),
                                    vColor.copy(alpha = 0.36f),
                                    GoldSecondary.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.05f
                            ),
                            radius = hRad * 1.05f,
                            center = hCenter
                        )
                        val rot = animPhase * (if (state.gravityInverted) -1.6f else 1.6f)
                        for (arm in 0 until 8) {
                            val a1 = rot + arm * (PI.toFloat() / 4f)
                            val aMid = a1 + (if (state.gravityInverted) -0.45f else 0.45f)
                            val a2 = a1 + (if (state.gravityInverted) -0.95f else 0.95f)
                            scratchPath.apply {
                                rewind()
                                moveTo(hCenter.x + cos(a1) * hRad * 0.16f, hCenter.y + sin(a1) * hRad * 0.16f)
                                quadraticTo(
                                    hCenter.x + cos(aMid) * hRad * 0.58f,
                                    hCenter.y + sin(aMid) * hRad * 0.58f,
                                    hCenter.x + cos(a2) * hRad * 0.96f,
                                    hCenter.y + sin(a2) * hRad * 0.96f
                                )
                            }
                            drawPath(
                                scratchPath,
                                color = (if (arm % 2 == 0) GoldLight else vColor).copy(alpha = 0.62f),
                                style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(color = GoldLight, radius = hRad * 0.16f, center = hCenter, style = Stroke(width = 1.6f))
                    }

                    BattlefieldHazardType.PORTAL_GATE -> {
                        val targetPos = arenaWorldToScreen(hazard.targetX, hazard.targetY, 0f, size, perspectiveFactor, shakeOffset).pos
                        drawLine(
                            color = GoldLight.copy(alpha = 0.24f),
                            start = hCenter,
                            end = targetPos,
                            strokeWidth = 1.4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), -animPhase * 28f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    InkBlack.copy(alpha = 0.85f),
                                    ElementWood.copy(alpha = 0.50f),
                                    GoldLight.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.12f
                            ),
                            radius = hRad * 1.12f,
                            center = hCenter
                        )
                        for (tri in 0..1) {
                            scratchPath.apply {
                                rewind()
                                for (v in 0..2) {
                                    val ang = animPhase * (if (tri == 0) 1.2f else -1.2f) + tri * (PI.toFloat() / 3f) + v * (2f * PI.toFloat() / 3f)
                                    val px = hCenter.x + cos(ang) * hRad * 0.78f
                                    val py = hCenter.y + sin(ang) * hRad * 0.78f
                                    if (v == 0) moveTo(px, py) else lineTo(px, py)
                                }
                                close()
                            }
                            drawPath(
                                scratchPath,
                                color = if (tri == 0) GoldLight.copy(alpha = 0.80f) else ElementWood.copy(alpha = 0.75f),
                                style = Stroke(width = 1.6f, join = StrokeJoin.Round)
                            )
                        }
                        drawCircle(
                            color = GoldLight,
                            radius = hRad * 0.92f,
                            center = hCenter,
                            style = Stroke(
                                width = 2.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f), animPhase * 24f)
                            )
                        )
                    }

                    BattlefieldHazardType.THUNDER_CHAIN -> {
                        val leftNode = Offset(hCenter.x - hRad * 1.25f, hCenter.y)
                        val rightNode = Offset(hCenter.x + hRad * 1.25f, hCenter.y)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ElementThunder.copy(alpha = 0.42f),
                                    GoldLight.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.2f
                            ),
                            radius = hRad * 1.2f,
                            center = hCenter
                        )
                        scratchPath.apply {
                            rewind()
                            moveTo(leftNode.x, leftNode.y)
                            val segments = 8
                            for (seg in 1 until segments) {
                                val t = seg.toFloat() / segments
                                val lx = leftNode.x + (rightNode.x - leftNode.x) * t
                                val jitter = sin(animPhase * 9f + seg * 2.1f) * (hRad * 0.34f)
                                lineTo(lx, hCenter.y + jitter)
                            }
                            lineTo(rightNode.x, rightNode.y)
                        }
                        drawPath(scratchPath, color = ElementThunder.copy(alpha = 0.85f), style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(scratchPath, color = GoldLight, style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(color = GoldLight, radius = 5.5f, center = leftNode)
                        drawCircle(color = GoldLight, radius = 5.5f, center = rightNode)
                    }
                }
            }

            // 2. Draw Persistent Law Domain Fields projected on 3D Arena Floor
            for (zone in state.domainZones) {
                val zProj = arenaWorldToScreen(zone.x, zone.y, 0f, size, perspectiveFactor, shakeOffset)
                val zCenter = zProj.pos
                val zRadius = zone.radius * scaleX * zProj.depthScale
                val lifeRatio = (zone.ticksRemaining.toFloat() / zone.maxTicks.coerceAtLeast(1)).coerceIn(0.15f, 1f)
                val elemColor = zone.element.color

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            elemColor.copy(alpha = 0.32f * lifeRatio),
                            InkBlack.copy(alpha = 0.55f * lifeRatio),
                            elemColor.copy(alpha = 0.16f * lifeRatio),
                            Color.Transparent
                        ),
                        center = zCenter,
                        radius = zRadius
                    ),
                    radius = zRadius,
                    center = zCenter
                )
                drawCircle(
                    color = elemColor.copy(alpha = 0.78f * lifeRatio),
                    radius = zRadius,
                    center = zCenter,
                    style = Stroke(
                        width = 2.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 7f), animPhase * 32f)
                    )
                )
                drawCircle(
                    color = GoldLight.copy(alpha = 0.55f * lifeRatio),
                    radius = zRadius * 0.74f,
                    center = zCenter,
                    style = Stroke(
                        width = 1.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), -animPhase * 24f)
                    )
                )

                val rotOffset = animPhase * 0.65f
                for (sq in 0..1) {
                    scratchPath.apply {
                        rewind()
                        for (v in 0..3) {
                            val a = rotOffset + sq * (PI.toFloat() / 4f) + v * (PI.toFloat() / 2f)
                            val px = zCenter.x + cos(a) * (zRadius * 0.74f)
                            val py = zCenter.y + sin(a) * (zRadius * 0.74f)
                            if (v == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(scratchPath, color = GoldLight.copy(alpha = 0.32f * lifeRatio), style = Stroke(width = 1.2f))
                }

                for (k in 0 until 12) {
                    val ang = rotOffset + k * (PI.toFloat() / 6f)
                    val innerPt = Offset(zCenter.x + cos(ang) * (zRadius * 0.74f), zCenter.y + sin(ang) * (zRadius * 0.74f))
                    val outerPt = Offset(zCenter.x + cos(ang) * (zRadius * 0.96f), zCenter.y + sin(ang) * (zRadius * 0.96f))
                    drawLine(
                        color = GoldLight.copy(alpha = 0.52f * lifeRatio),
                        start = innerPt,
                        end = outerPt,
                        strokeWidth = if (k % 3 == 0) 2.2f else 1.2f
                    )
                }
            }

            // 3. Draw Five-Element Ink Wash Blooms projected in 3D
            for (bloom in state.inkBlooms) {
                val bProj = arenaWorldToScreen(bloom.x, bloom.y, 4f * perspectiveFactor, size, perspectiveFactor, shakeOffset)
                val bCenter = bProj.pos
                val progress = 1f - (bloom.ticksRemaining.toFloat() / bloom.maxTicks.coerceAtLeast(1)).coerceIn(0f, 1f)
                val alpha = (1f - progress).coerceIn(0.05f, 1f)
                val curRadius = (bloom.maxRadius * scaleX * bProj.depthScale) * (0.28f + 0.72f * progress)
                val elemColor = bloom.element.color

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            InkBlack.copy(alpha = 0.80f * alpha),
                            elemColor.copy(alpha = 0.55f * alpha),
                            GoldLight.copy(alpha = 0.30f * alpha),
                            Color.Transparent
                        ),
                        center = bCenter,
                        radius = curRadius
                    ),
                    radius = curRadius,
                    center = bCenter
                )
                drawCircle(
                    color = GoldLight.copy(alpha = 0.75f * alpha),
                    radius = curRadius * 0.86f,
                    center = bCenter,
                    style = Stroke(
                        width = 2.6f * alpha,
                        pathEffect = INK_BLOOM_DASH_EFFECT
                    )
                )
                for (d in 0 until 8) {
                    val dAng = d * (PI.toFloat() / 4f) + (bloom.id % 7) * 0.25f
                    val dDist = curRadius * (0.62f + (d % 3) * 0.18f)
                    val dropPos = Offset(bCenter.x + cos(dAng) * dDist, bCenter.y + sin(dAng) * dDist)
                    drawCircle(
                        color = (if (d % 3 == 0) GoldLight else elemColor).copy(alpha = 0.68f * alpha),
                        radius = (5.2f - d * 0.35f).coerceAtLeast(2.2f) * alpha,
                        center = dropPos
                    )
                    drawLine(
                        color = elemColor.copy(alpha = 0.48f * alpha),
                        start = Offset(bCenter.x + cos(dAng) * curRadius * 0.25f, bCenter.y + sin(dAng) * curRadius * 0.25f),
                        end = dropPos,
                        strokeWidth = 1.6f * alpha,
                        cap = StrokeCap.Round
                    )
                }
            }

            val blue = state.fighterBlue
            val red = state.fighterRed
            val blueGround = arenaWorldToScreen(blue.x, blue.y, 0f, size, perspectiveFactor, shakeOffset).pos
            val redGround = arenaWorldToScreen(red.x, red.y, 0f, size, perspectiveFactor, shakeOffset).pos

            // 4. Tactical Karma Telemetry Line on 3D Arena Floor
            drawLine(
                color = GoldLight.copy(alpha = 0.24f),
                start = blueGround,
                end = redGround,
                strokeWidth = 1.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), animPhase * 20f)
            )

            // 5. Draw 3D Extruded Sacred Dragon-Carved Jade Pillars (Depth-Sorted Back-to-Front, cached per obstacle list)
            sortedObstacles.forEach { obs ->
                drawArena3DPillar(
                    worldX = obs.x,
                    worldY = obs.y,
                    worldRadius = obs.radius,
                    realmColor = realmColor,
                    perspectiveFactor = perspectiveFactor,
                    shakeOffset = shakeOffset
                )
            }

            // 6. Draw Blink / Savage Charge 3D Afterimages (踏虚瞬移残影)
            for (ghost in state.afterimages) {
                val gProj = arenaWorldToScreen(ghost.x, ghost.y, 16f * perspectiveFactor, size, perspectiveFactor, shakeOffset)
                val gPos = gProj.pos
                val gAlpha = (ghost.ticksRemaining.toFloat() / ghost.maxTicks.coerceAtLeast(1)).coerceIn(0.12f, 0.78f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ghost.element.color.copy(alpha = 0.42f * gAlpha),
                            GoldLight.copy(alpha = 0.20f * gAlpha),
                            Color.Transparent
                        ),
                        center = gPos,
                        radius = 26f * gProj.depthScale
                    ),
                    radius = 26f * gProj.depthScale,
                    center = gPos
                )

                val ghostCam = Camera3DState(yawRad = animPhase * 0.6f, pitchRad = 0.22f, zoom = gProj.depthScale * 0.85f)
                drawSpiritFigurine3D(
                    spirit = ghost.spirit,
                    camera = ghostCam,
                    viewportCenter = gPos,
                    unitPixels = 22f,
                    animPhase = animPhase,
                    isMutated = ghost.isMutated,
                    detailLevel = FigurineDetailLevel.ARENA_MINI,
                    divineBitmaps = divineBitmaps
                )
            }

            // 7. Draw 3D Parabolic Arcing Projectiles & Ground Shadow Trails
            for (proj in state.projectiles) {
                val pColor = proj.element.color
                val peakAlt = when {
                    proj.pattern == SkillTrajectoryPattern.GIANT_SEAL -> 42f
                    proj.isUltimate -> 34f
                    else -> 22f
                } * perspectiveFactor

                proj.trail.forEachIndexed { idx, pt ->
                    val frac = (idx + 1).toFloat() / (proj.trail.size + 2)
                    val trailAlt = (10f * perspectiveFactor) + sin(frac * PI.toFloat()) * peakAlt
                    val shadowPt = arenaWorldToScreen(pt.first, pt.second, 0f, size, perspectiveFactor, shakeOffset)
                    val airPt = arenaWorldToScreen(pt.first, pt.second, trailAlt, size, perspectiveFactor, shakeOffset)

                    if (perspectiveFactor > 0.1f) {
                        drawOval(
                            color = InkBlack.copy(alpha = frac * 0.42f),
                            topLeft = Offset(shadowPt.pos.x - 5f * shadowPt.depthScale, shadowPt.pos.y - 2.5f * shadowPt.depthScale),
                            size = Size(10f * shadowPt.depthScale, 5f * shadowPt.depthScale)
                        )
                    }
                    drawCircle(
                        color = pColor.copy(alpha = frac * 0.58f),
                        radius = (proj.radius * scaleX * airPt.depthScale * (0.35f + 0.48f * frac)),
                        center = airPt.pos
                    )
                    if (idx % 2 == 0) {
                        drawCircle(
                            color = GoldLight.copy(alpha = frac * 0.48f),
                            radius = (proj.radius * scaleX * airPt.depthScale * 0.25f),
                            center = airPt.pos
                        )
                    }
                }
                val curAlt = (14f * perspectiveFactor) + peakAlt * 0.72f
                val groundProj = arenaWorldToScreen(proj.x, proj.y, 0f, size, perspectiveFactor, shakeOffset)
                val airProj = arenaWorldToScreen(proj.x, proj.y, curAlt, size, perspectiveFactor, shakeOffset)
                val pCenter = airProj.pos
                val pRad = proj.radius * scaleX * airProj.depthScale
                val pAngle = atan2(proj.vy, proj.vx)

                if (perspectiveFactor > 0.1f) {
                    drawOval(
                        color = InkBlack.copy(alpha = 0.56f),
                        topLeft = Offset(groundProj.pos.x - pRad * 1.1f, groundProj.pos.y - pRad * 0.48f),
                        size = Size(pRad * 2.2f, pRad * 0.96f)
                    )
                }

                when (proj.pattern) {
                    SkillTrajectoryPattern.PIERCING_LANCE -> {
                        val tip = Offset(pCenter.x + cos(pAngle) * pRad * 2.1f, pCenter.y + sin(pAngle) * pRad * 2.1f)
                        val tail = Offset(pCenter.x - cos(pAngle) * pRad * 2.2f, pCenter.y - sin(pAngle) * pRad * 2.2f)
                        val perpX = -sin(pAngle)
                        val perpY = cos(pAngle)
                        scratchPath.apply {
                            rewind()
                            moveTo(tip.x, tip.y)
                            lineTo(pCenter.x + perpX * pRad * 0.65f, pCenter.y + perpY * pRad * 0.65f)
                            lineTo(tail.x, tail.y)
                            lineTo(pCenter.x - perpX * pRad * 0.65f, pCenter.y - perpY * pRad * 0.65f)
                            close()
                        }
                        drawPath(scratchPath, color = pColor.copy(alpha = 0.85f))
                        drawPath(scratchPath, color = GoldLight, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
                        drawLine(
                            color = GoldLight,
                            start = Offset(pCenter.x + perpX * pRad * 1.25f, pCenter.y + perpY * pRad * 1.25f),
                            end = Offset(pCenter.x - perpX * pRad * 1.25f, pCenter.y - perpY * pRad * 1.25f),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                    }

                    SkillTrajectoryPattern.GIANT_SEAL -> {
                        val boxSide = pRad * 2.3f
                        val half = boxSide / 2f
                        drawRect(color = InkBlack.copy(alpha = 0.90f), topLeft = Offset(pCenter.x - half, pCenter.y - half), size = Size(boxSide, boxSide))
                        drawRect(color = CinnabarLight, topLeft = Offset(pCenter.x - half, pCenter.y - half), size = Size(boxSide, boxSide), style = Stroke(width = 3.2f))
                        drawRect(color = GoldLight, topLeft = Offset(pCenter.x - boxSide * 0.36f, pCenter.y - boxSide * 0.36f), size = Size(boxSide * 0.72f, boxSide * 0.72f), style = Stroke(width = 1.6f))
                        drawLine(GoldLight, Offset(pCenter.x - half * 0.6f, pCenter.y), Offset(pCenter.x + half * 0.6f, pCenter.y), 1.6f)
                        drawLine(GoldLight, Offset(pCenter.x, pCenter.y - half * 0.6f), Offset(pCenter.x, pCenter.y + half * 0.6f), 1.6f)
                    }

                    SkillTrajectoryPattern.HOMING_ORB -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, pColor, Color.Transparent),
                                center = pCenter,
                                radius = pRad * 1.85f
                            ),
                            radius = pRad * 1.85f,
                            center = pCenter
                        )
                        drawCircle(
                            color = GoldLight,
                            radius = pRad * 1.25f,
                            center = pCenter,
                            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), animPhase * 20f))
                        )
                        drawCircle(color = pColor, radius = pRad * 0.78f, center = pCenter)
                        drawCircle(color = Color.White, radius = pRad * 0.32f, center = pCenter)
                    }

                    SkillTrajectoryPattern.FAN_SCATTER -> {
                        val tip = Offset(pCenter.x + cos(pAngle) * pRad * 1.5f, pCenter.y + sin(pAngle) * pRad * 1.5f)
                        val leftWing = Offset(pCenter.x + cos(pAngle + 2.2f) * pRad * 1.2f, pCenter.y + sin(pAngle + 2.2f) * pRad * 1.2f)
                        val rightWing = Offset(pCenter.x + cos(pAngle - 2.2f) * pRad * 1.2f, pCenter.y + sin(pAngle - 2.2f) * pRad * 1.2f)
                        scratchPath.apply {
                            rewind()
                            moveTo(tip.x, tip.y)
                            lineTo(leftWing.x, leftWing.y)
                            quadraticTo(pCenter.x, pCenter.y, rightWing.x, rightWing.y)
                            close()
                        }
                        drawPath(scratchPath, color = pColor)
                        drawPath(scratchPath, color = GoldLight, style = Stroke(width = 1.4f, join = StrokeJoin.Round))
                    }

                    else -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, pColor, Color.Transparent),
                                center = pCenter,
                                radius = pRad * 1.65f
                            ),
                            radius = pRad * 1.65f,
                            center = pCenter
                        )
                        drawCircle(color = pColor, radius = pRad * 0.85f, center = pCenter)
                        if (proj.isUltimate) {
                            drawCircle(color = GoldLight, radius = pRad * 1.22f, center = pCenter, style = Stroke(width = 2.0f))
                        }
                    }
                }
            }

            // 8. Depth-Sorted 3D Sculpted Spirit Figurines on the 3D Arena Floor (zero-allocation 2-fighter sort)
            fun renderFighter(fighter: ArenaFighter, sideColor: Color) {
                val groundProj = arenaWorldToScreen(fighter.x, fighter.y, 0f, size, perspectiveFactor, shakeOffset)
                val hoverAlt = (22f + sin(animPhase * 2f + fighter.x * 0.01f) * 4f) * (0.25f + 0.75f * perspectiveFactor)
                val bodyProj = arenaWorldToScreen(fighter.x, fighter.y, hoverAlt, size, perspectiveFactor, shakeOffset)
                val gPos = groundProj.pos
                val fPos = bodyProj.pos
                val radius = 23f * groundProj.depthScale
                val squashY = 1f - 0.42f * perspectiveFactor
                val isAscendedMutant = fighter.doctrine.generation >= 4

                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            InkBlack.copy(alpha = 0.80f),
                            fighter.spirit.element.color.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = gPos,
                        radius = radius * 1.65f
                    ),
                    topLeft = Offset(gPos.x - radius * 1.5f, gPos.y - radius * 1.5f * squashY),
                    size = Size(radius * 3.0f, radius * 3.0f * squashY)
                )
                drawOval(
                    color = (if (isAscendedMutant) GoldLight else sideColor).copy(alpha = 0.72f),
                    topLeft = Offset(gPos.x - (radius + 6f), gPos.y - (radius + 6f) * squashY),
                    size = Size((radius + 6f) * 2f, (radius + 6f) * 2f * squashY),
                    style = Stroke(width = 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), animPhase * 22f))
                )

                val pointerTip = Offset(gPos.x + cos(fighter.facingAngleRad) * (radius + 14f), gPos.y + sin(fighter.facingAngleRad) * (radius + 14f) * squashY)
                val pointerLeft = Offset(gPos.x + cos(fighter.facingAngleRad - 0.28f) * (radius + 3f), gPos.y + sin(fighter.facingAngleRad - 0.28f) * (radius + 3f) * squashY)
                val pointerRight = Offset(gPos.x + cos(fighter.facingAngleRad + 0.28f) * (radius + 3f), gPos.y + sin(fighter.facingAngleRad + 0.28f) * (radius + 3f) * squashY)
                scratchPath.apply {
                    rewind()
                    moveTo(pointerTip.x, pointerTip.y)
                    lineTo(pointerLeft.x, pointerLeft.y)
                    lineTo(pointerRight.x, pointerRight.y)
                    close()
                }
                drawPath(scratchPath, color = GoldLight)
                drawPath(scratchPath, color = sideColor, style = Stroke(width = 1.1f))

                val fighterYaw = -(fighter.facingAngleRad - PI.toFloat() * 0.5f)
                val fighterCam = Camera3DState(
                    yawRad = fighterYaw,
                    pitchRad = 0.20f + 0.14f * perspectiveFactor,
                    zoom = bodyProj.depthScale * 1.08f,
                    fovDistance = 4.6f
                )
                drawSpiritFigurine3D(
                    spirit = fighter.spirit,
                    camera = fighterCam,
                    viewportCenter = fPos,
                    unitPixels = 28f,
                    animPhase = animPhase,
                    isMutated = isAscendedMutant,
                    detailLevel = FigurineDetailLevel.ARENA_MINI,
                    divineBitmaps = divineBitmaps
                )

                if (fighter.shield > 1f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, GoldLight.copy(alpha = 0.28f), GoldLight.copy(alpha = 0.65f)),
                            center = fPos,
                            radius = radius + 12f
                        ),
                        radius = radius + 12f,
                        center = fPos
                    )
                    drawCircle(color = GoldLight.copy(alpha = 0.72f), radius = radius + 12f, center = fPos, style = Stroke(width = 2.4f))
                }

                val barW = 50f * bodyProj.depthScale
                val hpBarH = 5.5f
                val mpBarH = 3.0f
                val hpTopLeft = Offset(fPos.x - barW / 2f, fPos.y - radius * 1.45f - 14f)
                val mpTopLeft = Offset(fPos.x - barW / 2f, fPos.y - radius * 1.45f - 7.5f)

                drawRect(color = InkBlack.copy(alpha = 0.88f), topLeft = hpTopLeft, size = Size(barW, hpBarH + mpBarH + 1.5f))
                val hpPct = (fighter.hp / fighter.maxHp).coerceIn(0f, 1f)
                drawRect(color = sideColor, topLeft = hpTopLeft, size = Size(barW * hpPct, hpBarH))
                val mpPct = (fighter.mana / 100f).coerceIn(0f, 1f)
                drawRect(color = GoldLight, topLeft = mpTopLeft, size = Size(barW * mpPct, mpBarH))
            }

            if (blue.y <= red.y) {
                renderFighter(blue, JadePrimary)
                renderFighter(red, CinnabarTertiary)
            } else {
                renderFighter(red, CinnabarTertiary)
                renderFighter(blue, JadePrimary)
            }
        }

        // Overlay Labels & Floating Combat Text
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            val density = LocalDensity.current
            val pxSize = with(density) { Size(w.toPx(), h.toPx()) }

            fun worldToDp(wx: Float, wy: Float, altZ: Float = 0f): Pair<Dp, Dp> {
                val p = arenaWorldToScreen(wx, wy, altZ, pxSize, perspectiveFactor, shakeOffset).pos
                return with(density) { p.x.toDp() to p.y.toDp() }
            }

            // Top-left Active Battlefield Watermark Tag
            Row(modifier = Modifier.padding(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = InkBlack.copy(alpha = 0.84f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, realmColor.copy(alpha = 0.75f))
                ) {
                    Text(
                        text = "「${realm.sealGlyph}」${realm.name} · ${cameraMode.label}",
                        color = GoldLight,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (isManualMode) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = JadePrimary.copy(alpha = 0.25f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, JadeLight),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "🎮 元神附体·点屏走位",
                        color = JadeLight,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Battlefield Interactive Hazard Labels
            state.hazards.forEach { hazard ->
                val (hxRaw, hyRaw) = worldToDp(hazard.x, hazard.y)
                val hx = (hxRaw - 26.dp).coerceIn(4.dp, w - 68.dp)
                val hy = (hyRaw - 8.dp).coerceIn(4.dp, h - 22.dp)
                Text(
                    text = "❖${hazard.label}",
                    color = GoldLight.copy(alpha = 0.82f),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.offset(x = hx, y = hy)
                )
            }

            // Persistent Law Domain Labels
            state.domainZones.forEach { zone ->
                val (zxRaw, zyRaw) = worldToDp(zone.x, zone.y)
                val zx = (zxRaw - 42.dp).coerceIn(4.dp, w - 92.dp)
                val zy = (zyRaw + 14.dp).coerceIn(4.dp, h - 22.dp)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = InkBlack.copy(alpha = 0.85f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, zone.element.color.copy(alpha = 0.8f)),
                    modifier = Modifier.offset(x = zx, y = zy)
                ) {
                    Text(
                        text = "☸ 灵域·${zone.skillName}",
                        color = GoldLight,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // Ancient Seal-Script Mantra Stamps
            state.sealEffects.forEach { seal ->
                val (sxRaw, syRaw) = worldToDp(seal.x, seal.y, 18f * perspectiveFactor)
                val sx = (sxRaw - 24.dp).coerceIn(6.dp, w - 68.dp)
                val sy = (syRaw - 22.dp).coerceIn(6.dp, h - 54.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(x = sx, y = sy)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(CinnabarTertiary.copy(alpha = 0.92f), InkBlack.copy(alpha = 0.94f))
                                )
                            )
                            .border(1.6.dp, GoldLight, RoundedCornerShape(6.dp))
                            .padding(2.5.dp)
                            .border(0.9.dp, CinnabarLight.copy(alpha = 0.9f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = seal.sealGlyph,
                            color = GoldLight,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = InkBlack.copy(alpha = 0.90f),
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, GoldLight.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = seal.skillName,
                            color = GoldLight,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                        )
                    }
                }
            }

            listOf(
                state.fighterBlue to JadeLight,
                state.fighterRed to CinnabarLight
            ).forEach { (fighter, color) ->
                val (xDp, yDp) = worldToDp(fighter.x, fighter.y, 0f)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = InkBlack.copy(alpha = 0.82f),
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, color.copy(alpha = 0.7f)),
                    modifier = Modifier.offset(x = (xDp - 38.dp).coerceIn(4.dp, w - 82.dp), y = (yDp + 10.dp).coerceIn(4.dp, h - 22.dp))
                ) {
                    Text(
                        text = fighter.currentIntent,
                        color = color,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // Floating Combat Damage / Skill Callout Badges
            state.floatingTexts.forEach { ft ->
                val (fxRaw, fyRaw) = worldToDp(ft.x, ft.y, 28f * perspectiveFactor)
                val fx = (fxRaw - 24.dp).coerceIn(6.dp, w - 68.dp)
                val fy = (fyRaw - 10.dp).coerceIn(6.dp, h - 24.dp)
                Text(
                    text = ft.text,
                    color = when {
                        ft.isSkill -> GoldLight
                        ft.isCrit -> CinnabarLight
                        else -> TextPrimary
                    },
                    fontSize = if (ft.isCrit || ft.isSkill) 11.sp else 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.offset(x = fx, y = fy)
                )
            }
        }
    }
}
