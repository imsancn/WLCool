package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkCardElevated
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight 3D Vector for real-time Chinese Collectible Figurine & Arena projection.
 */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z
}

/**
 * Camera transform parameters for 3D Figurine Turntable, Formation Stage, and 3D Arena.
 */
data class Camera3DState(
    val yawRad: Float = 0.25f,
    val pitchRad: Float = 0.22f,
    val zoom: Float = 1.0f,
    val fovDistance: Float = 4.6f
)

/**
 * Result of projecting a 3D point into 2D Compose Canvas space.
 * Depth (zCam): larger = farther away; smaller/negative = closer to camera.
 */
data class ProjectedPoint3D(
    val screenPos: Offset,
    val zCam: Float,
    val scale: Float
)

/**
 * Rotates a 3D vector by yaw (around Y axis) then pitch (around X axis).
 */
fun Vec3.rotateYawPitch(yawRad: Float, pitchRad: Float): Vec3 {
    val cy = cos(yawRad)
    val sy = sin(yawRad)
    val rx = x * cy + z * sy
    val rz1 = -x * sy + z * cy

    val cp = cos(pitchRad)
    val sp = sin(pitchRad)
    val ry = y * cp - rz1 * sp
    val rz = y * sp + rz1 * cp
    return Vec3(rx, ry, rz)
}

/**
 * Projects a world-space 3D coordinate onto Canvas space using a perspective pinhole camera.
 * World convention: +X right, +Y down (matching Canvas), +Z into screen (away from viewer).
 */
fun projectPoint3D(
    world: Vec3,
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float
): ProjectedPoint3D {
    val cam = world.rotateYawPitch(camera.yawRad, camera.pitchRad)
    val perspectiveDenom = (camera.fovDistance + cam.z).coerceAtLeast(1.1f)
    val scale = (camera.fovDistance / perspectiveDenom) * camera.zoom
    val sx = viewportCenter.x + cam.x * unitPixels * scale
    val sy = viewportCenter.y + cam.y * unitPixels * scale
    return ProjectedPoint3D(
        screenPos = Offset(sx, sy),
        zCam = cam.z,
        scale = scale
    )
}

/**
 * Mixes two Compose colors linearly.
 */
fun blendColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k
    )
}

/**
 * Draws a Chinese Collectible Figurine-grade 3D Impasto Sculpted Sphere / Ellipsoid
 * with 3-point lighting: warm golden key light, elemental translucent jade/gold rim light,
 * lacquer glaze specular dot, and deep ambient-occlusion ink core shadow.
 */
fun DrawScope.drawImpastoSphere3D(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    baseColor: Color,
    rimColor: Color,
    specularStrength: Float = 0.85f,
    metallicGoldTrim: Boolean = false,
    alpha: Float = 1f
) {
    if (radiusX <= 0.5f || radiusY <= 0.5f || alpha <= 0.01f) return
    val maxR = max(radiusX, radiusY)

    // Key light comes from upper-left-front; rim light kisses lower-right contour
    val highlightCenter = Offset(center.x - radiusX * 0.34f, center.y - radiusY * 0.36f)
    val brightTone = blendColor(baseColor, Color.White, 0.36f).copy(alpha = alpha)
    val midTone = baseColor.copy(alpha = alpha)
    val shadowTone = blendColor(baseColor, InkBlack, 0.68f).copy(alpha = alpha)
    val rimGlow = blendColor(rimColor, GoldLight, 0.35f).copy(alpha = alpha * 0.82f)

    // 1. Soft sculpted impasto body gradient
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to brightTone,
                0.42f to midTone,
                0.80f to shadowTone,
                1.0f to rimGlow
            ),
            center = highlightCenter,
            radius = maxR * 1.48f
        ),
        topLeft = Offset(center.x - radiusX, center.y - radiusY),
        size = Size(radiusX * 2f, radiusY * 2f)
    )

    // 2. Sculpted glaze rim highlight arc on back/bottom edge
    drawOval(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f * specularStrength * alpha),
                Color.Transparent,
                rimColor.copy(alpha = 0.52f * alpha)
            ),
            start = Offset(center.x - radiusX, center.y - radiusY),
            end = Offset(center.x + radiusX, center.y + radiusY)
        ),
        topLeft = Offset(center.x - radiusX, center.y - radiusY),
        size = Size(radiusX * 2f, radiusY * 2f),
        style = Stroke(width = (maxR * 0.09f).coerceIn(0.9f, 2.4f))
    )

    // 3. Crisp collectible resin / porcelain lacquer specular glint
    if (specularStrength > 0.15f && maxR > 3.5f) {
        val specW = radiusX * 0.42f
        val specH = radiusY * 0.28f
        val specPos = Offset(center.x - radiusX * 0.34f, center.y - radiusY * 0.36f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f * specularStrength * alpha),
                    GoldLight.copy(alpha = 0.20f * specularStrength * alpha),
                    Color.Transparent
                ),
                center = specPos,
                radius = max(specW, specH)
            ),
            topLeft = Offset(specPos.x - specW, specPos.y - specH),
            size = Size(specW * 2f, specH * 2f)
        )
    }

    // 4. Optional gilded filigree outline for armor/ornaments
    if (metallicGoldTrim) {
        drawOval(
            color = GoldLight.copy(alpha = 0.72f * alpha),
            topLeft = Offset(center.x - radiusX, center.y - radiusY),
            size = Size(radiusX * 2f, radiusY * 2f),
            style = Stroke(width = (maxR * 0.08f).coerceIn(0.8f, 2.0f))
        )
    }
}

/**
 * Draws a sculpted 3D tapered tube/horn/tail/wing strut connecting two projected 3D endpoints
 * with thick ink-core base, impasto pigment body, and specular ridge highlight.
 */
fun DrawScope.drawSculptedLimb3D(
    start: Offset,
    end: Offset,
    thickness: Float,
    baseColor: Color,
    highlightColor: Color,
    alpha: Float = 1f
) {
    if (thickness <= 0.4f || alpha <= 0.01f) return
    val shadowColor = blendColor(baseColor, InkBlack, 0.72f).copy(alpha = alpha)

    // Shadow under-pass
    drawLine(
        color = shadowColor,
        start = start + Offset(0f, thickness * 0.18f),
        end = end + Offset(0f, thickness * 0.18f),
        strokeWidth = thickness * 1.18f,
        cap = StrokeCap.Round
    )
    // Main sculptural pigment pass
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                baseColor.copy(alpha = alpha),
                blendColor(baseColor, highlightColor, 0.55f).copy(alpha = alpha)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = thickness,
        cap = StrokeCap.Round
    )
    // Crisp top impasto specular ridge
    drawLine(
        color = Color.White.copy(alpha = 0.52f * alpha),
        start = start - Offset(thickness * 0.14f, thickness * 0.16f),
        end = end - Offset(thickness * 0.10f, thickness * 0.12f),
        strokeWidth = (thickness * 0.28f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )
}

/**
 * Draws a sculpted 3D polygon facet (e.g., dragon wing membrane, phoenix feather fan, silk ribbon)
 * shaded with directional impasto gradient and golden edge filigree.
 */
fun DrawScope.drawSculptedFacet3D(
    points: List<Offset>,
    fillColor: Color,
    accentColor: Color,
    strokeGold: Boolean = true,
    alpha: Float = 0.92f
) {
    if (points.size < 3 || alpha <= 0.01f) return
    var minX = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var minY = Float.MAX_VALUE
    var maxY = Float.MIN_VALUE
    val path = Path().apply {
        points.forEachIndexed { idx, pt ->
            minX = min(minX, pt.x)
            maxX = max(maxX, pt.x)
            minY = min(minY, pt.y)
            maxY = max(maxY, pt.y)
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                blendColor(fillColor, Color.White, 0.24f).copy(alpha = alpha),
                fillColor.copy(alpha = alpha),
                blendColor(fillColor, accentColor, 0.35f).copy(alpha = alpha * 0.92f),
                blendColor(fillColor, InkBlack, 0.55f).copy(alpha = alpha)
            ),
            start = Offset(minX, minY),
            end = Offset(maxX, maxY)
        )
    )
    if (strokeGold) {
        drawPath(
            path = path,
            color = blendColor(accentColor, GoldLight, 0.55f).copy(alpha = 0.78f * alpha),
            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
        )
    }
}

/**
 * Draws a 3D Carved Rosewood & Jade Collectible Figurine Pedestal (紫檀描金玉雕手办底座)
 * beneath the spirit model, reacting smoothly to camera yaw/pitch/zoom.
 */
fun DrawScope.drawCarvedFigurinePedestal3D(
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float,
    accentColor: Color,
    phase: Float,
    baseY: Float = 0.72f,
    radius: Float = 0.76f,
    height: Float = 0.24f
) {
    val segments = 24
    val topPts = ArrayList<ProjectedPoint3D>(segments)
    val botPts = ArrayList<ProjectedPoint3D>(segments)

    for (i in 0 until segments) {
        val ang = (i.toFloat() / segments) * (2f * PI.toFloat())
        val wx = cos(ang) * radius
        val wz = sin(ang) * radius
        topPts.add(projectPoint3D(Vec3(wx, baseY, wz), camera, viewportCenter, unitPixels))
        botPts.add(projectPoint3D(Vec3(wx, baseY + height, wz), camera, viewportCenter, unitPixels))
    }

    val centerTop = projectPoint3D(Vec3(0f, baseY, 0f), camera, viewportCenter, unitPixels)
    val centerBot = projectPoint3D(Vec3(0f, baseY + height, 0f), camera, viewportCenter, unitPixels)

    // 1. Deep floor drop shadow beneath pedestal
    val shadowRx = radius * unitPixels * centerBot.scale * 1.18f
    val shadowRy = shadowRx * (0.28f + 0.24f * sin(camera.pitchRad).coerceAtLeast(0f))
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                InkBlack.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.20f),
                Color.Transparent
            ),
            center = centerBot.screenPos + Offset(0f, 3f),
            radius = shadowRx.coerceAtLeast(8f)
        ),
        topLeft = Offset(centerBot.screenPos.x - shadowRx, centerBot.screenPos.y - shadowRy + 3f),
        size = Size(shadowRx * 2f, shadowRy * 2f)
    )

    // 2. Pedestal cylindrical side wall (Mahogany & Dark Bronze lacquer shading)
    for (i in 0 until segments) {
        val next = (i + 1) % segments
        val avgZ = (topPts[i].zCam + topPts[next].zCam) * 0.5f
        // Draw only front-facing side quads (zCam <= centerTop.zCam + 0.08f)
        if (avgZ <= centerTop.zCam + 0.12f) {
            val quad = Path().apply {
                moveTo(topPts[i].screenPos.x, topPts[i].screenPos.y)
                lineTo(topPts[next].screenPos.x, topPts[next].screenPos.y)
                lineTo(botPts[next].screenPos.x, botPts[next].screenPos.y)
                lineTo(botPts[i].screenPos.x, botPts[i].screenPos.y)
                close()
            }
            val lightFactor = ((topPts[i].screenPos.x - centerTop.screenPos.x) / (shadowRx.coerceAtLeast(1f))).coerceIn(-1f, 1f)
            val wallShade = blendColor(
                Color(0xFF3E2218),
                Color(0xFF170D0A),
                (lightFactor * 0.5f + 0.5f)
            )
            drawPath(quad, color = wallShade)
            // Subtle gilded carving notch on every 3rd facet
            if (i % 3 == 0) {
                drawLine(
                    color = GoldSecondary.copy(alpha = 0.45f),
                    start = topPts[i].screenPos,
                    end = botPts[i].screenPos,
                    strokeWidth = 1.1f
                )
            }
        }
    }

    // Bottom gilded base trim
    val botRingPath = Path().apply {
        var started = false
        for (i in 0..segments) {
            val idx = i % segments
            if (botPts[idx].zCam <= centerBot.zCam + 0.10f) {
                if (!started) {
                    moveTo(botPts[idx].screenPos.x, botPts[idx].screenPos.y)
                    started = true
                } else {
                    lineTo(botPts[idx].screenPos.x, botPts[idx].screenPos.y)
                }
            } else {
                started = false
            }
        }
    }
    drawPath(botRingPath, color = GoldDark.copy(alpha = 0.85f), style = Stroke(width = 2.0f, cap = StrokeCap.Round))

    // 3. Top jade/lacquer turntable surface
    val topPath = Path().apply {
        topPts.forEachIndexed { idx, pt ->
            if (idx == 0) moveTo(pt.screenPos.x, pt.screenPos.y) else lineTo(pt.screenPos.x, pt.screenPos.y)
        }
        close()
    }
    drawPath(
        path = topPath,
        brush = Brush.radialGradient(
            colors = listOf(
                blendColor(InkCardElevated, accentColor, 0.30f),
                InkCard,
                InkBlack
            ),
            center = centerTop.screenPos,
            radius = (radius * unitPixels * centerTop.scale).coerceAtLeast(10f)
        )
    )
    // Carved gilded rim on pedestal top
    drawPath(
        path = topPath,
        color = GoldLight.copy(alpha = 0.86f),
        style = Stroke(width = 2.2f, join = StrokeJoin.Round)
    )

    // 4. Engraved rotating Bagua inner circle on pedestal deck
    val innerPath = Path().apply {
        for (i in 0 until segments) {
            val ang = (i.toFloat() / segments) * (2f * PI.toFloat()) + phase * 0.35f
            val pt = projectPoint3D(
                Vec3(cos(ang) * radius * 0.72f, baseY - 0.008f, sin(ang) * radius * 0.72f),
                camera,
                viewportCenter,
                unitPixels
            )
            if (i == 0) moveTo(pt.screenPos.x, pt.screenPos.y) else lineTo(pt.screenPos.x, pt.screenPos.y)
        }
        close()
    }
    drawPath(
        path = innerPath,
        color = accentColor.copy(alpha = 0.72f),
        style = Stroke(
            width = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 5f), phase * 18f)
        )
    )

    // 5. Soft contact occlusion shadow right under the hovering spirit figurine
    val contactR = radius * unitPixels * centerTop.scale * 0.48f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(InkBlack.copy(alpha = 0.78f), Color.Transparent),
            center = centerTop.screenPos,
            radius = contactR.coerceAtLeast(4f)
        ),
        topLeft = Offset(centerTop.screenPos.x - contactR, centerTop.screenPos.y - contactR * 0.34f),
        size = Size(contactR * 2f, contactR * 0.68f)
    )
}

/**
 * Draws a tilted 3D luminous rune ring split by Z-depth (`drawBackHalf = true` draws segments behind
 * the figurine `zCam > pivotZ`, and `drawBackHalf = false` draws segments in front `zCam <= pivotZ`),
 * producing authentic 3D depth occlusion wrapping around the spirit model!
 */
fun DrawScope.draw3DOccludedRing(
    centerWorld: Vec3,
    radius: Float,
    tiltXRad: Float,
    tiltZRad: Float,
    spinRad: Float,
    camera: Camera3DState,
    viewportCenter: Offset,
    unitPixels: Float,
    color: Color,
    strokeWidth: Float,
    drawBackHalf: Boolean,
    dashed: Boolean = true,
    pivotZCam: Float? = null
) {
    val pivotZ = pivotZCam ?: projectPoint3D(centerWorld, camera, viewportCenter, unitPixels).zCam
    val steps = 40
    val cxTilt = cos(tiltXRad)
    val sxTilt = sin(tiltXRad)
    val czTilt = cos(tiltZRad)
    val szTilt = sin(tiltZRad)

    val pts = Array(steps + 1) { i ->
        val a = (i.toFloat() / steps) * (2f * PI.toFloat()) + spinRad
        // Local circle in XZ plane
        val lx = cos(a) * radius
        val ly = 0f
        val lz = sin(a) * radius

        // Apply tiltX then tiltZ
        val y1 = ly * cxTilt - lz * sxTilt
        val z1 = ly * sxTilt + lz * cxTilt
        val x2 = lx * czTilt - y1 * szTilt
        val y2 = lx * szTilt + y1 * czTilt
        projectPoint3D(
            Vec3(centerWorld.x + x2, centerWorld.y + y2, centerWorld.z + z1),
            camera,
            viewportCenter,
            unitPixels
        )
    }

    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 6f), spinRad * 26f) else null
    val depthAlpha = if (drawBackHalf) 0.58f else 0.96f

    var segPath: Path? = null
    for (i in 0..steps) {
        val pt = pts[i]
        val isBack = pt.zCam > pivotZ
        val shouldInclude = if (drawBackHalf) isBack else !isBack
        if (shouldInclude) {
            if (segPath == null) {
                segPath = Path().apply { moveTo(pt.screenPos.x, pt.screenPos.y) }
            } else {
                segPath.lineTo(pt.screenPos.x, pt.screenPos.y)
            }
        } else {
            segPath?.let {
                drawPath(
                    path = it,
                    color = color.copy(alpha = color.alpha * depthAlpha),
                    style = Stroke(width = strokeWidth * (if (drawBackHalf) 0.85f else 1.15f), cap = StrokeCap.Round, pathEffect = effect)
                )
            }
            segPath = null
        }
    }
    segPath?.let {
        drawPath(
            path = it,
            color = color.copy(alpha = color.alpha * depthAlpha),
            style = Stroke(width = strokeWidth * (if (drawBackHalf) 0.85f else 1.15f), cap = StrokeCap.Round, pathEffect = effect)
        )
    }
}

/**
 * Interactive 3D Tilt-Parallax & Specular Foil Card Wrapper for Bestiary & MyCollection Cards.
 * Non-consumingly observes pointer position to smoothly tilt the card in 3D space via `graphicsLayer`
 * (`rotationX`, `rotationY`, `cameraDistance`) and sweeps an angle-reactive golden foil glare across it!
 */
@Composable
fun Card3DTiltParallaxContainer(
    modifier: Modifier = Modifier,
    accentColor: Color = GoldLight,
    maxTiltDegrees: Float = 7.5f,
    ambientPhase: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }
    var pointerNormX by remember { mutableFloatStateOf(0.5f) }
    var pointerNormY by remember { mutableFloatStateOf(0.5f) }
    var isPressed by remember { mutableStateOf(false) }

    val animTiltX by animateFloatAsState(
        targetValue = if (isPressed) targetTiltX else sin(ambientPhase) * 1.1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "card_tilt_x"
    )
    val animTiltY by animateFloatAsState(
        targetValue = if (isPressed) targetTiltY else cos(ambientPhase) * 1.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "card_tilt_y"
    )
    val animScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "card_press_scale"
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    isPressed = true
                    val w = size.width.coerceAtLeast(1).toFloat()
                    val h = size.height.coerceAtLeast(1).toFloat()
                    pointerNormX = (down.position.x / w).coerceIn(0f, 1f)
                    pointerNormY = (down.position.y / h).coerceIn(0f, 1f)
                    targetTiltY = (pointerNormX - 0.5f) * 2f * maxTiltDegrees
                    targetTiltX = -(pointerNormY - 0.5f) * 2f * maxTiltDegrees

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active != null) {
                            pointerNormX = (active.position.x / w).coerceIn(0f, 1f)
                            pointerNormY = (active.position.y / h).coerceIn(0f, 1f)
                            targetTiltY = (pointerNormX - 0.5f) * 2f * maxTiltDegrees
                            targetTiltX = -(pointerNormY - 0.5f) * 2f * maxTiltDegrees
                        } else {
                            break
                        }
                    }
                    isPressed = false
                    targetTiltX = 0f
                    targetTiltY = 0f
                }
            }
            .graphicsLayer {
                rotationX = animTiltX
                rotationY = animTiltY
                scaleX = animScale
                scaleY = animScale
                cameraDistance = 14f * density
            }
            .drawWithContent {
                drawContent()
                // Angle-reactive 3D Collectible Foil Specular Glare Overlay
                val sheenAlpha = if (isPressed) 0.24f else 0.08f
                val glareCenter = Offset(
                    x = size.width * (if (isPressed) pointerNormX else (0.5f + 0.30f * cos(ambientPhase))),
                    y = size.height * (if (isPressed) pointerNormY else (0.45f + 0.22f * sin(ambientPhase)))
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenAlpha * 0.85f),
                            accentColor.copy(alpha = sheenAlpha * 0.55f),
                            Color.Transparent
                        ),
                        center = glareCenter,
                        radius = size.maxDimension * 0.65f
                    )
                )
            },
        content = content
    )
}
