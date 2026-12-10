package io.github.tejesh_zephaniah.folio.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioMoreDotsIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassCircleButton
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.LiquidButton
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import kotlin.math.roundToInt
import io.github.tejesh_zephaniah.folio.data.model.pagePercentage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderBottomBar(
    currentPage: Int,
    totalPages: Int,
    visible: Boolean,
    keepSliderSpace: Boolean = false,
    paginationStatus: String? = null,
    onOptionsClick: () -> Unit,
    onPageSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var scrubPage by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat().coerceIn(1f, maxOf(1, totalPages).toFloat())) }
    var pendingPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(currentPage) {
        pendingPage = null
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val liquidBackdrop = LocalLiquidBackdrop.current
            val cardShape = RoundedCornerShape(22.dp)
            val colors = MaterialTheme.colorScheme
            val isLight = colors.background.luminance() >= 0.45f
            val cardContent: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Interactive Scrubber Slider with breathing space (original Material design + Liquid Glass thumb)
                    if (totalPages > 1 || keepSliderSpace) {
                        val accentColor = FolioTheme.extendedColors.accent
                        val sliderColors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = FolioTheme.extendedColors.textSecondary.copy(alpha = 0.25f)
                        )
                        val sliderEnabled = paginationStatus == null && totalPages > 1
                        val sliderInteraction = remember { MutableInteractionSource() }
                        val isPressed by sliderInteraction.collectIsPressedAsState()
                        val isDragged by sliderInteraction.collectIsDraggedAsState()
                        val glassProgress by animateFloatAsState(
                            targetValue = if (isPressed || isDragged) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                            label = "SliderThumbGlass"
                        )
                        val displayedSliderValue = when {
                            isDragging -> scrubPage
                            pendingPage != null -> pendingPage!!.toFloat()
                            else -> currentPage.toFloat()
                        }.coerceIn(1f, maxOf(2, totalPages).toFloat())

                        Slider(
                            value = displayedSliderValue,
                            onValueChange = { newVal ->
                                isDragging = true
                                pendingPage = null
                                scrubPage = newVal
                            },
                            onValueChangeFinished = {
                                val target = scrubPage.roundToInt().coerceIn(1, totalPages)
                                isDragging = false
                                pendingPage = target
                                onPageSelected(target)
                            },
                            enabled = sliderEnabled,
                            valueRange = 1f..maxOf(2, totalPages).toFloat(),
                            interactionSource = sliderInteraction,
                            colors = sliderColors,
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(width = 4.dp, height = 24.dp)
                                        .graphicsLayer {
                                            scaleX = 1f + 1.15f * glassProgress
                                            scaleY = 1f + 0.45f * glassProgress
                                        }
                                        .shadow(
                                            elevation = (2 + 4 * glassProgress).dp,
                                            shape = CircleShape,
                                            clip = false
                                        )
                                        .clip(CircleShape)
                                        .background(
                                            accentColor.copy(
                                                alpha = (1f - 0.35f * glassProgress) * if (sliderEnabled) 1f else 0.45f
                                            )
                                        )
                                        .border(
                                            0.6.dp,
                                            Color.White.copy(alpha = 0.55f * glassProgress),
                                            CircleShape
                                        )
                                )
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    colors = sliderColors,
                                    enabled = sliderEnabled
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Page Indicator ("7 of 91") & Options button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Invisible placeholder to keep page indicator centered
                        Box(modifier = Modifier.size(36.dp))

                        val displayPage = when {
                            isDragging -> scrubPage.roundToInt()
                            pendingPage != null -> pendingPage!!
                            else -> currentPage
                        }.coerceIn(1, totalPages)
                        val percent = pagePercentage(displayPage, totalPages)

                        Text(
                            text = paginationStatus ?: "$displayPage of $totalPages ($percent%)",
                            color = FolioTheme.extendedColors.textPrimary.copy(alpha = 0.90f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        ReaderGlassIconButton(
                            onClick = onOptionsClick,
                            size = 36.dp
                        ) {
                            FolioMoreDotsIcon(
                                tint = FolioTheme.extendedColors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (liquidBackdrop != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 14.dp,
                            shape = cardShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.35f),
                            spotColor = Color.Black.copy(alpha = 0.45f)
                        )
                        .drawBackdrop(
                            backdrop = liquidBackdrop,
                            shape = { cardShape },
                            effects = {
                                vibrancy()
                                blur(10f.dp.toPx())
                                lens(10f.dp.toPx(), 16f.dp.toPx())
                            },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha = if (isLight) 0.32f else 0.18f,
                                    width = 0.7.dp,
                                    blurRadius = 0.9.dp
                                )
                            },
                            shadow = {
                                Shadow(radius = 18.dp, alpha = if (isLight) 0.24f else 0.42f)
                            },
                            onDrawSurface = {
                                drawRect(colors.surface.copy(alpha = if (isLight) 0.70f else 0.72f))
                            }
                        )
                ) {
                    cardContent()
                }
            } else {
                Surface(
                    shape = cardShape,
                    color = colors.surface.copy(alpha = 0.95f),
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    cardContent()
                }
            }
        }
    }
}
