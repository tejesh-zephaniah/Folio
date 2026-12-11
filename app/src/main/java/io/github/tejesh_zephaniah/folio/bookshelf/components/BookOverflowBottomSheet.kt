package io.github.tejesh_zephaniah.folio.bookshelf.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import io.github.tejesh_zephaniah.folio.data.model.Book
import io.github.tejesh_zephaniah.folio.reader.components.LiquidReaderSheet

@Composable
fun BookOverflowBottomSheet(
    book: Book?,
    onDismiss: () -> Unit,
    onRenameClick: (Book) -> Unit,
    onToggleReadStatus: (Book) -> Unit,
    onRemoveClick: (Book) -> Unit,
    modifier: Modifier = Modifier
) {
    var displayedBook by remember { mutableStateOf(book) }
    if (book != null) displayedBook = book
    val activeBook = displayedBook ?: return

    LiquidReaderSheet(
        visible = book != null,
        onDismiss = onDismiss,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Book Title Header
            Text(
                text = activeBook.title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = FolioTheme.extendedColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = activeBook.author,
                fontSize = 13.sp,
                color = FolioTheme.extendedColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = FolioTheme.extendedColors.glassBorderEnd)
            Spacer(modifier = Modifier.height(8.dp))

            val haptics = LocalHapticFeedback.current
            val density = LocalDensity.current
            val isLight = MaterialTheme.colorScheme.background.luminance() >= 0.45f
            val itemBounds = remember { mutableStateMapOf<Int, Rect>() }
            var hoveredIndex by remember { mutableStateOf<Int?>(null) }
            var isScrubbing by remember { mutableStateOf(false) }

            val readToggleText = if (activeBook.isFinished) "Mark as unread" else "Mark as read"
            val actions = listOf<() -> Unit>(
                { onDismiss(); onRenameClick(activeBook) },
                { onDismiss(); onToggleReadStatus(activeBook) },
                { onDismiss(); onRemoveClick(activeBook) }
            )

            val hoveredBounds = hoveredIndex?.let { itemBounds[it] }
            val pillAlpha by animateFloatAsState(
                targetValue = if (isScrubbing && hoveredBounds != null) 1f else 0f,
                animationSpec = tween(110),
                label = "sheet_scrub_alpha"
            )
            val pillTopDp by animateDpAsState(
                targetValue = with(density) { (hoveredBounds?.top ?: 0f).toDp() },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "sheet_scrub_top"
            )
            val pillHeightDp by animateDpAsState(
                targetValue = with(density) { (hoveredBounds?.height ?: 0f).toDp() },
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                label = "sheet_scrub_height"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(activeBook.id, activeBook.isFinished) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val startPos = down.position
                            var dragging = false

                            fun hitIndex(x: Float, y: Float): Int? =
                                itemBounds.entries.firstOrNull { (_, r) -> r.contains(Offset(x, y)) }?.key

                            hoveredIndex = hitIndex(startPos.x, startPos.y)
                            isScrubbing = false

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (dragging) {
                                        change.consume()
                                        val selectedIdx = hoveredIndex
                                        isScrubbing = false
                                        hoveredIndex = null
                                        if (selectedIdx != null && selectedIdx in actions.indices) {
                                            actions[selectedIdx]()
                                        }
                                    } else {
                                        isScrubbing = false
                                        hoveredIndex = null
                                    }
                                    break
                                }
                                if (!dragging && (change.position - startPos).getDistance() > touchSlop) {
                                    dragging = true
                                    isScrubbing = true
                                }
                                if (dragging) {
                                    change.consume()
                                    val nextIdx = hitIndex(change.position.x, change.position.y)
                                    if (nextIdx != hoveredIndex) {
                                        hoveredIndex = nextIdx
                                        if (nextIdx != null) {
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isLight) Color.Black.copy(alpha = 0.07f)
                                else Color.White.copy(alpha = 0.13f)
                            )
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Option 1: Rename
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { itemBounds[0] = it.boundsInParent() }
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = actions[0])
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rename",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = FolioTheme.extendedColors.textPrimary
                        )
                    }

                    // Option 2: Mark as read / Mark as unread
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { itemBounds[1] = it.boundsInParent() }
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = actions[1])
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = readToggleText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = FolioTheme.extendedColors.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { itemBounds[2] = it.boundsInParent() }
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = actions[2])
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Remove Book",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
