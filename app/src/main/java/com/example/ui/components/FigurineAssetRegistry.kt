package com.example.ui.components

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.data.model.SpiritPet
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Resolves the bundled museum-grade dark-studio collectible figurine drawable
 * for the 5 flagship Divine Beasts (五大核心神兽).
 * Returns null for World Bosses or the other 13 spirits, which use the Multi-Layer Sculpted Jade Relief Engine.
 */
@DrawableRes
fun resolveDivineFigurineDrawable(spirit: SpiritPet): Int? {
    if (spirit.name.contains("凶神")) return null
    return when (spirit.id) {
        "yinglong" -> R.drawable.img_figurine_yinglong
        "zhuque" -> R.drawable.img_figurine_zhuque
        "baihu" -> R.drawable.img_figurine_baihu
        "xuanwu" -> R.drawable.img_figurine_xuanwu
        "kunpeng" -> R.drawable.img_figurine_kunpeng
        else -> null
    }
}

fun hasUltraHdFigurine(spirit: SpiritPet): Boolean = resolveDivineFigurineDrawable(spirit) != null

/**
 * Process-wide cache of downsampled Canvas token bitmaps for the 5 Divine Beasts.
 * Avoids main-thread decoding jank and prevents re-decoding on every tab switch.
 */
object DivineFigurineBitmapCache {
    @Volatile
    private var cached: Map<String, ImageBitmap>? = null

    fun peek(): Map<String, ImageBitmap>? = cached

    suspend fun load(resources: Resources): Map<String, ImageBitmap> {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            cached?.let { return@withContext it }
            val entries = listOf(
                "yinglong" to R.drawable.img_figurine_yinglong,
                "zhuque" to R.drawable.img_figurine_zhuque,
                "baihu" to R.drawable.img_figurine_baihu,
                "xuanwu" to R.drawable.img_figurine_xuanwu,
                "kunpeng" to R.drawable.img_figurine_kunpeng
            )
            val decoded = buildMap {
                for ((id, resId) in entries) {
                    val opts = BitmapFactory.Options().apply {
                        // Assets are 512x512 in drawable-nodpi; sample down to 256x256 for crisp Arena/Formation tokens (~1.3 MB total RAM).
                        inSampleSize = 2
                        inScaled = false
                    }
                    BitmapFactory.decodeResource(resources, resId, opts)?.let { bmp ->
                        put(id, bmp.asImageBitmap())
                    }
                }
            }
            if (decoded.isNotEmpty()) {
                cached = decoded
            }
            decoded
        }
    }
}

/**
 * Asynchronously loads and remembers the cached downsampled Divine Beast figurine ImageBitmaps
 * without blocking the main thread or re-decoding across tab switches.
 */
@Composable
fun rememberDivineFigurineBitmaps(): Map<String, ImageBitmap> {
    val context = LocalContext.current
    val resources = context.resources
    var bitmaps by remember { mutableStateOf(DivineFigurineBitmapCache.peek().orEmpty()) }

    LaunchedEffect(resources) {
        if (bitmaps.isEmpty()) {
            bitmaps = DivineFigurineBitmapCache.load(resources)
        }
    }
    return bitmaps
}

private val defaultMutatedColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            1.28f, 0.18f, 0.12f, 0f, 12f,
            0.08f, 0.72f, 0.20f, 0f, -4f,
            0.22f, 0.28f, 1.25f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val mutatedColorFilterCache: Map<String, ColorFilter> = mapOf(
    // 玄渊魔翼应龙: Emerald jade -> Abyssal crimson-violet shadow flame dragon
    "yinglong" to ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.35f, 0.20f, 0.10f, 0f, 18f,
                0.08f, 0.52f, 0.25f, 0f, -8f,
                0.28f, 0.35f, 1.30f, 0f, 16f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    ),
    // 幽冥苍炎朱雀: Crimson flames -> Glacial sapphire-cyan spectral frost phoenix
    "zhuque" to ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.36f, 0.18f, 0.45f, 0f, 0f,
                0.68f, 0.92f, 0.30f, 0f, 14f,
                1.28f, 0.48f, 0.95f, 0f, 26f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    ),
    // 紫电天煞白虎: White porcelain -> Royal violet-thunder & obsidian silver
    "baihu" to ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.08f, 0.05f, 0.30f, 0f, 10f,
                0.05f, 0.72f, 0.15f, 0f, -6f,
                0.35f, 0.20f, 1.42f, 0f, 22f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    ),
    // 幽罗冥蛇玄武: Deep teal jade -> Blood-gold & mystic amethyst nether tortoise
    "xuanwu" to ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.42f, 0.28f, 0.12f, 0f, 14f,
                0.10f, 0.68f, 0.22f, 0f, -4f,
                0.26f, 0.42f, 1.24f, 0f, 16f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    ),
    // 金翅裂空大鹏: Azure roc -> Blazing 24K imperial solar-gold roc
    "kunpeng" to ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.38f, 0.45f, 0.15f, 0f, 24f,
                0.35f, 1.05f, 0.12f, 0f, 12f,
                0.08f, 0.12f, 0.52f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
)

/**
 * Cached optical material re-grading ColorMatrix for each Divine Beast's Ascended Mutated Form (异化法相).
 * Zero allocations per frame.
 */
fun mutatedFigurineColorFilter(spiritId: String): ColorFilter {
    return mutatedColorFilterCache[spiritId] ?: defaultMutatedColorFilter
}

private val CLIP_SCRATCH_PATH = ThreadLocalScratch { Path() }

/**
 * Hardware-accelerated 3D Museum Studio Figurine Showcase Composable for the 5 flagship Divine Beasts.
 * Reads animated transform & spotlight state strictly inside [graphicsLayer] and [drawWithContent]
 * so continuous 60fps showcase motion causes 0 recompositions.
 */
@Composable
fun StudioMuseumFigurineComposable(
    @DrawableRes drawableRes: Int,
    spirit: SpiritPet,
    isMutated: Boolean,
    tiltYawProvider: () -> Float,
    tiltPitchProvider: () -> Float,
    zoomScaleProvider: () -> Float,
    hoverOffsetYProvider: () -> Float,
    spotlightPhaseProvider: () -> Float,
    spotlightEnabled: Boolean,
    modifier: Modifier = Modifier,
    isCompactPortrait: Boolean = false
) {
    val accentColor = if (isMutated) CinnabarLight else spirit.element.color
    val colorFilter = remember(spirit.id, isMutated) {
        if (isMutated) mutatedFigurineColorFilter(spirit.id) else null
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val tiltYawDeg = tiltYawProvider()
                val tiltPitchDeg = tiltPitchProvider()
                val zoomScale = zoomScaleProvider()
                val hoverOffsetYPx = hoverOffsetYProvider()
                rotationY = tiltYawDeg
                rotationX = tiltPitchDeg
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = -tiltYawDeg * (if (isCompactPortrait) 0.12f else 0.45f)
                translationY = hoverOffsetYPx + tiltPitchDeg * (if (isCompactPortrait) 0.10f else 0.35f)
                cameraDistance = 12f * density
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()

                // 1. Dynamic Museum Studio Spotlight Rim-Light Sweep (动态棚拍追光)
                if (spotlightEnabled) {
                    val tiltYawDeg = tiltYawProvider()
                    val tiltPitchDeg = tiltPitchProvider()
                    val spotlightPhase = spotlightPhaseProvider()
                    val normYaw = (tiltYawDeg / 26f).coerceIn(-1f, 1f)
                    val normPitch = (tiltPitchDeg / 18f).coerceIn(-1f, 1f)
                    val sweepX = size.width * (0.5f + normYaw * 0.36f + cos(spotlightPhase) * 0.16f)
                    val sweepY = size.height * (0.34f - normPitch * 0.24f + sin(spotlightPhase * 0.8f) * 0.08f)

                    // Warm key spotlight sheen kissing the resin/jade surface
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isCompactPortrait) 0.18f else 0.24f),
                                GoldLight.copy(alpha = if (isCompactPortrait) 0.10f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(sweepX, sweepY),
                            radius = size.maxDimension * 0.56f
                        ),
                        blendMode = BlendMode.Screen
                    )

                    // Elemental back-rim studio bounce light on opposite lower edge
                    val rimX = size.width * (0.5f - normYaw * 0.32f)
                    val rimY = size.height * 0.72f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isCompactPortrait) 0.22f else 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(rimX, rimY),
                            radius = size.maxDimension * 0.52f
                        ),
                        blendMode = BlendMode.Screen
                    )
                }

                // 2. Seamless Studio Radial Feather Mask (for Hero stage only; portraits clip cleanly to rounded frame)
                if (!isCompactPortrait) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black,
                                0.66f to Color.Black,
                                0.86f to Color.Black.copy(alpha = 0.72f),
                                0.97f to Color.Transparent,
                                1.0f to Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.50f),
                            radius = size.minDimension * 0.52f
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "${spirit.name} 典藏手办",
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Value-parameter overload of [StudioMuseumFigurineComposable] retained for direct callers.
 */
@Composable
fun StudioMuseumFigurineComposable(
    @DrawableRes drawableRes: Int,
    spirit: SpiritPet,
    isMutated: Boolean,
    tiltYawDeg: Float,
    tiltPitchDeg: Float,
    zoomScale: Float,
    hoverOffsetYPx: Float,
    spotlightPhase: Float,
    spotlightEnabled: Boolean,
    modifier: Modifier = Modifier,
    isCompactPortrait: Boolean = false
) {
    StudioMuseumFigurineComposable(
        drawableRes = drawableRes,
        spirit = spirit,
        isMutated = isMutated,
        tiltYawProvider = { tiltYawDeg },
        tiltPitchProvider = { tiltPitchDeg },
        zoomScaleProvider = { zoomScale },
        hoverOffsetYProvider = { hoverOffsetYPx },
        spotlightPhaseProvider = { spotlightPhase },
        spotlightEnabled = spotlightEnabled,
        modifier = modifier,
        isCompactPortrait = isCompactPortrait
    )
}

/**
 * Draws an ultra-HD Divine Beast collectible figurine inside a pure Compose DrawScope Canvas
 * (used in Taixu 3D Arena, Formation 3D Lotus Stage, and fallback Canvas calls)
 * as a sculpted obsidian-and-gold luxury figurine medallion with live studio rim lighting!
 */
fun DrawScope.drawStudioFigurineBitmapInCanvas(
    bitmap: ImageBitmap,
    spirit: SpiritPet,
    center: Offset,
    radiusPx: Float,
    animPhase: Float,
    isMutated: Boolean,
    yawHintRad: Float = 0f,
    showMedallionRim: Boolean = true
) {
    val safeR = radiusPx.coerceAtLeast(6f)
    val accent = if (isMutated) CinnabarLight else spirit.element.color
    val colorFilter = if (isMutated) mutatedFigurineColorFilter(spirit.id) else null

    // 1. Soft Studio Aura Halo behind the sculpted figurine
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = 0.42f),
                GoldLight.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = center,
            radius = safeR * 1.42f
        ),
        radius = safeR * 1.42f,
        center = center
    )

    // 2. Extruded 3D Bronze-Gold Medallion Rim Shadow (gives sculptural physical thickness!)
    if (showMedallionRim) {
        val extrudeX = (-sin(yawHintRad) * safeR * 0.12f).coerceIn(-5f, 5f)
        drawCircle(
            color = InkBlack.copy(alpha = 0.85f),
            radius = safeR * 1.06f,
            center = center + Offset(extrudeX, safeR * 0.10f)
        )
        drawCircle(
            color = GoldDark.copy(alpha = 0.88f),
            radius = safeR * 1.04f,
            center = center + Offset(extrudeX * 0.6f, safeR * 0.05f)
        )
    }

    // 3. Circular-Clipped Ultra-HD Studio Figurine Bitmap (reusing ThreadLocalScratch path)
    val clipCircle = CLIP_SCRATCH_PATH.obtain().apply {
        rewind()
        addOval(Rect(center = center, radius = safeR))
    }
    clipPath(clipCircle) {
        drawCircle(color = Color(0xFF040406), radius = safeR, center = center)

        // Slight scale-in (1.08x) so the figurine fills the cameo cleanly without excess dark margin
        val drawR = safeR * 1.08f
        val dstLeft = (center.x - drawR).roundToInt()
        val dstTop = (center.y - drawR).roundToInt()
        val dstW = (drawR * 2f).roundToInt().coerceAtLeast(2)
        val dstH = (drawR * 2f).roundToInt().coerceAtLeast(2)

        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(dstLeft, dstTop),
            dstSize = IntSize(dstW, dstH),
            colorFilter = colorFilter
        )

        // Subtle inner edge vignette so the figurine melts into the gold bezel
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.74f to Color.Transparent,
                    1.0f to InkBlack.copy(alpha = 0.65f)
                ),
                center = center,
                radius = safeR
            ),
            radius = safeR,
            center = center
        )

        // Live Studio Spotlight Specular Glint
        val spotPos = Offset(
            x = center.x + cos(animPhase * 0.8f + yawHintRad) * safeR * 0.34f,
            y = center.y - safeR * 0.36f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                center = spotPos,
                radius = safeR * 0.58f
            ),
            radius = safeR * 0.58f,
            center = spotPos,
            blendMode = BlendMode.Screen
        )
    }

    // 4. Crisp 24K Gilded Bezel Ring
    if (showMedallionRim) {
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    GoldLight,
                    accent.copy(alpha = 0.85f),
                    GoldDark,
                    GoldLight
                ),
                start = Offset(center.x - safeR, center.y - safeR),
                end = Offset(center.x + safeR, center.y + safeR)
            ),
            radius = safeR,
            center = center,
            style = Stroke(width = (safeR * 0.085f).coerceIn(1.4f, 3.0f))
        )
    }
}
