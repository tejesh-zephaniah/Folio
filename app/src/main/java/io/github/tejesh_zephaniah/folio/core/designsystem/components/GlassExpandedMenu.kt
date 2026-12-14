package io.github.tejesh_zephaniah.folio.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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

internal class GlassMenuScrubState {
    data class Entry(val bounds: Rect, val onClick: () -> Unit)
    val items = mutableStateMapOf<Any, Entry>()
    var menuCoords by mutableStateOf<LayoutCoordinates?>(null)
    var hoveredKey by mutableStateOf<Any?>(null)
    var isScrubbing by mutableStateOf(false)
    var pointerOffsetYFraction by mutableStateOf(0f)
}

private val LocalGlassMenuScrubState = staticCompositionLocalOf<GlassMenuScrubState?> { null }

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
    val scrubState = remember { GlassMenuScrubState() }
    val cardScale by animateFloatAsState(
        targetValue = if (scrubState.isScrubbing) 1.028f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "menu_card_scale"
    )
    val cardShiftY by animateFloatAsState(
        targetValue = if (scrubState.isScrubbing) scrubState.pointerOffsetYFraction * 10f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "menu_card_shift_y"
    )
    val animatedModifier = modifier.graphicsLayer {
        scaleX = cardScale
        scaleY = cardScale
        translationY = cardShiftY
    }

    if (liquidBackdrop != null) {
        val colors = MaterialTheme.colorScheme
        val isLight = colors.background.luminance() >= 0.45f
        val surfaceColor = if (isLight) {
            colors.surface.copy(alpha = 0.68f)
        } else {
            colorLerp(colors.surface, Color.White, 0.14f).copy(alpha = 0.72f)
        }
        Box(
            modifier = animatedModifier.drawBackdrop(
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
            LiquidMenuContent(scrubState = scrubState, content = content)
        }
    } else {
        GlassSurface(
            modifier = animatedModifier,
            shape = shape,
            elevation = 4.dp
        ) {
            LiquidMenuContent(scrubState = scrubState, content = content)
        }
    }
}

@Composable
private fun LiquidMenuContent(
    scrubState: GlassMenuScrubState,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isLight = MaterialTheme.colorScheme.background.luminance() >= 0.45f

    val hoveredEntry = scrubState.hoveredKey?.let { scrubState.items[it] }
    val pillAlpha by animateFloatAsState(
        targetValue = if (scrubState.isScrubbing && hoveredEntry != null) 1f else 0f,
        animationSpec = tween(110),
        label = "menu_scrub_alpha"
    )
    val targetTopDp = with(density) { (hoveredEntry?.bounds?.top ?: 0f).toDp() }
    val targetHeightDp = with(density) { (hoveredEntry?.bounds?.height ?: 0f).toDp() }
    val pillTopDp by animateDpAsState(
        targetValue = targetTopDp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "menu_scrub_top"
    )
    val pillHeightDp by animateDpAsState(
        targetValue = targetHeightDp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "menu_scrub_height"
    )

    CompositionLocalProvider(LocalGlassMenuScrubState provides scrubState) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp)
                .onGloballyPositioned { scrubState.menuCoords = it }
                .pointerInput(scrubState) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val startPos = down.position
                        var dragging = false

                        fun hitKey(x: Float, y: Float): Any? =
                            scrubState.items.entries.firstOrNull { (_, entry) ->
                                entry.bounds.contains(androidx.compose.ui.geometry.Offset(x, y))
                            }?.key

                        scrubState.hoveredKey = hitKey(startPos.x, startPos.y)
                        scrubState.isScrubbing = false

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (dragging) {
                                    change.consume()
                                    val selected = scrubState.hoveredKey?.let { scrubState.items[it] }
                                    scrubState.isScrubbing = false
                                    scrubState.hoveredKey = null
                                    scrubState.pointerOffsetYFraction = 0f
                                    selected?.onClick?.invoke()
                                } else {
                                    scrubState.isScrubbing = false
                                    scrubState.hoveredKey = null
                                    scrubState.pointerOffsetYFraction = 0f
                                }
                                break
                            }
                            val delta = (change.position - startPos).getDistance()
                            if (!dragging && delta > touchSlop) {
                                dragging = true
                                scrubState.isScrubbing = true
                            }
                            if (dragging) {
                                change.consume()
                                val halfHeight = (size.height / 2f).coerceAtLeast(1f)
                                scrubState.pointerOffsetYFraction =
                                    ((change.position.y - halfHeight) / halfHeight).coerceIn(-1f, 1f)
                                val nextKey = hitKey(change.position.x, change.position.y)
                                if (nextKey != scrubState.hoveredKey) {
                                    scrubState.hoveredKey = nextKey
                                    if (nextKey != null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            if (pillAlpha > 0.01f && pillHeightDp > 0.dp) {
                Box(
                    modifier = Modifier
                        .offset(y = pillTopDp)
                        .fillMaxWidth()
                        .height(pillHeightDp)
                        .graphicsLayer { alpha = pillAlpha }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isLight) Color.Black.copy(alpha = 0.08f)
                            else Color.White.copy(alpha = 0.14f)
                        )
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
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
    val scrubState = LocalGlassMenuScrubState.current
    val itemKey = remember { Any() }

    if (scrubState != null) {
        DisposableEffect(itemKey) {
            onDispose { scrubState.items.remove(itemKey) }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                if (scrubState != null) {
                    val parent = scrubState.menuCoords
                    val bounds = if (parent != null && parent.isAttached && coords.isAttached) {
                        val pos = parent.localPositionOf(coords, androidx.compose.ui.geometry.Offset.Zero)
                        Rect(
                            left = pos.x,
                            top = pos.y,
                            right = pos.x + coords.size.width.toFloat(),
                            bottom = pos.y + coords.size.height.toFloat()
                        )
                    } else {
                        coords.boundsInParent()
                    }
                    scrubState.items[itemKey] = GlassMenuScrubState.Entry(
                        bounds = bounds,
                        onClick = onClick
                    )
                }
            }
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
