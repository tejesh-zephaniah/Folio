package io.github.tejesh_zephaniah.folio.reader.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioCheckmarkIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassSurface
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.DampedDragAnimation
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.InteractiveHighlight
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import io.github.tejesh_zephaniah.folio.core.storage.ReaderThemeMode
import io.github.tejesh_zephaniah.folio.core.storage.readerTextScales
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

@Composable
fun ReaderThemeMenu(
    selectedTheme: ReaderThemeMode,
    onThemeSelected: (ReaderThemeMode) -> Unit,
    textStep: Int?,
    onTextStepChange: (Int) -> Unit,
    isPdfVerticalScroll: Boolean? = null,
    onPdfScrollDirectionChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val liquidBackdrop = LocalLiquidBackdrop.current
    val shape = RoundedCornerShape(20.dp)
    if (liquidBackdrop != null) {
        val colors = MaterialTheme.colorScheme
        val isLight = colors.background.luminance() >= 0.45f
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.30f),
                    spotColor = Color.Black.copy(alpha = 0.40f)
                )
                .drawBackdrop(
                    backdrop = liquidBackdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(11f.dp.toPx())
                        lens(10f.dp.toPx(), 14f.dp.toPx())
                    },
                    highlight = {
                        Highlight.Default.copy(
                            alpha = if (isLight) 0.32f else 0.18f,
                            width = 0.7.dp,
                            blurRadius = 0.9.dp
                        )
                    },
                    shadow = {
                        Shadow(radius = 14.dp, alpha = if (isLight) 0.14f else 0.30f)
                    },
                    onDrawSurface = {
                        drawRect(colors.surface.copy(alpha = if (isLight) 0.74f else 0.76f))
                    }
                )
        ) {
            ReaderThemeMenuContent(
                selectedTheme = selectedTheme,
                onThemeSelected = onThemeSelected,
                textStep = textStep,
                onTextStepChange = onTextStepChange,
                isPdfVerticalScroll = isPdfVerticalScroll,
                onPdfScrollDirectionChange = onPdfScrollDirectionChange
            )
        }
    } else {
        GlassSurface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = shape,
            elevation = 12.dp
        ) {
            ReaderThemeMenuContent(
                selectedTheme = selectedTheme,
                onThemeSelected = onThemeSelected,
                textStep = textStep,
                onTextStepChange = onTextStepChange,
                isPdfVerticalScroll = isPdfVerticalScroll,
                onPdfScrollDirectionChange = onPdfScrollDirectionChange
            )
        }
    }
}

@Composable
private fun ReaderThemeMenuContent(
    selectedTheme: ReaderThemeMode,
    onThemeSelected: (ReaderThemeMode) -> Unit,
    textStep: Int?,
    onTextStepChange: (Int) -> Unit,
    isPdfVerticalScroll: Boolean?,
    onPdfScrollDirectionChange: (Boolean) -> Unit
) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "READING APPEARANCE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = FolioTheme.extendedColors.textPrimary.copy(alpha = 0.75f)
                )

                Text(
                    text = selectedTheme.displayName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FolioTheme.extendedColors.accent
                )
            }

            if (textStep != null) {
                ReaderTextSizeControl(textStep, onTextStepChange)
            }
            if (isPdfVerticalScroll != null) {
                PdfScrollDirectionControl(
                    isVertical = isPdfVerticalScroll,
                    onChange = onPdfScrollDirectionChange
                )
            }

            // Theme Swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReaderThemeMode.entries.forEach { mode ->
                    val isSelected = mode == selectedTheme
                    val bgColor = Color(mode.backgroundArgb)
                    val textColor = Color(mode.textPrimaryArgb)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { onThemeSelected(mode) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(elevation = if (isSelected) 4.dp else 1.dp, shape = CircleShape)
                                .clip(CircleShape)
                                .background(bgColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) FolioTheme.extendedColors.accent else Color(0x33000000),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                FolioCheckmarkIcon(
                                    tint = if (mode == ReaderThemeMode.DARK) Color.White else FolioTheme.extendedColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "Aa",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textColor
                                )
                            }
                        }

                        Text(
                            text = mode.displayName,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = FolioTheme.extendedColors.textPrimary
                        )
                    }
                }
            }
        }
}

@Composable
private fun ReaderTextSizeControl(step: Int, onChange: (Int) -> Unit) {
    val ink = FolioTheme.extendedColors.textPrimary
    val accent = FolioTheme.extendedColors.accent
    val sizePercent = (readerTextScales[step] * 100).roundToInt()
    Column(
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = "Text size ${sizePercent}%" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(CircleShape)
                .background(ink.copy(alpha = 0.07f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val canDecrease = step > 0
            val canIncrease = step < readerTextScales.lastIndex
            Box(
                Modifier.weight(1f).fillMaxHeight().clickable(
                    enabled = canDecrease, role = Role.Button, onClickLabel = "Decrease text size"
                ) { onChange(step - 1) },
                contentAlignment = Alignment.Center
            ) {
                Text("A", color = ink.copy(alpha = if (canDecrease) 1f else 0.35f),
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(1.dp).height(24.dp).background(ink.copy(alpha = 0.15f)))
            Box(
                Modifier.weight(1f).fillMaxHeight().clickable(
                    enabled = canIncrease, role = Role.Button, onClickLabel = "Increase text size"
                ) { onChange(step + 1) },
                contentAlignment = Alignment.Center
            ) {
                Text("A", color = ink.copy(alpha = if (canIncrease) 1f else 0.35f),
                    fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            modifier = Modifier.height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            readerTextScales.indices.forEach { index ->
                val color = when {
                    index == step -> accent
                    index < step -> ink.copy(alpha = 0.72f)
                    else -> ink.copy(alpha = 0.22f)
                }
                Box(Modifier.size(if (index == step) 7.dp else 5.dp).background(color, CircleShape))
            }
        }
    }
}

@Composable
private fun PdfScrollDirectionControl(
    isVertical: Boolean,
    onChange: (Boolean) -> Unit
) {
    val ink = FolioTheme.extendedColors.textPrimary
    val accent = FolioTheme.extendedColors.accent
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() >= 0.45f
    val selectedIndex = if (isVertical) 1 else 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = "Page sliding ${if (isVertical) "Vertical" else "Horizontal"}" },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "PAGE SLIDING",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = ink.copy(alpha = 0.65f)
        )

        val liquidBackdrop = LocalLiquidBackdrop.current
        if (liquidBackdrop == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.07f))
                    .padding(3.dp)
            ) {
                listOf("Horizontal" to false, "Vertical" to true).forEach { (label, vertical) ->
                    val selected = isVertical == vertical
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable(role = Role.RadioButton) { onChange(vertical) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) accent else ink.copy(alpha = 0.72f)
                        )
                    }
                }
            }
            return@Column
        }

        val trackBackdrop = rememberLayerBackdrop()
        val trackColor = if (isLight) {
            colors.surface.copy(alpha = 0.36f)
        } else {
            colors.surface.copy(alpha = 0.42f)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val density = LocalDensity.current
            val tabWidth = with(density) { (constraints.maxWidth.toFloat() - 6f.dp.toPx()) / 2f }
            val offsetAnimation = remember { Animatable(0f) }
            val panelOffset by remember(density) {
                derivedStateOf {
                    val fraction = (offsetAnimation.value / constraints.maxWidth.coerceAtLeast(1))
                        .fastCoerceIn(-1f, 1f)
                    with(density) { 3f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
                }
            }
            val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
            val animationScope = rememberCoroutineScope()
            var hasDragged = remember { false }
            var totalDrag = remember { 0f }
            val touchSlop = LocalViewConfiguration.current.touchSlop

            val dampedDrag = remember(animationScope) {
                DampedDragAnimation(
                    animationScope = animationScope,
                    initialValue = selectedIndex.toFloat(),
                    valueRange = 0f..1f,
                    visibilityThreshold = 0.001f,
                    initialScale = 1f,
                    pressedScale = 1.14f,
                    onDragStarted = {
                        hasDragged = false
                        totalDrag = 0f
                    },
                    onDragStopped = {
                        if (hasDragged) {
                            val target = targetValue.fastRoundToInt().fastCoerceIn(0, 1)
                            onChange(target == 1)
                            animateToValue(target.toFloat())
                        }
                        hasDragged = false
                        totalDrag = 0f
                        animationScope.launch {
                            offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                        }
                    },
                    onDrag = { _, dragAmount ->
                        totalDrag += abs(dragAmount.x)
                        if (totalDrag > touchSlop) hasDragged = true
                        if (hasDragged) {
                            val nextVal = (targetValue + dragAmount.x / tabWidth.coerceAtLeast(1f) * if (isLtr) 1f else -1f)
                                .fastCoerceIn(0f, 1f)
                            updateValue(nextVal)
                            animationScope.launch {
                                offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                            }
                        }
                    }
                )
            }

            LaunchedEffect(selectedIndex) {
                if (dampedDrag.targetValue.fastRoundToInt() != selectedIndex) {
                    dampedDrag.animateToValue(selectedIndex.toFloat())
                }
            }

            val interactiveHighlight = remember(animationScope) {
                InteractiveHighlight(animationScope = animationScope)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .layerBackdrop(trackBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = liquidBackdrop,
                        shape = { CircleShape },
                        effects = {
                            val progress = dampedDrag.pressProgress
                            vibrancy()
                            blur(6f.dp.toPx())
                            lens(
                                12f.dp.toPx() * (0.4f + 0.6f * progress),
                                14f.dp.toPx() * (0.4f + 0.6f * progress)
                            )
                        },
                        highlight = {
                            Highlight.Default.copy(
                                alpha = if (isLight) 0.40f else 0.22f,
                                width = 0.7.dp,
                                blurRadius = 0.8.dp
                            )
                        },
                        onDrawSurface = { drawRect(trackColor) }
                    )
                    .then(interactiveHighlight.modifier)
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Horizontal" to false, "Vertical" to true).forEach { (label, vertical) ->
                    val selected = isVertical == vertical
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.RadioButton
                            ) { onChange(vertical) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) accent else ink.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            // Pure Kyant0 Liquid Glass draggable thumb lens
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .graphicsLayer {
                        translationX =
                            if (isLtr) dampedDrag.value * tabWidth + panelOffset
                            else size.width - (dampedDrag.value + 1f) * tabWidth + panelOffset
                    }
                    .then(interactiveHighlight.gestureModifier)
                    .then(dampedDrag.modifier)
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(liquidBackdrop, trackBackdrop),
                        shape = { CircleShape },
                        effects = {
                            val progress = dampedDrag.pressProgress
                            lens(
                                10f.dp.toPx() * (0.35f + 0.65f * progress),
                                14f.dp.toPx() * (0.35f + 0.65f * progress),
                                chromaticAberration = true
                            )
                        },
                        highlight = {
                            val progress = dampedDrag.pressProgress
                            Highlight.Default.copy(
                                alpha = if (isLight) 0.55f + 0.25f * progress else 0.30f + 0.25f * progress
                            )
                        },
                        shadow = {
                            val progress = dampedDrag.pressProgress
                            Shadow(radius = 8.dp, alpha = 0.16f + 0.22f * progress)
                        },
                        innerShadow = {
                            val progress = dampedDrag.pressProgress
                            InnerShadow(
                                radius = 6f.dp * (0.4f + 0.6f * progress),
                                alpha = 0.18f + 0.18f * progress
                            )
                        },
                        layerBlock = {
                            scaleX = dampedDrag.scaleX
                            scaleY = dampedDrag.scaleY
                            val velocity = dampedDrag.velocity / 14f
                            scaleX /= 1f - (velocity * 0.45f).fastCoerceIn(-0.12f, 0.12f)
                            scaleY *= 1f - (velocity * 0.18f).fastCoerceIn(-0.12f, 0.12f)
                        },
                        onDrawSurface = {
                            val progress = dampedDrag.pressProgress
                            drawRect(
                                Color.Black.copy(alpha = if (isLight) 0.05f else 0.18f),
                                alpha = 1f - progress
                            )
                            drawRect(Color.Black.copy(alpha = 0.02f * progress))
                        }
                    )
                    .height(38.dp)
                    .fillMaxWidth(0.5f)
            )
        }
    }
}
