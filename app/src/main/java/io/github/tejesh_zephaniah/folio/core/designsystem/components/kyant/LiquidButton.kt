package io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.github.tejesh_zephaniah.folio.core.designsystem.components.ChristmasButtonSnowOverlay
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.LocalShowChristmasEffects
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

@Composable
internal fun LiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    isInteractive: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    blurDp: Float = 4f,
    refractionHeightDp: Float = 10f,
    refractionAmountDp: Float = 18f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable RowScope.() -> Unit
) {
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() >= 0.45f
    val defaultSurface = if (isLight) {
        Color.White.copy(alpha = 0.60f)
    } else {
        colorLerp(colors.surface, Color.White, 0.14f).copy(alpha = 0.44f)
    }
    val resolvedSurface = if (surfaceColor.isSpecified) surfaceColor else defaultSurface
    val isChristmas = LocalShowChristmasEffects.current

    val buttonContent: @Composable (Modifier) -> Unit = { rowMod ->
        Row(
            rowMod
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(blurDp.dp.toPx())
                        lens(refractionHeightDp.dp.toPx(), refractionAmountDp.dp.toPx())
                    },
                    highlight = {
                        Highlight.Default.copy(
                            alpha = if (isLight) 0.48f else 0.18f,
                            width = 0.75.dp,
                            blurRadius = 0.8.dp
                        )
                    },
                    shadow = {
                        Shadow(radius = 4.dp, alpha = if (isLight) 0.12f else 0.22f)
                    },
                    layerBlock = if (isInteractive) {
                        {
                            val width = size.width
                            val height = size.height
                            val progress = interactiveHighlight.pressProgress
                            val scale = lerp(1f, 1f + 3f.dp.toPx() / height.coerceAtLeast(1f), progress)

                            val maxOffset = size.minDimension
                            val initialDerivative = 0.05f
                            val offset = interactiveHighlight.offset
                            translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset.coerceAtLeast(1f))
                            translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset.coerceAtLeast(1f))

                            val maxDragScale = 3f.dp.toPx() / height.coerceAtLeast(1f)
                            val offsetAngle = atan2(offset.y, offset.x)
                            scaleX = scale +
                                maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) *
                                (width / height.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                            scaleY = scale +
                                maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) *
                                (height / width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                        }
                    } else {
                        null
                    },
                    onDrawSurface = {
                        if (tint.isSpecified) {
                            drawRect(tint, blendMode = BlendMode.Hue)
                            drawRect(tint.copy(alpha = 0.82f))
                        } else {
                            drawRect(resolvedSurface)
                        }
                    }
                )
                .clickable(
                    interactionSource = null,
                    indication = if (isInteractive) null else LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick
                )
                .then(
                    if (isInteractive) {
                        Modifier
                            .then(interactiveHighlight.modifier)
                            .then(interactiveHighlight.gestureModifier)
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }

    if (isChristmas) {
        var pressTick by remember { mutableIntStateOf(0) }
        Box(
            modifier = modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressTick++
                }
            },
            propagateMinConstraints = true
        ) {
            buttonContent(Modifier)
            ChristmasButtonSnowOverlay(
                pressTick = pressTick,
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(10f)
            )
        }
    } else {
        buttonContent(modifier)
    }
}
