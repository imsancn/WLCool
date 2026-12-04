package com.example.ui.components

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
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkCardElevated
import com.example.ui.theme.InkSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 3 Camera Viewport Modes for the Taixu Arena Sandbox (太虚演武3D沙盘视角).
 */
enum class ArenaCameraMode(val label: String) {
    PERSPECTIVE_3D("3D透视"),
    ISOMETRIC_25D("2.5D斜轴"),
    TOP_DOWN_TACTICAL("俯视战术")
}

/**
 * Projected screen coordinate + perspective depth scale for any logical (0..1000, 0..620, zHeight) Arena point.
 */
data class ArenaScreenPoint(
    val pos: Offset,
    val depthScale: Float
)

/**
 * Projects a logical Arena coordinate (x in 0..1000, y in 0..620, altitudeZ >= 0 upward)
 * into Compose Canvas screen coordinates using smooth perspective foreshortening!
 *
 * `perspectiveFactor`: 0f = flat top-down, 0.55f = 2.5D oblique, 1.0f = dramatic 3D perspective.
 */
fun arenaWorldToScreen(
    worldX: Float,
    worldY: Float,
    altitudeZ: Float = 0f,
    canvasSize: Size,
    perspectiveFactor: Float,
    shakeOffset: Offset = Offset.Zero
): ArenaScreenPoint {
    val u = (worldX / 1000f).coerceIn(-0.2f, 1.2f)
    val v = (worldY / 620f).coerceIn(-0.2f, 1.2f)

    // Foreshortening trapezoid: top edge (v=0) narrows inward, bottom edge (v=1) widens toward viewer
    val topWidthRatio = 1f - 0.28f * perspectiveFactor
    val botWidthRatio = 1f + 0.04f * perspectiveFactor
    val rowWidthRatio = topWidthRatio + (botWidthRatio - topWidthRatio) * v

    val topMarginY = canvasSize.height * (0.14f * perspectiveFactor)
    val botMarginY = canvasSize.height * (0.07f * perspectiveFactor)
    val usableHeight = canvasSize.height - topMarginY - botMarginY

    // Slight non-linear depth compression toward horizon for genuine perspective feel
    val curvedV = if (perspectiveFactor > 0.01f) {
        val k = 0.22f * perspectiveFactor
        (v * (1f - k) + v * v * k)
    } else v

    val centerX = canvasSize.width * 0.5f
    val halfRowW = (canvasSize.width * 0.5f) * rowWidthRatio
    val sx = centerX + (u - 0.5f) * 2f * halfRowW
    val depthScale = 0.74f + 0.36f * v * perspectiveFactor + (1f - perspectiveFactor) * 0.26f
    val sy = topMarginY + curvedV * usableHeight - altitudeZ * depthScale * (0.55f + 0.45f * perspectiveFactor)

    return ArenaScreenPoint(
        pos = Offset(sx + shakeOffset.x, sy + shakeOffset.y),
        depthScale = depthScale
    )
}

/**
 * Exact inverse projection (`screenToWorld3D`) so player taps on the 3D trapezoid Arena floor
 * map accurately back into (0..1000, 0..620) logical combat coordinates!
 */
fun arenaScreenToWorld(
    screenPos: Offset,
    canvasSize: Size,
    perspectiveFactor: Float
): Offset {
    if (canvasSize.width <= 1f || canvasSize.height <= 1f) return Offset(500f, 310f)
    val topMarginY = canvasSize.height * (0.14f * perspectiveFactor)
    val botMarginY = canvasSize.height * (0.07f * perspectiveFactor)
    val usableHeight = (canvasSize.height - topMarginY - botMarginY).coerceAtLeast(1f)
    val curvedV = ((screenPos.y - topMarginY) / usableHeight).coerceIn(0f, 1f)

    // Invert curvedV = v*(1-k) + v^2*k
    val k = 0.22f * perspectiveFactor
    val v = if (k > 0.001f) {
        val disc = (1f - k) * (1f - k) + 4f * k * curvedV
        ((-(1f - k) + kotlin.math.sqrt(disc.coerceAtLeast(0f))) / (2f * k)).coerceIn(0f, 1f)
    } else curvedV

    val topWidthRatio = 1f - 0.28f * perspectiveFactor
    val botWidthRatio = 1f + 0.04f * perspectiveFactor
    val rowWidthRatio = (topWidthRatio + (botWidthRatio - topWidthRatio) * v).coerceAtLeast(0.2f)
    val halfRowW = (canvasSize.width * 0.5f) * rowWidthRatio
    val u = (((screenPos.x - canvasSize.width * 0.5f) / (2f * halfRowW)) + 0.5f).coerceIn(0f, 1f)

    return Offset(u * 1000f, v * 620f)
}

private val ARENA_FLOOR_SCRATCH_PATH = ThreadLocalScratch { Path() }
private val ARENA_PILLAR_SCRATCH_PATH = ThreadLocalScratch { Path() }

/**
 * Draws the 3D Perspective Floating Jade/Obsidian Arena Slab, Extruded Cliff Rim,
 * Perspective Bagua Grid & Tilted Central Compass!
 */
fun DrawScope.drawArena3DStageFloor(
    realmColor: Color,
    secondaryRealmColor: Color,
    perspectiveFactor: Float,
    animPhase: Float,
    shakeOffset: Offset
) {
    val scratchPath = ARENA_FLOOR_SCRATCH_PATH.obtain()
    val tl = arenaWorldToScreen(0f, 0f, 0f, size, perspectiveFactor, shakeOffset).pos
    val tr = arenaWorldToScreen(1000f, 0f, 0f, size, perspectiveFactor, shakeOffset).pos
    val br = arenaWorldToScreen(1000f, 620f, 0f, size, perspectiveFactor, shakeOffset).pos
    val bl = arenaWorldToScreen(0f, 620f, 0f, size, perspectiveFactor, shakeOffset).pos
    val center = arenaWorldToScreen(500f, 310f, 0f, size, perspectiveFactor, shakeOffset).pos

    // 1. Deep Cosmic Void Sky behind the floating 3D arena slab
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                blendColor(InkBlack, realmColor, 0.22f),
                InkBlack,
                blendColor(InkBlack, secondaryRealmColor, 0.14f)
            )
        ),
        size = size
    )

    // Distant floating mountain silhouettes above horizon when in 3D/2.5D mode
    if (perspectiveFactor > 0.15f) {
        val horizonY = tl.y + 8f
        scratchPath.apply {
            rewind()
            moveTo(0f, horizonY)
            lineTo(size.width * 0.14f, horizonY - 22f * perspectiveFactor)
            lineTo(size.width * 0.28f, horizonY - 6f * perspectiveFactor)
            lineTo(size.width * 0.48f, horizonY - 28f * perspectiveFactor)
            lineTo(size.width * 0.68f, horizonY - 10f * perspectiveFactor)
            lineTo(size.width * 0.84f, horizonY - 24f * perspectiveFactor)
            lineTo(size.width, horizonY)
            close()
        }
        drawPath(
            path = scratchPath,
            brush = Brush.verticalGradient(
                colors = listOf(realmColor.copy(alpha = 0.24f), InkBlack.copy(alpha = 0.9f)),
                startY = horizonY - 28f,
                endY = horizonY
            )
        )
    }

    // 2. Extruded 3D Stone/Jade Slab Thickness at front edge (悬空演武石台厚边)
    val slabThickness = 15f * perspectiveFactor
    if (slabThickness > 1f) {
        scratchPath.apply {
            rewind()
            moveTo(bl.x, bl.y)
            lineTo(br.x, br.y)
            lineTo(br.x, br.y + slabThickness)
            lineTo(bl.x, bl.y + slabThickness)
            close()
        }
        drawPath(
            path = scratchPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    blendColor(InkCardElevated, GoldDark, 0.35f),
                    InkBlack
                ),
                startY = bl.y,
                endY = bl.y + slabThickness
            )
        )
        drawLine(
            color = GoldDark.copy(alpha = 0.72f),
            start = Offset(bl.x, bl.y + slabThickness),
            end = Offset(br.x, br.y + slabThickness),
            strokeWidth = 1.6f
        )
    }

    // 3. Perspective Arena Deck Surface
    scratchPath.apply {
        rewind()
        moveTo(tl.x, tl.y)
        lineTo(tr.x, tr.y)
        lineTo(br.x, br.y)
        lineTo(bl.x, bl.y)
        close()
    }
    drawPath(
        path = scratchPath,
        brush = Brush.radialGradient(
            colors = listOf(
                realmColor.copy(alpha = 0.25f),
                secondaryRealmColor.copy(alpha = 0.12f),
                InkSurface.copy(alpha = 0.94f),
                InkBlack
            ),
            center = center,
            radius = size.maxDimension * 0.62f
        )
    )
    drawPath(
        path = scratchPath,
        brush = Brush.linearGradient(
            colors = listOf(GoldLight.copy(alpha = 0.75f), realmColor.copy(alpha = 0.65f), GoldDark.copy(alpha = 0.85f))
        ),
        style = Stroke(width = 2.0f, join = StrokeJoin.Round)
    )

    // 4. Perspective Converging Bagua Coordinate Grid
    for (i in 1..9) {
        val wx = i * 100f
        val pTop = arenaWorldToScreen(wx, 0f, 0f, size, perspectiveFactor, shakeOffset).pos
        val pBot = arenaWorldToScreen(wx, 620f, 0f, size, perspectiveFactor, shakeOffset).pos
        drawLine(
            color = InkBorder.copy(alpha = 0.30f),
            start = pTop,
            end = pBot,
            strokeWidth = 0.9f
        )
    }
    for (j in 1..5) {
        val wy = j * (620f / 6f)
        val pLeft = arenaWorldToScreen(0f, wy, 0f, size, perspectiveFactor, shakeOffset).pos
        val pRight = arenaWorldToScreen(1000f, wy, 0f, size, perspectiveFactor, shakeOffset).pos
        drawLine(
            color = InkBorder.copy(alpha = 0.30f),
            start = pLeft,
            end = pRight,
            strokeWidth = 0.9f
        )
    }

    // 5. Perspective Projected Central Celestial Bagua Compass
    fun drawFloorCircle(worldRadius: Float, color: Color, strokeWidth: Float, dashed: Boolean = false, spin: Float = 0f) {
        val steps = 36
        scratchPath.rewind()
        for (s in 0..steps) {
            val a = (s.toFloat() / steps) * (2f * PI.toFloat()) + spin
            val pt = arenaWorldToScreen(
                500f + cos(a) * worldRadius,
                310f + sin(a) * worldRadius,
                0f,
                size,
                perspectiveFactor,
                shakeOffset
            ).pos
            if (s == 0) scratchPath.moveTo(pt.x, pt.y) else scratchPath.lineTo(pt.x, pt.y)
        }
        scratchPath.close()
        drawPath(
            path = scratchPath,
            color = color,
            style = Stroke(
                width = strokeWidth,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 7f), spin * 22f) else null
            )
        )
    }

    drawFloorCircle(225f, realmColor.copy(alpha = 0.30f), 1.8f, dashed = false)
    drawFloorCircle(206f, GoldLight.copy(alpha = 0.28f), 1.3f, dashed = true, spin = animPhase * 0.25f)
    drawFloorCircle(128f, GoldSecondary.copy(alpha = 0.24f), 1.4f, dashed = true, spin = -animPhase * 0.35f)

    // 8 Trigram Spokes projected in perspective
    for (t in 0 until 8) {
        val a = (t * 45.0) * (PI / 180.0) + animPhase * 0.08
        val pIn = arenaWorldToScreen(500f + cos(a).toFloat() * 128f, 310f + sin(a).toFloat() * 128f, 0f, size, perspectiveFactor, shakeOffset).pos
        val pOut = arenaWorldToScreen(500f + cos(a).toFloat() * 225f, 310f + sin(a).toFloat() * 225f, 0f, size, perspectiveFactor, shakeOffset).pos
        drawLine(color = GoldLight.copy(alpha = 0.16f), start = pIn, end = pOut, strokeWidth = 1.2f)
    }
}

/**
 * Draws a 3D Extruded Octagonal Dragon-Carved Jade Pillar (3D山海盘龙古玉柱) with ground shadow,
 * shaded vertical faces, and luminous top jade cap.
 */
fun DrawScope.drawArena3DPillar(
    worldX: Float,
    worldY: Float,
    worldRadius: Float,
    realmColor: Color,
    perspectiveFactor: Float,
    shakeOffset: Offset
) {
    val scratchPath = ARENA_PILLAR_SCRATCH_PATH.obtain()
    val pillarHeight = 36f * (0.25f + 0.75f * perspectiveFactor)
    val baseProj = arenaWorldToScreen(worldX, worldY, 0f, size, perspectiveFactor, shakeOffset)
    val topProj = arenaWorldToScreen(worldX, worldY, pillarHeight, size, perspectiveFactor, shakeOffset)
    val radX = worldRadius * (size.width / 1000f) * baseProj.depthScale
    val radY = radX * (1f - 0.42f * perspectiveFactor)

    // Directional Ground Cast Shadow
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(InkBlack.copy(alpha = 0.76f), Color.Transparent),
            center = baseProj.pos + Offset(radX * 0.35f, radY * 0.25f),
            radius = radX * 1.55f
        ),
        topLeft = Offset(baseProj.pos.x - radX * 1.1f, baseProj.pos.y - radY * 0.8f),
        size = Size(radX * 2.5f, radY * 2.1f)
    )

    // Extruded Vertical Shaft
    if (pillarHeight > 4f) {
        scratchPath.apply {
            rewind()
            moveTo(topProj.pos.x - radX, topProj.pos.y)
            lineTo(topProj.pos.x + radX, topProj.pos.y)
            lineTo(baseProj.pos.x + radX, baseProj.pos.y)
            lineTo(baseProj.pos.x - radX, baseProj.pos.y)
            close()
        }
        drawPath(
            path = scratchPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    blendColor(InkCardElevated, GoldSecondary, 0.28f),
                    InkCard,
                    InkBlack
                ),
                startX = baseProj.pos.x - radX,
                endX = baseProj.pos.x + radX
            )
        )
        drawLine(GoldLight.copy(alpha = 0.55f), Offset(topProj.pos.x - radX, topProj.pos.y), Offset(baseProj.pos.x - radX, baseProj.pos.y), 1.4f)
        drawLine(GoldDark.copy(alpha = 0.55f), Offset(topProj.pos.x + radX, topProj.pos.y), Offset(baseProj.pos.x + radX, baseProj.pos.y), 1.4f)
    }

    // Carved Octagonal Cap at Pillar Top
    scratchPath.apply {
        rewind()
        for (i in 0 until 8) {
            val a = (i * 45.0 + 22.5) * (PI / 180.0)
            val px = topProj.pos.x + cos(a).toFloat() * radX
            val py = topProj.pos.y + sin(a).toFloat() * radY
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(
        path = scratchPath,
        brush = Brush.radialGradient(
            colors = listOf(blendColor(InkCardElevated, realmColor, 0.35f), InkBlack),
            center = topProj.pos,
            radius = radX.coerceAtLeast(4f)
        )
    )
    drawPath(scratchPath, color = GoldLight.copy(alpha = 0.85f), style = Stroke(width = 2.0f, join = StrokeJoin.Round))
    drawCircle(color = GoldLight.copy(alpha = 0.78f), radius = radX * 0.24f, center = topProj.pos)
}
