package io.github.tejesh_zephaniah.folio.bookshelf.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tejesh_zephaniah.folio.bookshelf.BookshelfFilter
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioCloseIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioSearchIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.LiquidButton
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.GlassSearchSurface
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme

@Composable
fun SearchFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: BookshelfFilter,
    onFilterSelected: (BookshelfFilter) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = 20.dp
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clean Search Field
        GlassSearchSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FolioSearchIcon(
                    tint = FolioTheme.extendedColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                val fieldStyle = TextStyle(
                    color = FolioTheme.extendedColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = fieldStyle,
                    cursorBrush = SolidColor(FolioTheme.extendedColors.accent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search books, authors, genres...",
                                    style = fieldStyle.copy(color = FolioTheme.extendedColors.textSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onSearchQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        FolioCloseIcon(
                            tint = FolioTheme.extendedColors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        val liquidBackdrop = LocalLiquidBackdrop.current
        val colors = MaterialTheme.colorScheme
        val isLight = colors.background.luminance() >= 0.45f
        val chipBounds = remember { mutableStateMapOf<BookshelfFilter, Rect>() }
        val haptics = LocalHapticFeedback.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(selectedFilter) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val startPos = down.position
                        var dragging = false
                        var lastPicked = selectedFilter

                        fun hitFilter(x: Float, y: Float): BookshelfFilter? =
                            chipBounds.entries.firstOrNull { (_, r) -> r.contains(Offset(x, y)) }?.key

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (dragging) change.consume()
                                break
                            }
                            if (!dragging && (change.position - startPos).getDistance() > touchSlop) {
                                dragging = true
                            }
                            if (dragging) {
                                change.consume()
                                val hit = hitFilter(change.position.x, change.position.y)
                                if (hit != null && hit != lastPicked) {
                                    lastPicked = hit
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFilterSelected(hit)
                                }
                            }
                        }
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookshelfFilter.entries.forEach { filter ->
                val isSelected = filter == selectedFilter
                if (liquidBackdrop != null) {
                    val selectedTint = if (isLight) {
                        colorLerp(colors.primary, Color(0xFF281207), 0.55f)
                    } else {
                        colorLerp(colors.primary, Color.White, 0.55f)
                    }
                    LiquidButton(
                        onClick = { onFilterSelected(filter) },
                        backdrop = liquidBackdrop,
                        blurDp = 3f,
                        refractionHeightDp = 7f,
                        refractionAmountDp = 12f,
                        surfaceColor = if (isSelected) {
                            selectedTint.copy(alpha = if (isLight) 0.20f else 0.24f)
                        } else {
                            colors.surface.copy(alpha = if (isLight) 0.36f else 0.38f)
                        },
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
                        modifier = Modifier.onGloballyPositioned { chipBounds[filter] = it.boundsInParent() }
                    ) {
                        Text(
                            text = filter.displayName,
                            color = if (isSelected) {
                                if (isLight) colorLerp(colors.primary, Color(0xFF281207), 0.72f)
                                else Color.White
                            } else {
                                colors.onSurface
                            },
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                } else {
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.onBackground
                                else colors.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                onClick = { onFilterSelected(filter) }
                            )
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = filter.displayName,
                            color = if (isSelected) colors.background else colors.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
