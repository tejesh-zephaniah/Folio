package io.github.tejesh_zephaniah.folio.core.designsystem.effects

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.ceil

internal class GlassSource(val layer: GraphicsLayer) {
    var coordinates by mutableStateOf<LayoutCoordinates?>(null)
}

@Composable
internal fun rememberGlassSource(): GlassSource {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassSource(layer) }
}

internal val LocalSearchGlassSource = staticCompositionLocalOf<GlassSource?> { null }
internal val LocalLiquidBackdrop = staticCompositionLocalOf<Backdrop?> { null }

private data class GlassEffectKey(
    val size: IntSize,
    val density: Float,
    val blurRadius: Float,
    val dark: Boolean,
    val lens: Boolean,
    val cornerRadius: Float
)

private val glassEffects = LruCache<GlassEffectKey, androidx.compose.ui.graphics.RenderEffect>(24)

internal fun Modifier.captureGlassSource(source: GlassSource): Modifier {
    if (Build.VERSION.SDK_INT < 31) return this
    return onGloballyPositioned { source.coordinates = it }.drawWithContent {
        source.layer.record { this@drawWithContent.drawContent() }
        drawLayer(source.layer)
    }
}

@Composable
internal fun rememberGlassRim(): Brush {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    return remember(dark) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.34f else 0.86f),
            0.50f to Color.White.copy(alpha = if (dark) 0.09f else 0.34f),
            1f to Color.Black.copy(alpha = if (dark) 0.60f else 0.16f)
        )
    }
}

@Composable
internal fun GlassSearchSurface(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    val liquidBackdrop = LocalLiquidBackdrop.current
    if (liquidBackdrop != null) {
        val colors = MaterialTheme.colorScheme
        val isLight = colors.background.luminance() >= 0.45f
        val surfaceColor = if (isLight) {
            colors.surface.copy(alpha = 0.44f)
        } else {
            colorLerp(colors.surface, Color.White, 0.14f).copy(alpha = 0.46f)
        }
        Box(
            modifier.drawBackdrop(
                backdrop = liquidBackdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(5f.dp.toPx())
                    lens(10f.dp.toPx(), 16f.dp.toPx())
                },
                highlight = {
                    Highlight.Default.copy(
                        alpha = if (isLight) 0.28f else 0.16f,
                        width = 0.65.dp,
                        blurRadius = 0.8.dp
                    )
                },
                shadow = {
                    Shadow(radius = 3.dp, alpha = if (isLight) 0.08f else 0.20f)
                },
                onDrawSurface = { drawRect(surfaceColor) }
            )
        ) {
            content()
        }
        return
    }
    val source = LocalSearchGlassSource.current
    val rim = rememberGlassRim()
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(modifier.onGloballyPositioned { coordinates = it }) {
        GlassBackdrop(
            source = source,
            targetCoordinates = { coordinates },
            cornerRadius = corner,
            modifier = Modifier.matchParentSize().shadow(1.dp, shape).clip(shape).border(1.dp, rim, shape)
        )
        content()
    }
}

@Composable
internal fun GlassBackdrop(
    source: GlassSource?,
    targetCoordinates: () -> LayoutCoordinates?,
    modifier: Modifier = Modifier,
    sampleOffset: () -> Offset = { Offset.Zero },
    isLens: Boolean = false,
    cornerRadius: Dp = Dp.Unspecified
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.45f
    val crop = rememberGraphicsLayer()
    val fallback = if (isLens || cornerRadius != Dp.Unspecified) colors.surfaceVariant else colors.surface

    Box(modifier.drawWithCache {
        val downsample = if (Build.VERSION.SDK_INT >= 33) (if (isLens) 0.55f else 0.45f) else 0.5f
        val cropSize = IntSize(ceil(size.width * downsample).toInt(), ceil(size.height * downsample).toInt())
        if (source != null && Build.VERSION.SDK_INT >= 31 && cropSize.width > 0 && cropSize.height > 0) {
            val sampleDensity = density * downsample
            val blurRadius = (if (isLens) 4f else 12f) * sampleDensity
            val radius = if (cornerRadius == Dp.Unspecified) cropSize.height * 0.5f
                else cornerRadius.toPx() * downsample
            val key = GlassEffectKey(cropSize, sampleDensity, blurRadius, dark, isLens, radius)
            crop.renderEffect = glassEffects.get(key) ?: run {
                val effect = if (Build.VERSION.SDK_INT >= 33) {
                    glassOptics(cropSize, sampleDensity, blurRadius, dark, isLens, radius)
                } else {
                    contrastBlur(blurRadius, dark)
                }
                effect.asComposeRenderEffect().also { glassEffects.put(key, it) }
            }
            crop.clip = true
        }
        onDrawBehind {
            val sourceCoordinates = source?.coordinates
            val target = targetCoordinates()
            if (Build.VERSION.SDK_INT >= 31 && source != null && sourceCoordinates?.isAttached == true &&
                target?.isAttached == true && cropSize.width > 0 && cropSize.height > 0
            ) {
                val origin = sourceCoordinates.localPositionOf(target, sampleOffset())
                crop.record(size = cropSize) {
                    scale(downsample, pivot = Offset.Zero) {
                        translate(-origin.x, -origin.y) { drawLayer(source.layer) }
                    }
                }
                scale(1f / downsample, pivot = Offset.Zero) { drawLayer(crop) }
            } else {
                drawRect(fallback)
            }
        }
    })
}

@RequiresApi(31)
private fun contrastBlur(radius: Float, dark: Boolean): RenderEffect {
    val offset = if (dark) 0f else 168f
    val matrix = ColorMatrix(floatArrayOf(
        0.34f, 0f, 0f, 0f, offset,
        0f, 0.34f, 0f, 0f, offset,
        0f, 0f, 0.34f, 0f, offset,
        0f, 0f, 0f, 1f, 0f
    ))
    return RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix), frost(radius))
}

@RequiresApi(31)
private fun frost(radius: Float) = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)

@RequiresApi(33)
private fun glassOptics(
    size: IntSize,
    density: Float,
    blurRadius: Float,
    dark: Boolean,
    isLens: Boolean,
    radius: Float
): RenderEffect {
    val shader = RuntimeShader(
        """
        uniform shader backdrop;
        uniform float2 bounds;
        uniform float density;
        uniform float dark;
        uniform float lens;
        uniform float radius;
        uniform float frostRadius;

        half4 sampleAt(float2 pixel) {
            return backdrop.eval(clamp(pixel, float2(0.5), bounds - 0.5));
        }

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + r;
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        half4 main(float2 pixel) {
            float2 halfBounds = bounds * 0.5;
            float2 fromCenter = pixel - halfBounds;
            float dist = sdRoundedBox(fromCenter, halfBounds, radius);
            float distanceToRim = max(-dist, 0.0);

            float2 inner = abs(fromCenter) - (halfBounds - radius);
            float2 rim = sign(fromCenter) * max(inner, float2(0.0));
            float rimLen = max(length(rim), 1.0);
            float2 rimDir = rim / rimLen;

            float bevelWidth = mix(8.0, 13.0, lens) * density;
            float bevel = 1.0 - smoothstep(0.0, bevelWidth, distanceToRim);
            float rimCurve = bevel * bevel;

            // Restrained 3D lens edge refraction + subtle center magnification
            float rimStrength = mix(3.5, 9.5, lens) * density;
            float2 opticalOffset = rimDir * rimCurve * rimStrength;

            float2 scaledLens = fromCenter / max(halfBounds, float2(1.0));
            float focus = 1.0 - smoothstep(0.45, 1.04, length(scaledLens));
            opticalOffset -= fromCenter * focus * lens * 0.16;

            // Subtle, background-derived chromatic dispersion along the curved bevel
            float dispersion = rimCurve * mix(0.08, 0.30, lens);
            float2 dispVec = rimDir * dispersion * (5.0 * density);

            float2 pointG = pixel + opticalOffset;
            float2 pointR = pointG + dispVec;
            float2 pointB = pointG - dispVec;

            // Lens center stays clear; outer bar is softly frosted
            float blurScale = mix(0.65, 0.18 + 0.35 * bevel, lens);
            float x = frostRadius * blurScale;
            float y = x * 0.75;
            half4 centerG = sampleAt(pointG);
            half4 frosted = centerG * 0.25;
            frosted += (sampleAt(pointG + float2(x, 0.0)) + sampleAt(pointG - float2(x, 0.0))
                      + sampleAt(pointG + float2(0.0, y)) + sampleAt(pointG - float2(0.0, y))) * 0.125;
            frosted += (sampleAt(pointG + float2(x, y)) + sampleAt(pointG + float2(-x, y))
                      + sampleAt(pointG + float2(x, -y)) + sampleAt(pointG - float2(x, y))) * 0.0625;

            if (dispersion > 0.002) {
                half rChan = sampleAt(pointR).r;
                half bChan = sampleAt(pointB).b;
                frosted.r = mix(frosted.r, rChan, half(clamp(dispersion * 1.1, 0.0, 0.65)));
                frosted.b = mix(frosted.b, bChan, half(clamp(dispersion * 1.1, 0.0, 0.65)));
            }

            float brightness = dot(float3(frosted.rgb), float3(0.2126, 0.7152, 0.0722));

            // Compress only the brightness range that competes with the theme's label ink.
            float level = mix(1.0 - brightness, brightness, dark);
            float excess = max(level - 0.22, 0.0);
            float compressed = min(level, 0.22) + 0.16 * excess / (excess + 0.16);
            float correction = ((level - compressed) / max(level, 0.001)) * (1.0 - rimCurve * 0.45 * lens);
            frosted.rgb = mix(frosted.rgb, half3(1.0 - dark) * frosted.a, half(correction));

            // Restrained Fresnel specular rim highlight for natural glass curvature
            float topSpecular = bevel * clamp(-fromCenter.y / max(halfBounds.y, 1.0), 0.0, 1.0);
            float bottomSpecular = bevel * clamp(fromCenter.y / max(halfBounds.y, 1.0), 0.0, 1.0);
            float rimGlow = rimCurve * mix(0.05, 0.12, lens)
                          + topSpecular * mix(0.08, 0.18, lens)
                          + bottomSpecular * mix(0.02, 0.07, lens);
            frosted.rgb += half3(rimGlow * mix(1.0, 0.75, dark)) * frosted.a;
            return frosted;
        }
        """.trimIndent()
    ).apply {
        setFloatUniform("bounds", size.width.toFloat(), size.height.toFloat())
        setFloatUniform("density", density)
        setFloatUniform("dark", if (dark) 1f else 0f)
        setFloatUniform("lens", if (isLens) 1f else 0f)
        setFloatUniform("radius", radius)
        setFloatUniform("frostRadius", blurRadius)
    }
    return RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
}
