package io.github.tejesh_zephaniah.folio.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.tejesh_zephaniah.folio.data.model.Book
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Production winter timers: 12h -> frost, 1 day -> snow starts accumulating, 4 days -> full snow.
private const val FROST_START_MS = 12L * 60L * 60L * 1000L
private const val SNOW_START_MS = 24L * 60L * 60L * 1000L
private const val SNOW_FULL_MS = 4L * 24L * 60L * 60L * 1000L

internal enum class BookWinterKind {
    WARM,
    GIFT,
    FROST,
    SNOW
}

internal data class BookWinterState(
    val kind: BookWinterKind,
    val intensity: Float
)

internal fun computeBookWinterState(
    book: Book,
    isNew: Boolean,
    nowMs: Long = System.currentTimeMillis()
): BookWinterState {
    if (isNew) return BookWinterState(BookWinterKind.GIFT, 1f)
    val lastTouch = when {
        book.lastReadAt > 0L -> book.lastReadAt
        book.addedAt > 0L -> book.addedAt
        else -> nowMs
    }
    val idleMs = (nowMs - lastTouch).coerceAtLeast(0L)
    if (idleMs < FROST_START_MS) return BookWinterState(BookWinterKind.WARM, 0f)
    return if (idleMs < SNOW_START_MS) {
        val span = (SNOW_START_MS - FROST_START_MS).coerceAtLeast(1L).toFloat()
        val frost = ((idleMs - FROST_START_MS).toFloat() / span).coerceIn(0.45f, 1f)
        BookWinterState(BookWinterKind.FROST, frost)
    } else {
        val span = (SNOW_FULL_MS - SNOW_START_MS).coerceAtLeast(1L).toFloat()
        val snow = ((idleMs - SNOW_START_MS).toFloat() / span).coerceIn(0.28f, 1f)
        BookWinterState(BookWinterKind.SNOW, snow)
    }
}

private class SnowflakeParticle(
    var x: Float,
    var y: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val driftAmp: Float,
    val phase: Float,
    val alpha: Float
)

internal class SnowPuff(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radiusDp: Float = 1.8f,
    var life: Float = 0f
)

/**
 * Ambient animated Christmas backdrop layer:
 * - Swaying snow-laden evergreen pine trees along the winter ridges
 * - Ornate brushed-brass bell & crimson satin bow nestled below status bar
 * - 36 clearly visible soft-bokeh snowflakes drifting steadily through the sky
 */
@Composable
internal fun ChristmasAmbientBackground(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val snowflakes = remember {
        val rnd = Random(2026)
        List(36) { idx ->
            val close = idx >= 22
            SnowflakeParticle(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                radiusDp = if (close) 2.1f + rnd.nextFloat() * 1.4f else 1.3f + rnd.nextFloat() * 0.9f,
                speedFactor = if (close) 0.036f + rnd.nextFloat() * 0.034f else 0.020f + rnd.nextFloat() * 0.020f,
                driftAmp = 0.012f + rnd.nextFloat() * 0.018f,
                phase = rnd.nextFloat() * (2.0 * PI).toFloat(),
                alpha = if (close) 0.42f + rnd.nextFloat() * 0.34f else 0.24f + rnd.nextFloat() * 0.24f
            )
        }
    }
    var frameTick by remember { mutableLongStateOf(0L) }
    var swayPhase by remember { mutableLongStateOf(0L) } // stored via frameTick ms

    LaunchedEffect(visible) {
        var lastMs = System.currentTimeMillis()
        while (true) {
            delay(40L) // ~25fps: silky gentle snow & sway without 120Hz backdrop re-blur churn
            val nowMs = System.currentTimeMillis()
            val dt = ((nowMs - lastMs) / 1000f).coerceIn(0f, 0.08f)
            lastMs = nowMs
            for (flake in snowflakes) {
                flake.y += flake.speedFactor * dt
                if (flake.y > 1.03f) {
                    flake.y = -0.03f
                    flake.x = (flake.x + 0.31f + flake.phase * 0.05f) % 1f
                }
            }
            swayPhase = nowMs
            frameTick = nowMs
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val twoPi = (2.0 * PI).toFloat()

                // Bake 1 soft bokeh snowflake sprite once
                val flakeBmp = bakeToBitmap(48, 48, this) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.White,
                            0.5f to Color(0xFFD8F0FF).copy(alpha = 0.55f),
                            1f to Color.Transparent,
                            center = Offset(24f, 24f),
                            radius = 24f
                        ),
                        radius = 24f,
                        center = Offset(24f, 24f)
                    )
                }

                // Bake the 4 pine trees once so 0 Path/Brush allocations occur per frame
                data class BakedTree(
                    val bmp: ImageBitmap,
                    val left: Int,
                    val top: Int,
                    val wPx: Int,
                    val hPx: Int,
                    val pivot: Offset,
                    val swayMul: Float
                )

                fun bakeTree(
                    cxFrac: Float,
                    baseYFrac: Float,
                    hFrac: Float,
                    core: Color,
                    tip: Color,
                    snowA: Float,
                    swayMul: Float
                ): BakedTree {
                    val treeH = (h * hFrac).coerceAtLeast(16f)
                    val treeW = (treeH * 0.72f).coerceAtLeast(16f)
                    val bw = treeW.roundToInt()
                    val bh = (treeH * 1.06f).roundToInt()
                    val bmp = bakeToBitmap(bw, bh, this) {
                        drawSculptedPineTree(
                            baseCenter = Offset(bw * 0.5f, bh * 0.96f),
                            height = treeH,
                            swayDegrees = 0f,
                            coreColor = core,
                            tipColor = tip,
                            snowAlpha = snowA
                        )
                    }
                    val cx = w * cxFrac
                    val by = h * baseYFrac
                    return BakedTree(
                        bmp = bmp,
                        left = (cx - bw * 0.5f).roundToInt(),
                        top = (by - bh * 0.96f).roundToInt(),
                        wPx = bw,
                        hPx = bh,
                        pivot = Offset(cx, by),
                        swayMul = swayMul
                    )
                }

                val trees = listOf(
                    bakeTree(0.09f, 0.895f, 0.165f, Color(0xFF0E2922), Color(0xFF214A3E), 0.86f, 1f),
                    bakeTree(0.21f, 0.91f, 0.11f, Color(0xFF13332A), Color(0xFF2A5849), 0.90f, 0.72f),
                    bakeTree(0.89f, 0.90f, 0.175f, Color(0xFF0D251F), Color(0xFF1F473B), 0.88f, -0.85f),
                    bakeTree(0.78f, 0.912f, 0.105f, Color(0xFF123028), Color(0xFF254E41), 0.82f, 0.65f)
                )

                // Bake static bell branches/bow + swinging brass bell dome separately
                val bellAnchor = Offset(w * 0.49f, 52.dp.toPx())
                val bellBoxW = (64.dp.toPx()).roundToInt().coerceAtLeast(32)
                val bellBoxH = (52.dp.toPx()).roundToInt().coerceAtLeast(32)
                val bellOrigin = Offset(bellBoxW * 0.5f, 14.dp.toPx())
                val bellStaticBmp = bakeToBitmap(bellBoxW, bellBoxH, this) {
                    drawOrnateBellBranchesAndBow(anchor = bellOrigin)
                }
                val bellDomeBmp = bakeToBitmap(bellBoxW, bellBoxH, this) {
                    drawOrnateBellDome(anchor = bellOrigin)
                }
                val bellLeft = (bellAnchor.x - bellOrigin.x).roundToInt()
                val bellTop = (bellAnchor.y - bellOrigin.y).roundToInt()

                onDrawBehind {
                    val nowMs = frameTick
                    val swayAngle = ((nowMs % 6000L) / 6000f) * twoPi
                    val bellAngle = ((nowMs % 4000L) / 4000f) * twoPi
                    val swayDeg = sin(swayAngle) * 1.6f

                    for (t in trees) {
                        rotate(degrees = swayDeg * t.swayMul, pivot = t.pivot) {
                            drawImage(
                                image = t.bmp,
                                dstOffset = IntOffset(t.left, t.top),
                                dstSize = IntSize(t.wPx, t.hPx)
                            )
                        }
                    }

                    rotate(degrees = sin(bellAngle) * 5.2f, pivot = bellAnchor) {
                        drawImage(
                            image = bellDomeBmp,
                            dstOffset = IntOffset(bellLeft, bellTop),
                            dstSize = IntSize(bellBoxW, bellBoxH)
                        )
                    }
                    drawImage(
                        image = bellStaticBmp,
                        dstOffset = IntOffset(bellLeft, bellTop),
                        dstSize = IntSize(bellBoxW, bellBoxH)
                    )

                    for (flake in snowflakes) {
                        val driftX = sin(swayAngle + flake.phase) * flake.driftAmp
                        val cx = ((flake.x + driftX + 1f) % 1f) * w
                        val cy = flake.y * h
                        val rPx = flake.radiusDp.dp.toPx() * 1.9f
                        val dPx = (rPx * 2f).roundToInt().coerceAtLeast(2)
                        drawImage(
                            image = flakeBmp,
                            dstOffset = IntOffset((cx - rPx).roundToInt(), (cy - rPx).roundToInt()),
                            dstSize = IntSize(dPx, dPx),
                            alpha = flake.alpha
                        )
                    }
                }
            }
    )
}

private inline fun bakeToBitmap(
    widthPx: Int,
    heightPx: Int,
    density: Density,
    crossinline draw: DrawScope.() -> Unit
): ImageBitmap {
    val bmp = ImageBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1))
    val canvas = ComposeCanvas(bmp)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(widthPx.toFloat(), heightPx.toFloat())
    ) {
        draw()
    }
    return bmp
}

private fun DrawScope.drawSculptedPineTree(
    baseCenter: Offset,
    height: Float,
    swayDegrees: Float,
    coreColor: Color,
    tipColor: Color,
    snowAlpha: Float
) {
    rotate(degrees = swayDegrees, pivot = baseCenter) {
        drawRect(
            color = Color(0xFF231814),
            topLeft = Offset(baseCenter.x - height * 0.04f, baseCenter.y - height * 0.14f),
            size = Size(height * 0.08f, height * 0.16f)
        )
        val tiers = 4
        for (i in 0 until tiers) {
            val f = i / tiers.toFloat()
            val tierBottom = baseCenter.y - height * (0.08f + f * 0.56f)
            val tierTop = tierBottom - height * (0.40f - i * 0.045f)
            val halfW = height * (0.31f - i * 0.052f)

            val bough = Path().apply {
                moveTo(baseCenter.x, tierTop)
                quadraticTo(baseCenter.x + halfW * 0.55f, (tierTop + tierBottom) * 0.52f, baseCenter.x + halfW, tierBottom)
                cubicTo(
                    baseCenter.x + halfW * 0.45f, tierBottom + height * 0.045f,
                    baseCenter.x - halfW * 0.45f, tierBottom + height * 0.045f,
                    baseCenter.x - halfW, tierBottom
                )
                quadraticTo(baseCenter.x - halfW * 0.55f, (tierTop + tierBottom) * 0.52f, baseCenter.x, tierTop)
                close()
            }
            drawPath(
                bough,
                Brush.horizontalGradient(
                    listOf(coreColor, tipColor, coreColor),
                    startX = baseCenter.x - halfW,
                    endX = baseCenter.x + halfW
                )
            )

            val snowCap = Path().apply {
                moveTo(baseCenter.x, tierTop - height * 0.01f)
                quadraticTo(baseCenter.x + halfW * 0.48f, tierTop + (tierBottom - tierTop) * 0.25f, baseCenter.x + halfW * 0.72f, tierTop + (tierBottom - tierTop) * 0.52f)
                cubicTo(
                    baseCenter.x + halfW * 0.34f, tierTop + (tierBottom - tierTop) * 0.34f,
                    baseCenter.x - halfW * 0.34f, tierTop + (tierBottom - tierTop) * 0.54f,
                    baseCenter.x - halfW * 0.72f, tierTop + (tierBottom - tierTop) * 0.52f
                )
                quadraticTo(baseCenter.x - halfW * 0.48f, tierTop + (tierBottom - tierTop) * 0.25f, baseCenter.x, tierTop - height * 0.01f)
                close()
            }
            drawPath(
                snowCap,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = snowAlpha), Color(0xFF9AC0D4).copy(alpha = snowAlpha * 0.8f)),
                    startY = tierTop,
                    endY = tierBottom
                )
            )
        }
    }
}

private fun DrawScope.drawOrnateBellBranchesAndBow(anchor: Offset) {
    val pineDark = Color(0xFF1E4A39)
    val pineLight = Color(0xFF347359)
    for (dir in listOf(-1f, 1f)) {
        val branchEnd = anchor + Offset(dir * 26.dp.toPx(), -3.dp.toPx())
        drawLine(pineDark, anchor, branchEnd, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        for (k in 1..3) {
            val pt = Offset(anchor.x + dir * (k * 7.5f).dp.toPx(), anchor.y - (k * 0.8f).dp.toPx())
            drawLine(pineLight, pt, pt + Offset(dir * 6.dp.toPx(), -6.dp.toPx()), 1.4.dp.toPx(), cap = StrokeCap.Round)
            drawLine(pineDark, pt, pt + Offset(dir * 5.dp.toPx(), 5.dp.toPx()), 1.4.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    val bowW = 9.dp.toPx()
    val bowH = 5.5.dp.toPx()
    rotate(-18f, anchor) {
        drawOval(Color(0xFF8C1016), Offset(anchor.x - bowW * 1.15f, anchor.y - bowH * 0.55f), Size(bowW, bowH))
    }
    rotate(18f, anchor) {
        drawOval(Color(0xFF8C1016), Offset(anchor.x + bowW * 0.15f, anchor.y - bowH * 0.55f), Size(bowW, bowH))
    }
    drawCircle(Color(0xFFB31A22), 2.8.dp.toPx(), anchor)
}

private fun DrawScope.drawOrnateBellDome(anchor: Offset) {
    val bellTop = anchor.y + 4.dp.toPx()
    val bellW = 13.dp.toPx()
    val bellH = 14.dp.toPx()
    val dome = Path().apply {
        moveTo(anchor.x - bellW * 0.36f, bellTop + bellH * 0.14f)
        quadraticTo(anchor.x, bellTop - bellH * 0.16f, anchor.x + bellW * 0.36f, bellTop + bellH * 0.14f)
        cubicTo(
            anchor.x + bellW * 0.48f, bellTop + bellH * 0.62f,
            anchor.x + bellW * 0.72f, bellTop + bellH * 0.84f,
            anchor.x + bellW * 0.78f, bellTop + bellH
        )
        lineTo(anchor.x - bellW * 0.78f, bellTop + bellH)
        cubicTo(
            anchor.x - bellW * 0.72f, bellTop + bellH * 0.84f,
            anchor.x - bellW * 0.48f, bellTop + bellH * 0.62f,
            anchor.x - bellW * 0.36f, bellTop + bellH * 0.14f
        )
        close()
    }
    drawPath(dome, Color(0x45000000), style = Stroke(width = 2.dp.toPx()))
    drawPath(
        dome,
        Brush.horizontalGradient(
            0f to Color(0xFF9C6919),
            0.28f to Color(0xFFFFE7A3),
            0.48f to Color(0xFFE7B657),
            0.82f to Color(0xFF8C5810),
            1f to Color(0xFFC98F2C),
            startX = anchor.x - bellW * 0.8f,
            endX = anchor.x + bellW * 0.8f
        )
    )
    drawCircle(Color(0xFFF6D27C), radius = 2.2.dp.toPx(), center = Offset(anchor.x, bellTop + bellH + 1.2.dp.toPx()))
    drawLine(
        color = Color.White.copy(alpha = 0.68f),
        start = Offset(anchor.x - bellW * 0.24f, bellTop + bellH * 0.26f),
        end = Offset(anchor.x - bellW * 0.36f, bellTop + bellH * 0.82f),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

/**
 * Exact Y coordinate along the upper boundary of a pill (`CircleShape`) of size `(w, h)`.
 * Curves smoothly around the rounded capsule ends and stays 0 on the flat center top.
 */
private fun capsuleTopY(x: Float, w: Float, h: Float): Float {
    val r = (minOf(w, h) * 0.5f).coerceAtLeast(1f)
    return when {
        x < r -> {
            val dx = r - x
            r - sqrt((r * r - dx * dx).coerceAtLeast(0f))
        }
        x > w - r -> {
            val dx = x - (w - r)
            r - sqrt((r * r - dx * dx).coerceAtLeast(0f))
        }
        else -> 0f
    }
}

/**
 * Dynamic pillowy snow resting gently ON the top curve of the bottom Liquid Glass dock (NOT clipped as a white box):
 * - Follows the capsule curve organically at both rounded corners
 * - Soft feathered icy glow melts downwards into the translucent glass
 * - Tapping a tab breaks ONLY that tab's snow into falling puffs; sliding sweeps snow dynamically
 */
internal class ChristmasDockSnowState {
    val count = 20
    val columns = FloatArray(count) { i ->
        val edge = sin(i.toFloat() / (count - 1) * PI).toFloat()
        0.55f + edge * 0.42f
    }
    val puffs = Array(24) { SnowPuff() }
    private var nextPuff = 0
    var wakeTick by mutableIntStateOf(0)
        private set

    fun disturb(normX: Float, velocityX: Float = 0f, radius: Float = 0.15f, isSlide: Boolean = false) {
        val clamped = normX.coerceIn(0f, 1f)
        for (i in 0 until count) {
            val colX = (i + 0.5f) / count
            val dist = abs(colX - clamped)
            if (dist < radius) {
                val falloff = 1f - dist / radius
                val old = columns[i]
                val drop = old * (if (isSlide) 0.94f else 0.88f) * falloff
                columns[i] = (old - drop).coerceAtLeast(0f)
                if (old > 0.22f) {
                    spawnPuff(colX, velocityX, falloff)
                }
            }
        }
        wakeTick++
    }

    private fun spawnPuff(normX: Float, velocityX: Float, strength: Float) {
        val p = puffs[nextPuff]
        nextPuff = (nextPuff + 1) % puffs.size
        p.active = true
        p.x = normX
        p.y = 0f
        p.vx = (velocityX * 0.00045f).coerceIn(-0.42f, 0.42f) + (Random.nextFloat() - 0.5f) * 0.18f
        p.vy = -0.18f - Random.nextFloat() * 0.24f * strength
        p.radiusDp = 1.6f + Random.nextFloat() * 1.8f
        p.life = 1f
    }

    fun step(dt: Float): Boolean {
        var anyActive = false
        for (i in 0 until count) {
            val cap = 0.55f + sin(i.toFloat() / (count - 1) * PI).toFloat() * 0.42f
            if (columns[i] < cap) {
                columns[i] = (columns[i] + dt * 0.048f).coerceAtMost(cap)
                anyActive = true
            }
        }
        for (p in puffs) {
            if (!p.active) continue
            p.x += p.vx * dt
            p.vy += 1.4f * dt
            p.y += p.vy * dt
            p.life -= dt * 1.25f
            if (p.life <= 0f) p.active = false else anyActive = true
        }
        return anyActive
    }
}

@Composable
internal fun ChristmasDockSnowOverlay(
    state: ChristmasDockSnowState,
    modifier: Modifier = Modifier
) {
    var tick by remember { mutableLongStateOf(0L) }
    val snowPath = remember { Path() }
    LaunchedEffect(state, state.wakeTick) {
        var lastMs = System.currentTimeMillis()
        while (true) {
            val hasPuffs = state.puffs.any { it.active }
            delay(if (hasPuffs) 33L else 140L)
            val nowMs = System.currentTimeMillis()
            val dt = ((nowMs - lastMs) / 1000f).coerceIn(0f, 0.2f)
            lastMs = nowMs
            val active = state.step(dt)
            tick = nowMs
            if (!active) break // zero idle CPU/GPU redraws once snow is full
        }
    }

    // Unclipped Canvas ABOVE the dock so 3D curved snow rests visibly ON TOP & IN FRONT of the upper glass rim
    Canvas(modifier = modifier) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        val w = size.width
        val h = size.height
        val segs = state.count
        val maxThickness = 6.4.dp.toPx()

        val pad = 10.dp.toPx()
        val usable = (w - pad * 2f).coerceAtLeast(1f)

        snowPath.reset()
        val firstX = pad
        snowPath.moveTo(firstX, capsuleTopY(firstX, w, h) + 0.6.dp.toPx())
        for (i in 0 until segs) {
            val f = (i + 0.5f) / segs
            val sx = pad + f * usable
            val amt = state.columns[i]
            val endTaper = sin(f * PI).toFloat().coerceIn(0f, 1f)
            val ripple = 0.84f + 0.16f * sin(i * 1.9f + 0.5f)
            val crestLift = amt * maxThickness * 0.62f * endTaper * ripple
            val y = capsuleTopY(sx, w, h) - crestLift
            if (i == 0) snowPath.lineTo(sx, y)
            else {
                val pf = (i - 0.5f) / segs
                val px = pad + pf * usable
                val pAmt = state.columns[i - 1]
                val pTaper = sin(pf * PI).toFloat().coerceIn(0f, 1f)
                val pRipple = 0.84f + 0.16f * sin((i - 1) * 1.9f + 0.5f)
                val py = capsuleTopY(px, w, h) - pAmt * maxThickness * 0.62f * pTaper * pRipple
                snowPath.quadraticTo((px + sx) * 0.5f, (py + y) * 0.5f, sx, y)
            }
        }
        val lastX = w - pad
        snowPath.lineTo(lastX, capsuleTopY(lastX, w, h) + 0.6.dp.toPx())
        for (i in segs - 1 downTo 0) {
            val f = (i + 0.5f) / segs
            val sx = pad + f * usable
            val amt = state.columns[i]
            val endTaper = sin(f * PI).toFloat().coerceIn(0f, 1f)
            val drop = amt * maxThickness * 0.68f * endTaper * (0.86f + 0.14f * cos(i * 2.1f))
            snowPath.lineTo(sx, capsuleTopY(sx, w, h) + drop)
        }
        snowPath.close()

        // Soft ambient shadow cast onto glass right below snow crest (3D thickness, zero dark outline)
        translate(0f, 1.8.dp.toPx()) {
            drawPath(snowPath, Color(0x55081D2B))
        }
        // Creamy 3-tone 3D snow volume curving along the glass dock
        drawPath(
            snowPath,
            Brush.verticalGradient(
                0f to Color.White,
                0.52f to Color(0xFFF1F7FB),
                1f to Color(0xFFBBD7EA),
                startY = -maxThickness * 0.7f,
                endY = maxThickness * 0.7f
            )
        )

        for (p in state.puffs) {
            if (!p.active) continue
            val px = pad + p.x * usable
            val py = capsuleTopY(px, w, h) + p.y * h * 1.4f
            drawCircle(
                color = Color.White.copy(alpha = p.life.coerceIn(0f, 1f)),
                radius = p.radiusDp.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Curved, glass-blended snow cushion perched gracefully along each LiquidButton's top arc:
 * - Follows the exact rounded contour (zero white box / zero rectangle)
 * - ZERO idle frame loop: pure Animatable on press burst + slow 12-second gentle fade-back
 */
@Composable
internal fun ChristmasButtonSnowOverlay(
    pressTick: Int,
    modifier: Modifier = Modifier
) {
    val snowAmount = remember { Animatable(0.80f) }
    val burstAnim = remember { Animatable(0f) }

    LaunchedEffect(pressTick) {
        if (pressTick > 0) {
            snowAmount.snapTo(0f)
            burstAnim.snapTo(0.01f)
            burstAnim.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            burstAnim.snapTo(0f)
            delay(4500L)
            snowAmount.animateTo(0.84f, tween(11000, easing = LinearEasing))
        }
    }

    // Drawn IN FRONT of the button (read Animatables inside Canvas so zero recomposition lag!)
    Canvas(modifier = modifier) {
        val amt = snowAmount.value
        val burst = burstAnim.value
        val w = size.width
        val h = size.height

        if (amt > 0.03f) {
            val lift = minOf(h * 0.16f, 5.0.dp.toPx()) * amt
            val drop = minOf(h * 0.07f, 2.1.dp.toPx()) * amt
            val steps = 16
            val xStart = w * 0.12f
            val xEnd = w * 0.88f
            val snowPath = Path().apply {
                moveTo(xStart, capsuleTopY(xStart, w, h) + 0.3.dp.toPx())
                for (i in 1..steps) {
                    val f = i / steps.toFloat()
                    val x = xStart + (xEnd - xStart) * f
                    val taper = sin(f * PI).toFloat()
                    val ripple = 0.86f + 0.14f * sin(f * 3.5f * PI).toFloat()
                    lineTo(x, capsuleTopY(x, w, h) - lift * taper * ripple)
                }
                for (i in steps downTo 0) {
                    val f = i / steps.toFloat()
                    val x = xStart + (xEnd - xStart) * f
                    val taper = sin(f * PI).toFloat()
                    val ripple = 0.88f + 0.12f * cos(f * 3f * PI).toFloat()
                    lineTo(x, capsuleTopY(x, w, h) + drop * taper * ripple)
                }
                close()
            }
            translate(0f, 1.0.dp.toPx()) {
                drawPath(snowPath, Color(0x36081D2B).copy(alpha = 0.30f * amt))
            }
            drawPath(
                snowPath,
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.99f * amt),
                    0.55f to Color(0xFFF1F7FB).copy(alpha = 0.97f * amt),
                    1f to Color(0xFFC4DEEE).copy(alpha = 0.94f * amt),
                    startY = -lift,
                    endY = drop
                )
            )
        }

        if (burst > 0.01f) {
            val alpha = (1f - burst) * 0.96f
            val rnd = Random(13)
            for (i in 0 until 9) {
                val fx = 0.16f + 0.68f * (i / 8f)
                val spread = (fx - 0.5f) * 28.dp.toPx() * burst
                val x = w * fx + spread + (rnd.nextFloat() - 0.5f) * 10.dp.toPx() * burst
                val y = capsuleTopY(w * fx, w, h) + burst * burst * 30.dp.toPx()
                val pr = (1.6f + rnd.nextFloat() * 1.2f).dp.toPx()
                drawCircle(Color(0x40081D2B).copy(alpha = alpha * 0.35f), pr, Offset(x, y + 1.dp.toPx()))
                drawCircle(Color.White.copy(alpha = alpha), pr, Offset(x, y))
            }
        }
    }
}

@Composable
internal fun ChristmasBookCoverHost(
    book: Book,
    isNew: Boolean,
    enabled: Boolean,
    interceptOpen: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(effectiveClick: () -> Unit) -> Unit
) {
    if (!enabled) {
        Box(modifier = modifier) {
            content(onOpen)
        }
        return
    }

    val winterState = remember(book.id, book.lastReadAt, book.addedAt, isNew) {
        computeBookWinterState(book, isNew)
    }
    val scope = rememberCoroutineScope()
    val openAnim = remember(book.id, winterState.kind) { Animatable(0f) }
    var isAnimatingOpen by remember(book.id) { mutableStateOf(false) }

    val triggerTap: () -> Unit = {
        if (!interceptOpen || winterState.kind == BookWinterKind.WARM) {
            onOpen()
        } else if (!isAnimatingOpen) {
            isAnimatingOpen = true
            scope.launch {
                val duration = when (winterState.kind) {
                    BookWinterKind.GIFT -> 450
                    BookWinterKind.FROST -> 390
                    BookWinterKind.SNOW -> 440
                    BookWinterKind.WARM -> 0
                }
                if (duration > 0) {
                    openAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                    )
                }
                onOpen()
                openAnim.snapTo(0f)
                isAnimatingOpen = false
            }
        }
    }

    val bookSeed = remember(book.id) { book.id.hashCode() }

    Box(
        modifier = modifier.graphicsLayer {
            val t = openAnim.value
            rotationZ = if (winterState.kind == BookWinterKind.SNOW && t > 0f) {
                sin(t * 5f * PI).toFloat() * (1f - t) * 4.5f
            } else {
                0f
            }
            val s = if (winterState.kind == BookWinterKind.GIFT && t > 0f) {
                1f + sin(t * PI).toFloat() * 0.04f
            } else {
                1f
            }
            scaleX = s
            scaleY = s
        }
    ) {
        content(triggerTap)

        if (winterState.kind != BookWinterKind.WARM) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val bw = size.width.roundToInt().coerceAtLeast(1)
                        val bh = size.height.roundToInt().coerceAtLeast(1)
                        val restingBmp = bakeToBitmap(bw, bh, this) {
                            when (winterState.kind) {
                                BookWinterKind.GIFT -> drawVelvetGiftRibbonOverlay(progress = 0f)
                                BookWinterKind.FROST -> drawFrostCrackOverlay(intensity = winterState.intensity, progress = 0f)
                                BookWinterKind.SNOW -> drawSnowShakeOverlay(intensity = winterState.intensity, progress = 0f, seed = bookSeed)
                                BookWinterKind.WARM -> Unit
                            }
                        }
                        onDrawBehind {
                            val t = openAnim.value
                            if (t <= 0.001f) {
                                drawImage(restingBmp)
                            } else {
                                when (winterState.kind) {
                                    BookWinterKind.GIFT -> drawVelvetGiftRibbonOverlay(progress = t)
                                    BookWinterKind.FROST -> drawFrostCrackOverlay(intensity = winterState.intensity, progress = t)
                                    BookWinterKind.SNOW -> drawSnowShakeOverlay(intensity = winterState.intensity, progress = t, seed = bookSeed)
                                    BookWinterKind.WARM -> Unit
                                }
                            }
                        }
                    }
            )
        }
    }
}

/**
 * Deep crushed burgundy velvet gift wrap (matte velvet folds, pinched realistic bow, V-notch tails).
 */
private fun DrawScope.drawVelvetGiftRibbonOverlay(progress: Float) {
    val w = size.width
    val h = size.height
    val fade = (1f - progress * 1.12f).coerceIn(0f, 1f)
    if (fade <= 0.01f) return

    val slideOut = progress * w * 0.65f
    val rw = (w * 0.115f).coerceIn(10.dp.toPx(), 16.dp.toPx())
    val bandY = h * 0.39f - rw * 0.5f
    val vertX = w * 0.5f - rw * 0.5f

    val velvetH = Brush.verticalGradient(
        0f to Color(0xFF3E0408),
        0.22f to Color(0xFF6E0B13),
        0.44f to Color(0xFF911420),
        0.66f to Color(0xFF6B0911),
        1f to Color(0xFF360307),
        startY = bandY,
        endY = bandY + rw
    )
    val velvetV = Brush.horizontalGradient(
        0f to Color(0xFF3E0408),
        0.22f to Color(0xFF6E0B13),
        0.44f to Color(0xFF911420),
        0.66f to Color(0xFF6B0911),
        1f to Color(0xFF360307),
        startX = vertX,
        endX = vertX + rw
    )
    val fineGold = Color(0x88D4AF6A)
    val shadow = Color(0x52000000)

    clipRect {
        val leftW = (w * 0.5f - slideOut).coerceAtLeast(0f)
        if (leftW > 0f) {
            drawRect(shadow.copy(alpha = 0.28f * fade), Offset(0f, bandY + 2.dp.toPx()), Size(leftW, rw))
            drawRect(velvetH, Offset(0f, bandY), Size(leftW, rw), alpha = fade)
            drawLine(fineGold.copy(alpha = 0.45f * fade), Offset(0f, bandY + 1.4.dp.toPx()), Offset(leftW, bandY + 1.4.dp.toPx()), 0.55.dp.toPx())
            drawLine(fineGold.copy(alpha = 0.45f * fade), Offset(0f, bandY + rw - 1.4.dp.toPx()), Offset(leftW, bandY + rw - 1.4.dp.toPx()), 0.55.dp.toPx())
        }
        val rightStart = (w * 0.5f + slideOut).coerceAtMost(w)
        if (rightStart < w) {
            drawRect(shadow.copy(alpha = 0.28f * fade), Offset(rightStart, bandY + 2.dp.toPx()), Size(w - rightStart, rw))
            drawRect(velvetH, Offset(rightStart, bandY), Size(w - rightStart, rw), alpha = fade)
            drawLine(fineGold.copy(alpha = 0.45f * fade), Offset(rightStart, bandY + 1.4.dp.toPx()), Offset(w, bandY + 1.4.dp.toPx()), 0.55.dp.toPx())
            drawLine(fineGold.copy(alpha = 0.45f * fade), Offset(rightStart, bandY + rw - 1.4.dp.toPx()), Offset(w, bandY + rw - 1.4.dp.toPx()), 0.55.dp.toPx())
        }

        val vAlpha = (1f - progress * 1.35f).coerceIn(0f, 1f)
        if (vAlpha > 0.01f) {
            drawRect(shadow.copy(alpha = 0.26f * vAlpha), Offset(vertX + 2.dp.toPx(), 0f), Size(rw, h))
            drawRect(velvetV, Offset(vertX, 0f), Size(rw, h), alpha = vAlpha)
            drawLine(fineGold.copy(alpha = 0.45f * vAlpha), Offset(vertX + 1.4.dp.toPx(), 0f), Offset(vertX + 1.4.dp.toPx(), h), 0.55.dp.toPx())
            drawLine(fineGold.copy(alpha = 0.45f * vAlpha), Offset(vertX + rw - 1.4.dp.toPx(), 0f), Offset(vertX + rw - 1.4.dp.toPx(), h), 0.55.dp.toPx())
        }

        val knot = Offset(w * 0.5f, h * 0.39f - progress * 18.dp.toPx())
        val bs = rw * (1.1f + progress * 0.22f)

        for (dir in listOf(-1f, 1f)) {
            val tail = Path().apply {
                moveTo(knot.x + dir * bs * 0.12f, knot.y + bs * 0.18f)
                lineTo(knot.x + dir * bs * 1.55f, knot.y + bs * 2.05f)
                lineTo(knot.x + dir * bs * 1.02f, knot.y + bs * 1.72f)
                lineTo(knot.x + dir * bs * 0.85f, knot.y + bs * 2.25f)
                lineTo(knot.x + dir * bs * 0.02f, knot.y + bs * 0.30f)
                close()
            }
            translate(0f, 2.dp.toPx()) { drawPath(tail, shadow.copy(alpha = 0.26f * fade)) }
            drawPath(
                tail,
                Brush.linearGradient(
                    listOf(Color(0xFF7D0D16), Color(0xFF54060C), Color(0xFF360307)),
                    start = knot,
                    end = knot + Offset(dir * bs * 1.5f, bs * 2.2f)
                ),
                alpha = fade
            )
        }

        for (dir in listOf(-1f, 1f)) {
            rotate(dir * (14f + progress * 22f), knot) {
                val loop = Path().apply {
                    moveTo(knot.x, knot.y - bs * 0.16f)
                    cubicTo(
                        knot.x + dir * bs * 0.85f, knot.y - bs * 0.72f,
                        knot.x + dir * bs * 1.95f, knot.y - bs * 0.82f,
                        knot.x + dir * bs * 1.85f, knot.y + bs * 0.02f
                    )
                    cubicTo(
                        knot.x + dir * bs * 1.85f, knot.y + bs * 0.78f,
                        knot.x + dir * bs * 0.82f, knot.y + bs * 0.64f,
                        knot.x, knot.y + bs * 0.16f
                    )
                    close()
                }
                translate(0f, 2.2.dp.toPx()) { drawPath(loop, shadow.copy(alpha = 0.30f * fade)) }
                drawPath(
                    loop,
                    Brush.linearGradient(
                        0f to Color(0xFF420409),
                        0.45f to Color(0xFF8C131E),
                        0.82f to Color(0xFF6B0912),
                        1f to Color(0xFF3A0307),
                        start = Offset(knot.x, knot.y - bs * 0.7f),
                        end = Offset(knot.x + dir * bs * 1.9f, knot.y + bs * 0.7f)
                    ),
                    alpha = fade
                )
                drawLine(
                    color = Color(0xAA290104).copy(alpha = 0.75f * fade),
                    start = knot + Offset(dir * bs * 0.14f, 0f),
                    end = knot + Offset(dir * bs * 0.95f, 0f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        val knotBand = Path().apply {
            moveTo(knot.x - bs * 0.32f, knot.y - bs * 0.42f)
            quadraticTo(knot.x, knot.y - bs * 0.48f, knot.x + bs * 0.32f, knot.y - bs * 0.42f)
            quadraticTo(knot.x + bs * 0.36f, knot.y, knot.x + bs * 0.30f, knot.y + bs * 0.42f)
            quadraticTo(knot.x, knot.y + bs * 0.48f, knot.x - bs * 0.30f, knot.y + bs * 0.42f)
            quadraticTo(knot.x - bs * 0.36f, knot.y, knot.x - bs * 0.32f, knot.y - bs * 0.42f)
            close()
        }
        drawPath(
            knotBand,
            Brush.verticalGradient(
                listOf(Color(0xFF931521), Color(0xFF680911), Color(0xFF390307)),
                startY = knot.y - bs * 0.45f,
                endY = knot.y + bs * 0.45f
            ),
            alpha = fade
        )

        if (progress > 0.06f) {
            val burst = progress * 24.dp.toPx()
            val sparkleAlpha = (1f - progress) * 0.85f
            for (i in 0 until 8) {
                val angle = (i * 45.0) * PI / 180.0
                val p = knot + Offset(cos(angle).toFloat() * burst, sin(angle).toFloat() * burst)
                drawCircle(Color(0xFFE7C57E).copy(alpha = sparkleAlpha), radius = 1.8.dp.toPx(), center = p)
            }
        }
    }
}

/**
 * Rich glacial-blue crystalline frost creeping visibly inward from book edges & corners with 3D crystal depth.
 */
private fun DrawScope.drawFrostCrackOverlay(intensity: Float, progress: Float) {
    val w = size.width
    val h = size.height
    val frostFade = (1f - progress * 1.1f).coerceIn(0f, 1f)
    if (frostFade <= 0.01f && progress <= 0.01f) return

    clipRect {
        if (frostFade > 0.01f) {
            val a = intensity * frostFade
            // Strong visible cool ice-blue perimeter frost frame (keeps title in center readable)
            drawRect(
                brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    0.36f to Color(0x368FD4FA),
                    0.68f to Color(0x9CBBE6FF),
                    1f to Color(0xDCE3F6FF),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = size.maxDimension * 0.65f
                ),
                alpha = a
            )
            // Frosted rime border
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFEBF8FF), Color(0xFF9CD4F7), Color(0xFFF2FAFF))
                ),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                alpha = 0.88f * a,
                style = Stroke(width = (2.2f + intensity * 2.2f).dp.toPx())
            )
            // 3D two-tone ice crystal fern clusters at all 4 corners (blue shadow + bright ice ridge)
            val shadowBlue = Color(0xFF4F93C2).copy(alpha = 0.58f * a)
            val brightIce = Color(0xFFF3FBFF).copy(alpha = 0.90f * a)
            val corners = listOf(
                Triple(Offset.Zero, 1f, 1f),
                Triple(Offset(w, 0f), -1f, 1f),
                Triple(Offset(0f, h), 1f, -1f),
                Triple(Offset(w, h), -1f, -1f)
            )
            for ((origin, dx, dy) in corners) {
                for (b in 0..4) {
                    val reach = (16f + b * 8f).dp.toPx() * intensity
                    val angX = 0.42f + b * 0.20f
                    val angY = 1.18f - b * 0.20f
                    val end = origin + Offset(dx * reach * angX, dy * reach * angY)
                    drawLine(shadowBlue, origin + Offset(0f, 1.dp.toPx()), end + Offset(0f, 1.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(brightIce, origin, end, strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
                    val branchBase = origin + Offset(dx * reach * angX * 0.55f, dy * reach * angY * 0.55f)
                    drawLine(brightIce.copy(alpha = brightIce.alpha * 0.78f), branchBase, branchBase + Offset(dx * 6.dp.toPx(), dy * 2.dp.toPx()), 0.85.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }

        if (progress > 0f) {
            val crackFade = (1f - (progress - 0.35f).coerceAtLeast(0f) / 0.65f).coerceIn(0f, 1f)
            val reach = (progress / 0.35f).coerceIn(0.15f, 1f)
            val origin = Offset(w * 0.5f, h * 0.46f)
            val rays = listOf(
                Offset(-0.38f, -0.34f), Offset(0.36f, -0.30f),
                Offset(-0.42f, 0.28f), Offset(0.38f, 0.36f),
                Offset(0.06f, -0.44f), Offset(-0.08f, 0.44f)
            )
            val crackColor = Color.White.copy(alpha = 0.94f * crackFade)
            for ((idx, dir) in rays.withIndex()) {
                val mid = origin + Offset(dir.x * w * 0.48f * reach, dir.y * h * 0.42f * reach)
                val end = origin + Offset(dir.x * w * reach, dir.y * h * reach)
                val kink = mid + Offset(if (idx % 2 == 0) 6.dp.toPx() else -6.dp.toPx(), 4.dp.toPx())
                drawLine(Color(0xFF7EC5F0).copy(alpha = 0.6f * crackFade), origin + Offset(0f, 1.dp.toPx()), kink + Offset(0f, 1.dp.toPx()), 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(crackColor, origin, kink, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(crackColor.copy(alpha = crackColor.alpha * 0.8f), kink, end, strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
                if (progress > 0.22f) {
                    val shardProg = (progress - 0.22f) / 0.78f
                    val shardCenter = kink + Offset(dir.x * 26.dp.toPx() * shardProg, dir.y * 26.dp.toPx() * shardProg)
                    drawCircle(
                        Color(0xFFD6F1FF).copy(alpha = (1f - shardProg) * 0.94f),
                        radius = (2.4f * (1f - shardProg * 0.5f)).dp.toPx(),
                        center = shardCenter
                    )
                }
            }
        }
    }
}

/**
 * Natural per-book winter snow buildup:
 * glacial blue frost base + unique irregular powdery snow crust & clustered snow grains
 * settling organically along the top bevel, spine crease, and corners (zero uniform cartoon scallops).
 */
private fun DrawScope.drawSnowShakeOverlay(intensity: Float, progress: Float, seed: Int) {
    val w = size.width
    val h = size.height
    val fade = (1f - progress * 1.15f).coerceIn(0f, 1f)
    if (fade <= 0.01f && progress <= 0.01f) return

    val dropY = progress * progress * h * 0.28f
    val rnd = Random(seed)

    clipRect {
        // 1. Underlying glacial ice-blue frost perimeter so book feels genuinely frozen
        drawRect(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                0.42f to Color(0x289AD6FA),
                0.76f to Color(0x88C7EAFF),
                1f to Color(0xC8E3F5FF),
                center = Offset(w * 0.5f, h * 0.55f),
                radius = size.maxDimension * 0.66f
            ),
            alpha = (0.72f + intensity * 0.28f) * fade
        )

        // 2. Smooth organic powdery snow drifts packed along top edge & subtle frost crystal dust
        translate(left = 0f, top = dropY) {
            val topSteps = 14
            val baseDepth = h * (0.018f + intensity * 0.044f)
            val depths = FloatArray(topSteps + 1) { idx ->
                val driftCurve = 0.55f + 0.45f * sin(idx * 0.65f + (seed and 7)).coerceIn(-1f, 1f) * 0.5f
                baseDepth * (driftCurve + rnd.nextFloat() * 0.55f)
            }
            val crustPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, depths[topSteps])
                for (i in topSteps - 1 downTo 0) {
                    val x0 = w * ((i + 1) / topSteps.toFloat())
                    val y0 = depths[i + 1]
                    val x1 = w * (i / topSteps.toFloat())
                    val y1 = depths[i]
                    quadraticTo((x0 + x1) * 0.5f, (y0 + y1) * 0.5f, x1, y1)
                }
                close()
            }
            translate(0f, 1.0.dp.toPx()) {
                drawPath(crustPath, Color(0x24163E59).copy(alpha = 0.22f * fade))
            }
            drawPath(
                crustPath,
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.95f * fade),
                    0.62f to Color(0xFFEFF7FC).copy(alpha = 0.78f * fade),
                    1f to Color(0xFFB5D8EE).copy(alpha = 0.28f * fade),
                    startY = 0f,
                    endY = baseDepth * 1.45f
                )
            )

            // Soft feathered snow powder clusters settling gently along top, left crease & corners
            val clusterCount = (28 + (intensity * 48).toInt())
            for (i in 0 until clusterCount) {
                val band = i % 4
                val cx = when (band) {
                    2 -> rnd.nextFloat() * w * 0.22f
                    3 -> if (rnd.nextBoolean()) rnd.nextFloat() * w * 0.28f else w * (0.72f + rnd.nextFloat() * 0.28f)
                    else -> rnd.nextFloat() * w
                }
                val cy = when (band) {
                    0 -> rnd.nextFloat() * h * (0.04f + intensity * 0.09f)
                    1 -> rnd.nextFloat() * h * (0.10f + intensity * 0.16f)
                    2 -> rnd.nextFloat() * h * (0.28f + intensity * 0.32f)
                    else -> h * (0.82f + rnd.nextFloat() * 0.18f)
                }
                val r = (2.4f + rnd.nextFloat() * (3.2f + intensity * 3.4f)).dp.toPx()
                val ca = (0.24f + rnd.nextFloat() * 0.48f) * fade
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color.White.copy(alpha = ca),
                        0.48f to Color(0xFFE7F4FC).copy(alpha = ca * 0.55f),
                        1f to Color.Transparent,
                        center = Offset(cx, cy),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
        }

        // 3. Shaking off loose snow puffs on tap
        if (progress > 0f) {
            val puffAlpha = (1f - progress) * 0.94f
            val rndShake = Random(seed + 77)
            for (i in 0 until 20) {
                val baseX = rndShake.nextFloat() * w
                val baseY = rndShake.nextFloat() * h * 0.10f
                val px = baseX + (rndShake.nextFloat() - 0.5f) * 28.dp.toPx() * progress
                val py = baseY + (18f + rndShake.nextFloat() * 48f).dp.toPx() * progress
                drawCircle(
                    Color.White.copy(alpha = puffAlpha),
                    radius = (1.3f + rndShake.nextFloat() * 1.8f).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}
