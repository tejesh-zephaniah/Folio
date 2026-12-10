package io.github.tejesh_zephaniah.folio.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import kotlin.math.roundToInt

internal class GlassMenuHostState {
    var activeMenu by mutableStateOf<ActiveGlassMenu?>(null)
}

internal data class ActiveGlassMenu(
    val key: Any,
    val expanded: Boolean,
    val anchorCoords: LayoutCoordinates?,
    val offset: IntOffset,
    val transformOrigin: TransformOrigin,
    val onDismissRequest: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit
)

internal val LocalGlassMenuHost = staticCompositionLocalOf<GlassMenuHostState?> { null }

/**
 * Renders in-window Liquid Glass menus so they share the app window's Backdrop and
 * genuinely refract the book covers underneath them.
 */
@Composable
internal fun GlassMenuOverlayHost(
    hostState: GlassMenuHostState,
    modifier: Modifier = Modifier
) {
    val menu = hostState.activeMenu
    val visibility = remember(menu?.key) { MutableTransitionState(false) }
    visibility.targetState = menu?.expanded == true

    if (menu != null && (visibility.currentState || visibility.targetState)) {
        val density = LocalDensity.current
        var hostCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

        BackHandler(enabled = menu.expanded) {
            menu.onDismissRequest()
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { hostCoords = it }
        ) {
            // Outside-tap dismissal scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = menu.onDismissRequest
                    )
            )

            val menuWidthPx = with(density) { 224.dp.roundToPx() }
            val sideMarginPx = with(density) { 12.dp.roundToPx() }
            val menuOffset = remember(menu.anchorCoords, hostCoords, menu.offset) {
                val anchor = menu.anchorCoords
                val host = hostCoords
                if (anchor != null && anchor.isAttached && host != null && host.isAttached) {
                    val pos = host.localPositionOf(anchor, androidx.compose.ui.geometry.Offset.Zero)
                    val x = (pos.x + anchor.size.width - menuWidthPx + menu.offset.x)
                        .roundToInt()
                        .coerceIn(sideMarginPx, (host.size.width - menuWidthPx - sideMarginPx).coerceAtLeast(sideMarginPx))
                    val y = (pos.y + menu.offset.y).roundToInt().coerceAtLeast(0)
                    IntOffset(x, y)
                } else {
                    IntOffset(sideMarginPx, with(density) { 72.dp.roundToPx() })
                }
            }

            Box(modifier = Modifier.offset { menuOffset }) {
                AnimatedVisibility(
                    visibleState = visibility,
                    enter = scaleIn(
                        transformOrigin = menu.transformOrigin,
                        initialScale = 0.88f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(animationSpec = tween(120)),
                    exit = scaleOut(
                        transformOrigin = menu.transformOrigin,
                        targetScale = 0.92f,
                        animationSpec = tween(100)
                    ) + fadeOut(animationSpec = tween(100))
                ) {
                    LiquidMenuCard(
                        modifier = Modifier
                            .width(224.dp)
                            .padding(top = 6.dp),
                        content = menu.content
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidMenuCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val liquidBackdrop = LocalLiquidBackdrop.current
    val shape = RoundedCornerShape(22.dp)
    if (liquidBackdrop != null) {
        val colors = MaterialTheme.colorScheme
        val isLight = colors.background.luminance() >= 0.45f
        val surfaceColor = if (isLight) {
            colors.surface.copy(alpha = 0.68f)
        } else {
            colorLerp(colors.surface, Color.White, 0.14f).copy(alpha = 0.72f)
        }
        Box(
            modifier = modifier.drawBackdrop(
                backdrop = liquidBackdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(12f.dp.toPx())
                    lens(16f.dp.toPx(), 24f.dp.toPx(), chromaticAberration = true)
                },
                highlight = {
                    Highlight.Default.copy(
                        alpha = if (isLight) 0.36f else 0.22f,
                        width = 0.7.dp,
                        blurRadius = 0.9.dp
                    )
                },
                shadow = {
                    Shadow(radius = 12.dp, alpha = if (isLight) 0.14f else 0.32f)
                },
                onDrawSurface = { drawRect(surfaceColor) }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                content = content
            )
        }
    } else {
        GlassSurface(
            modifier = modifier,
            shape = shape,
            elevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                content = content
            )
        }
    }
}

/**
 * A bespoke Liquid Glass Menu that anchors to and naturally expands
 * directly from its triggering button.
 */
@Composable
fun GlassExpandedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset(0, 0),
    transformOrigin: TransformOrigin = TransformOrigin(0.92f, 0.05f),
    anchorCoords: LayoutCoordinates? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val host = LocalGlassMenuHost.current
    if (host != null) {
        val key = remember { Any() }
        if (expanded || host.activeMenu?.key === key) {
            host.activeMenu = ActiveGlassMenu(
                key = key,
                expanded = expanded,
                anchorCoords = anchorCoords,
                offset = offset,
                transformOrigin = transformOrigin,
                onDismissRequest = onDismissRequest,
                content = content
            )
        }
        DisposableEffect(key) {
            onDispose {
                if (host.activeMenu?.key === key) {
                    host.activeMenu = null
                }
            }
        }
        return
    }

    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    if (visibility.currentState || visibility.targetState) {
        Popup(
            alignment = Alignment.TopEnd,
            offset = offset,
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            AnimatedVisibility(
                visibleState = visibility,
                enter = scaleIn(
                    transformOrigin = transformOrigin,
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                ) + fadeIn(animationSpec = tween(110)),
                exit = scaleOut(
                    transformOrigin = transformOrigin,
                    targetScale = 0.95f,
                    animationSpec = tween(90)
                ) + fadeOut(animationSpec = tween(90))
            ) {
                LiquidMenuCard(
                    modifier = modifier
                        .width(220.dp)
                        .padding(top = 8.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun GlassMenuItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) FolioTheme.extendedColors.accent.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) FolioTheme.extendedColors.accent else FolioTheme.extendedColors.textPrimary,
            modifier = Modifier.weight(1f)
        )

        if (isSelected) {
            Spacer(modifier = Modifier.width(8.dp))
            FolioCheckmarkIcon(
                tint = FolioTheme.extendedColors.accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun GlassMenuSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = FolioTheme.extendedColors.textTertiary,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
}
