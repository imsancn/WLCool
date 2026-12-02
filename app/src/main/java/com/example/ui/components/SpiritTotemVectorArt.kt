package com.example.ui.components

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
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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


