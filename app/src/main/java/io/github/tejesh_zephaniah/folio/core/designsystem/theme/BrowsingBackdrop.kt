package io.github.tejesh_zephaniah.folio.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntSize
import io.github.tejesh_zephaniah.folio.core.storage.AppThemeMode
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal fun Modifier.browsingBackdrop(theme: AppThemeMode, background: Color): Modifier =
    when (theme) {
        AppThemeMode.BLUSH_BLOOM -> blushBackdrop(background)
        AppThemeMode.WALNUT_LIBRARY -> walnutBackdrop(background)
        AppThemeMode.COPPER_HORIZON -> copperBackdrop(background)
        AppThemeMode.CHRISTMAS -> christmasBackdrop(background)
        else -> background(background)
    }

private fun Modifier.blushBackdrop(background: Color) = drawWithCache {
    val satin = Brush.linearGradient(
        0f to Color(0xFFF3AFCB),
        0.34f to Color(0xFFFFF0F7),
        0.59f to background,
        1f to Color(0xFFEDAAC7),
        end = Offset(size.width * 0.92f, size.height * 0.78f)
    )
    val shine = Brush.radialGradient(
        listOf(Color.White.copy(alpha = 0.73f), Color.Transparent),
        center = Offset(size.width * 0.27f, size.height * 0.10f),
        radius = size.maxDimension * 0.48f
    )
    val blossoms = listOf(
        Offset(size.width * 0.89f, size.height * 0.31f) to 8f * density,
        Offset(size.width * 0.95f, size.height * 0.34f) to 4f * density,
        Offset(size.width * 0.08f, size.height * 0.83f) to 6f * density
    )
    onDrawBehind {
        drawRect(satin)
        drawRect(shine)
        for ((center, radius) in blossoms) {
            repeat(5) { petal ->
                rotate(petal * 72f, center) {
                    val tip = center - Offset(radius * 0.42f, radius * 1.4f)
                    val petalSize = Size(radius * 0.84f, radius * 1.18f)
                    drawOval(Color.White.copy(alpha = 0.56f), tip, petalSize)
                    drawOval(Color(0x24AD4778), tip, petalSize, style = Stroke(0.6f * density))
                }
            }
            drawCircle(Color(0x5096466A), radius * 0.21f, center)
        }
    }
}

private fun Modifier.walnutBackdrop(background: Color) = drawWithCache {
    val wood = Brush.horizontalGradient(
        0f to Color(0xFFC39674),
        0.16f to Color(0xFFDBB596),
        0.43f to background,
        0.73f to Color(0xFFD8AE8D),
        1f to Color(0xFFBB8968)
    )
    val light = Brush.radialGradient(
        listOf(Color(0x70FFF1D9), Color.Transparent),
        center = Offset(size.width * 0.38f, size.height * 0.21f),
        radius = size.maxDimension * 0.68f
    )
    val random = Random(49)
    // Grain bands tighten at different heights, tracing the cathedrals of flat-sawn walnut.
    val grain = List(134) { index ->
        val across = index / 133f * 1.36f - 0.18f + random.nextFloat() * 0.012f
        val phase = random.nextFloat() * 0.7f
        val knot = 0.47f + across * 0.12f
        val path = Path()
        repeat(41) { point ->
            val y = point / 40f
            val narrowing = exp(-((y - knot) * 4.2f) * ((y - knot) * 4.2f))
            val drift = sin(y * 5.2f + across * 4.4f) * 0.053f +
                sin(y * 16f + across * 11f + phase) * 0.009f
            val x = across - (across - 0.52f) * narrowing * 0.33f + drift
            if (point == 0) path.moveTo(x * size.width, 0f)
            else path.lineTo(x * size.width, y * size.height)
        }
        val color = if (index % 4 == 0) Color(0xFFFFE6CC) else Color(0xFF613820)
        val opacity = if (index % 11 == 0) 0.25f else 0.06f + random.nextFloat() * 0.11f
        Triple(path, color.copy(alpha = opacity), (0.38f + random.nextFloat() * 0.9f) * density)
    }
    val pixelWidth = size.width.roundToInt().coerceAtLeast(1)
    val pixelHeight = size.height.roundToInt().coerceAtLeast(1)
    val cachedBitmap = ImageBitmap(pixelWidth, pixelHeight)
    CanvasDrawScope().draw(
        density = this,
        layoutDirection = layoutDirection,
        canvas = Canvas(cachedBitmap),
        size = size
    ) {
        drawRect(wood)
        for ((path, color, width) in grain) drawPath(path, color, style = Stroke(width))
        drawRect(light)
    }
    onDrawBehind {
        drawImage(cachedBitmap, dstSize = IntSize(pixelWidth, pixelHeight))
    }
}

private fun Modifier.copperBackdrop(background: Color) = drawWithCache {
    val alloy = Brush.linearGradient(
        0f to Color(0xFFC0CED2),
        0.32f to background,
        0.54f to Color(0xFFF4EFEB),
        0.83f to Color(0xFFE3C3B2),
        1f to Color(0xFFD2ADA0),
        end = Offset(size.width * 0.90f, size.height)
    )
    val copper = Brush.linearGradient(
        0f to Color(0x58AC6F53),
        0.43f to Color(0xB0FFFAEB),
        0.68f to Color(0x70D79775),
        1f to Color(0x7CB17C67),
        start = Offset(0f, size.height * 0.56f),
        end = Offset(size.width, size.height)
    )
    val horizon = Offset(size.width * 0.91f, size.height * 0.83f)
    onDrawBehind {
        drawRect(alloy)
        // Offset rims give the engraved arcs a lit edge and a recessed side.
        rotate(-27f, pivot = horizon) {
            repeat(3) { ring ->
                val rimSize = Size(size.width * (1.66f - ring * 0.17f), size.height * (0.37f - ring * 0.05f))
                val rimOrigin = horizon - Offset(rimSize.width / 2f, rimSize.height / 2f)
                drawOval(Color(0x3F6A493E), rimOrigin + Offset(0f, density * 2f), rimSize, style = Stroke(3f * density))
                drawOval(copper, rimOrigin, rimSize, style = Stroke(3f * density))
                drawOval(Color.White.copy(alpha = 0.44f), rimOrigin - Offset(0f, density), rimSize, style = Stroke(0.7f * density))
            }
        }
    }
}

private fun Modifier.christmasBackdrop(background: Color) = drawWithCache {
    val w = size.width
    val h = size.height
    // Hand-crafted Scandinavian winter twilight gradient with warm distant horizon
    val sky = Brush.verticalGradient(
        0f to Color(0xFF061015),
        0.34f to background,
        0.64f to Color(0xFF13292B),
        0.82f to Color(0xFF1E3736),
        1f to Color(0xFF152928)
    )
    val warmHearth = Brush.radialGradient(
        colors = listOf(Color(0x36E8A455), Color(0x16D98842), Color.Transparent),
        center = Offset(w * 0.72f, h * 0.78f),
        radius = size.maxDimension * 0.42f
    )
    val moonCenter = Offset(w * 0.80f, h * 0.095f)
    val moonHalo = Brush.radialGradient(
        colors = listOf(Color(0x35CFEAFF), Color(0x1295C9E8), Color.Transparent),
        center = moonCenter,
        radius = size.maxDimension * 0.36f
    )
    val upperWarmGlow = Brush.radialGradient(
        colors = listOf(Color(0x1EF5C275), Color.Transparent),
        center = Offset(w * 0.18f, h * 0.22f),
        radius = size.maxDimension * 0.50f
    )
    val pixelWidth = w.roundToInt().coerceAtLeast(1)
    val pixelHeight = h.roundToInt().coerceAtLeast(1)
    val cachedBitmap = ImageBitmap(pixelWidth, pixelHeight)
    val random = Random(1225)
    CanvasDrawScope().draw(
        density = this,
        layoutDirection = layoutDirection,
        canvas = Canvas(cachedBitmap),
        size = size
    ) {
        drawRect(sky)
        drawRect(upperWarmGlow)
        drawRect(moonHalo)
        drawRect(warmHearth)

        // Soft aurora shimmer sweeping across upper winter sky
        val auroraPath = Path().apply {
            moveTo(-w * 0.08f, h * 0.22f)
            cubicTo(w * 0.24f, h * 0.11f, w * 0.54f, h * 0.31f, w * 1.08f, h * 0.17f)
            lineTo(w * 1.08f, h * 0.26f)
            cubicTo(w * 0.58f, h * 0.39f, w * 0.26f, h * 0.21f, -w * 0.08f, h * 0.31f)
            close()
        }
        drawPath(
            auroraPath,
            Brush.horizontalGradient(
                0f to Color.Transparent,
                0.35f to Color(0x1A62C9AE),
                0.65f to Color(0x1889D4D8),
                1f to Color.Transparent
            )
        )

        // True geometric crescent moon (transparent cutout, no dark masking seam)
        val moonR = 14f * density
        val outerMoon = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(moonCenter.x - moonR, moonCenter.y - moonR, moonCenter.x + moonR, moonCenter.y + moonR))
        }
        val innerCut = Path().apply {
            val cutCenter = moonCenter + Offset(moonR * 0.42f, -moonR * 0.18f)
            val cutR = moonR * 0.88f
            addOval(androidx.compose.ui.geometry.Rect(cutCenter.x - cutR, cutCenter.y - cutR, cutCenter.x + cutR, cutCenter.y + cutR))
        }
        val crescent = Path.combine(PathOperation.Difference, outerMoon, innerCut)
        drawPath(
            crescent,
            Brush.radialGradient(
                listOf(Color(0xFFFFFBF0), Color(0xFFD5E9F6)),
                center = moonCenter - Offset(moonR * 0.35f, moonR * 0.25f),
                radius = moonR * 1.6f
            ),
            alpha = 0.86f
        )

        // Crisp winter starfield with occasional soft 4-point twinkles
        repeat(48) { idx ->
            val sx = random.nextFloat() * w
            val sy = random.nextFloat() * h * 0.58f
            val r = (0.55f + random.nextFloat() * 1.15f) * density
            val alpha = 0.16f + random.nextFloat() * 0.44f
            drawCircle(Color(0xFFFFF8E8).copy(alpha = alpha), radius = r, center = Offset(sx, sy))
            if (idx % 9 == 0) {
                val arm = r * 3.1f
                drawLine(Color(0xFFFFF8E8).copy(alpha = alpha * 0.65f), Offset(sx - arm, sy), Offset(sx + arm, sy), 0.7f * density)
                drawLine(Color(0xFFFFF8E8).copy(alpha = alpha * 0.65f), Offset(sx, sy - arm), Offset(sx, sy + arm), 0.7f * density)
            }
        }

        // Far 3D snow-covered mountain ridge with directional moonlight shading
        val farRidge = Path().apply {
            moveTo(0f, h * 0.81f)
            cubicTo(w * 0.20f, h * 0.73f, w * 0.48f, h * 0.84f, w * 0.72f, h * 0.76f)
            cubicTo(w * 0.86f, h * 0.72f, w * 0.94f, h * 0.77f, w, h * 0.79f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            farRidge,
            Brush.verticalGradient(
                0f to Color(0xFF3E616A),
                0.22f to Color(0xFF213C40),
                1f to Color(0xFF102224),
                startY = h * 0.72f,
                endY = h
            )
        )
        // Soft sunlit ridge rim sheen on far hill
        val farRim = Path().apply {
            moveTo(0f, h * 0.81f)
            cubicTo(w * 0.20f, h * 0.73f, w * 0.48f, h * 0.84f, w * 0.72f, h * 0.76f)
            cubicTo(w * 0.86f, h * 0.72f, w * 0.94f, h * 0.77f, w, h * 0.79f)
        }
        drawPath(farRim, Color(0x48D8EDF7), style = Stroke(width = 2.2f * density))

        // Mid rolling 3D snow hill with sunlit crest
        val midHill = Path().apply {
            moveTo(0f, h * 0.86f)
            cubicTo(w * 0.30f, h * 0.80f, w * 0.62f, h * 0.89f, w, h * 0.83f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            midHill,
            Brush.verticalGradient(
                0f to Color(0xFF9EC0D0).copy(alpha = 0.44f),
                0.28f to Color(0xFF2C4D52),
                1f to Color(0xFF142A2C),
                startY = h * 0.80f,
                endY = h
            )
        )

        // Distant cozy glowing wooden cabin nestled on the mid-right ridge
        val cabinBase = Offset(w * 0.68f, h * 0.845f)
        val cw = 26f * density
        val ch = 15f * density
        // Soft warm amber light spilling onto snow around the cabin
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0x4EFFC86B), Color(0x18E89A3C), Color.Transparent),
                center = cabinBase + Offset(cw * 0.5f, -ch * 0.35f),
                radius = 48f * density
            ),
            radius = 48f * density,
            center = cabinBase + Offset(cw * 0.5f, -ch * 0.35f)
        )
        // Chimney + tiny soft smoke curl
        drawRect(Color(0xFF2B1F1B), Offset(cabinBase.x + cw * 0.70f, cabinBase.y - ch * 1.48f), Size(4.5f * density, ch * 0.7f))
        val smoke = Path().apply {
            moveTo(cabinBase.x + cw * 0.79f, cabinBase.y - ch * 1.54f)
            cubicTo(
                cabinBase.x + cw * 0.96f, cabinBase.y - ch * 1.98f,
                cabinBase.x + cw * 0.58f, cabinBase.y - ch * 2.38f,
                cabinBase.x + cw * 0.86f, cabinBase.y - ch * 2.80f
            )
        }
        drawPath(smoke, Color(0x38E6EEF2), style = Stroke(width = 3f * density))
        // Cabin timber walls
        drawRect(Color(0xFF3E2920), Offset(cabinBase.x, cabinBase.y - ch), Size(cw, ch))
        // Pitched roof draped with thick 3D fudgy snow
        val roof = Path().apply {
            moveTo(cabinBase.x - 4f * density, cabinBase.y - ch * 0.95f)
            lineTo(cabinBase.x + cw * 0.5f, cabinBase.y - ch * 1.72f)
            lineTo(cabinBase.x + cw + 4f * density, cabinBase.y - ch * 0.95f)
            close()
        }
        drawPath(roof, Color(0xFF241713))
        val roofSnow = Path().apply {
            moveTo(cabinBase.x - 4.5f * density, cabinBase.y - ch * 0.94f)
            lineTo(cabinBase.x + cw * 0.5f, cabinBase.y - ch * 1.78f)
            lineTo(cabinBase.x + cw + 4.5f * density, cabinBase.y - ch * 0.94f)
            lineTo(cabinBase.x + cw + 2.2f * density, cabinBase.y - ch * 0.82f)
            quadraticTo(cabinBase.x + cw * 0.5f, cabinBase.y - ch * 1.52f, cabinBase.x - 2.2f * density, cabinBase.y - ch * 0.82f)
            close()
        }
        drawPath(roofSnow, Brush.verticalGradient(listOf(Color(0xFFF6FBFE), Color(0xFFBFD7E6))))
        // Two tiny warm glowing hearth window panes
        drawRect(Color(0xFFFFD885), Offset(cabinBase.x + cw * 0.20f, cabinBase.y - ch * 0.66f), Size(5.5f * density, 5.5f * density))
        drawRect(Color(0xFFFFC966), Offset(cabinBase.x + cw * 0.58f, cabinBase.y - ch * 0.66f), Size(5.5f * density, 5.5f * density))

        // Foreground thick 3D fudgy snowdrift bank with luminous crest & cool shadow underside
        val nearHill = Path().apply {
            moveTo(0f, h * 0.90f)
            cubicTo(w * 0.26f, h * 0.94f, w * 0.58f, h * 0.855f, w, h * 0.905f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            nearHill,
            Brush.verticalGradient(
                0f to Color(0xBFEAF5FB),
                0.35f to Color(0x6BA9CADB),
                1f to Color(0x36496C7A),
                startY = h * 0.855f,
                endY = h
            )
        )
        val nearCrest = Path().apply {
            moveTo(0f, h * 0.90f)
            cubicTo(w * 0.26f, h * 0.94f, w * 0.58f, h * 0.855f, w, h * 0.905f)
        }
        drawPath(nearCrest, Color(0x88FFFFFF), style = Stroke(width = 1.8f * density))
    }
    onDrawBehind {
        drawImage(cachedBitmap, dstSize = IntSize(pixelWidth, pixelHeight))
    }
}
