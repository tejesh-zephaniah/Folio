package io.github.tejesh_zephaniah.folio.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.github.tejesh_zephaniah.folio.core.designsystem.components.ChristmasBookCoverHost
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioBookBadgeIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioLibraryIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassExpandedMenu
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassMenuItem
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassMenuSectionHeader
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassSurface
import io.github.tejesh_zephaniah.folio.core.designsystem.components.TactileBookCover
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.LiquidButton
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.LocalShowChristmasEffects
import io.github.tejesh_zephaniah.folio.core.storage.AppThemeMode
import io.github.tejesh_zephaniah.folio.data.model.Book

@Composable
fun HomeScreen(
    continueReadingBook: Book?,
    recentlyReadBooks: List<Book>,
    onBookOpen: (Book) -> Unit,
    onBookOptions: (Book) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToExplore: () -> Unit,
    appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onAppThemeChange: (AppThemeMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val liquidBackdrop = LocalLiquidBackdrop.current
    val fallbackBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
            Color.Transparent,
            Color.White.copy(alpha = if (isDark) 0.08f else 0.24f)
        )
    )
    val glassBg = FolioTheme.extendedColors.glassBackground

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp) // Clear bottom pill bar
        ) {
            // Screen Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Home",
                    style = MaterialTheme.typography.displayLarge,
                    color = FolioTheme.extendedColors.textPrimary
                )

                var isThemeMenuExpanded by remember { mutableStateOf(false) }
                var themeAnchorCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                val iconTint = FolioTheme.extendedColors.textPrimary
                Box(modifier = Modifier.onGloballyPositioned { themeAnchorCoords = it }) {
                    if (liquidBackdrop != null) {
                        LiquidButton(
                            onClick = { isThemeMenuExpanded = !isThemeMenuExpanded },
                            backdrop = liquidBackdrop,
                            blurDp = 4f,
                            refractionHeightDp = 7f,
                            refractionAmountDp = 12f,
                            surfaceColor = MaterialTheme.colorScheme.surface.copy(
                                alpha = if (isDark) 0.44f else 0.52f
                            ),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val r = size.minDimension * 0.42f
                                drawCircle(
                                    color = iconTint,
                                    radius = r,
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                                drawArc(
                                    color = iconTint,
                                    startAngle = -90f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(center.x - r, center.y - r),
                                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f)
                                )
                            }
                        }
                    }

                    GlassExpandedMenu(
                        expanded = isThemeMenuExpanded,
                        onDismissRequest = { isThemeMenuExpanded = false },
                        anchorCoords = themeAnchorCoords,
                        offset = IntOffset(0, 12)
                    ) {
                        GlassMenuSectionHeader("THEME")
                        listOf(
                            AppThemeMode.SYSTEM to "System Default",
                            AppThemeMode.LIGHT to "Light",
                            AppThemeMode.DARK to "Dark",
                            AppThemeMode.BLUSH_BLOOM to "Blush Bloom",
                            AppThemeMode.WALNUT_LIBRARY to "Walnut Library",
                            AppThemeMode.COPPER_HORIZON to "Copper Horizon",
                            AppThemeMode.CHRISTMAS to "Winterland"
                        ).forEach { (mode, label) ->
                            GlassMenuItem(
                                text = label,
                                isSelected = appThemeMode == mode,
                                onClick = {
                                    onAppThemeChange(mode)
                                    isThemeMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (continueReadingBook != null) {
                // Continue Reading Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CONTINUE READING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = FolioTheme.extendedColors.textSecondary
                    )

                    // Hero Card
                    val heroShape = RoundedCornerShape(20.dp)
                    val heroClickMod = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .combinedClickable(
                            onClick = { onBookOpen(continueReadingBook) },
                            onLongClick = { onBookOptions(continueReadingBook) },
                            onLongClickLabel = "Book options"
                        )
                    val heroContainer: @Composable (@Composable () -> Unit) -> Unit = { body ->
                        if (liquidBackdrop != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBackdrop(
                                        backdrop = liquidBackdrop,
                                        shape = { heroShape },
                                        effects = {},
                                        highlight = {
                                            Highlight.Default.copy(
                                                alpha = if (isDark) 0.22f else 0.36f,
                                                width = 0.65.dp,
                                                blurRadius = 0.85.dp
                                            )
                                        },
                                        shadow = {
                                            Shadow(radius = 8.dp, alpha = if (isDark) 0.28f else 0.10f)
                                        },
                                        onDrawSurface = { drawRect(glassBg) }
                                    )
                                    .then(heroClickMod)
                            ) { body() }
                        } else {
                            GlassSurface(
                                modifier = heroClickMod.border(0.65.dp, fallbackBorder, heroShape),
                                shape = heroShape,
                                elevation = 8.dp
                            ) { body() }
                        }
                    }
                    heroContainer {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tactile Cover
                            TactileBookCover(
                                title = continueReadingBook.title,
                                author = continueReadingBook.author,
                                palette = continueReadingBook.palette,
                                style = continueReadingBook.coverStyle,
                                coverPath = continueReadingBook.coverPath,
                                modifier = Modifier.width(96.dp),
                                elevation = 8.dp
                            )

                            Spacer(modifier = Modifier.width(18.dp))

                            // Details & Progress
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = continueReadingBook.title,
                                    fontSize = 19.sp,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    color = FolioTheme.extendedColors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = continueReadingBook.author,
                                    fontSize = 14.sp,
                                    color = FolioTheme.extendedColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Progress row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${continueReadingBook.progressPercentage}% done",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FolioTheme.extendedColors.accent
                                    )

                                    Text(
                                        text = "Page ${continueReadingBook.currentPage} of ${continueReadingBook.totalPages}",
                                        fontSize = 12.sp,
                                        color = FolioTheme.extendedColors.textTertiary
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Progress bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(FolioTheme.extendedColors.textTertiary.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((continueReadingBook.progressPercentage / 100f).coerceIn(0.05f, 1f))
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(FolioTheme.extendedColors.accent)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Resume Action Pill
                                if (liquidBackdrop != null) {
                                    LiquidButton(
                                        onClick = { onBookOpen(continueReadingBook) },
                                        backdrop = liquidBackdrop,
                                        tint = FolioTheme.extendedColors.accent,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "Resume",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                } else {
                                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val liquidBackdrop = LocalLiquidBackdrop.current
    val fallbackBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
            Color.Transparent,
            Color.White.copy(alpha = if (isDark) 0.08f else 0.24f)
        )
    )
    val glassBg = FolioTheme.extendedColors.glassBackground

    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(FolioTheme.extendedColors.textPrimary)
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Resume",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FolioTheme.extendedColors.glassBackground
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                ExploreSpotlightSection(
                    fallbackBorder = fallbackBorder,
                    isDark = isDark,
                    onNavigateToExplore = onNavigateToExplore
                )

                // Recently Read Section
                if (recentlyReadBooks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "RECENTLY READ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = FolioTheme.extendedColors.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(
                                items = recentlyReadBooks,
                                key = { it.id }
                            ) { book ->
                                Column(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .combinedClickable(
                                            onClick = { onBookOpen(book) },
                                            onLongClick = { onBookOptions(book) },
                                            onLongClickLabel = "Book options"
                                        ),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    ChristmasBookCoverHost(
                                        book = book,
                                        isNew = false,
                                        enabled = LocalShowChristmasEffects.current,
                                        interceptOpen = true,
                                        onOpen = { onBookOpen(book) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { effectiveClick ->
                                        TactileBookCover(
                                            title = book.title,
                                            author = book.author,
                                            palette = book.palette,
                                            style = book.coverStyle,
                                            coverPath = book.coverPath,
                                            modifier = Modifier.fillMaxWidth(),
                                            elevation = 8.dp,
                                            onClick = effectiveClick,
                                            onLongClick = { onBookOptions(book) }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = book.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FolioTheme.extendedColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = "${book.progressPercentage}% complete",
                                        fontSize = 11.5.sp,
                                        color = FolioTheme.extendedColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Empty Reading History State
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val liquidBackdrop = LocalLiquidBackdrop.current
    val fallbackBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
            Color.Transparent,
            Color.White.copy(alpha = if (isDark) 0.08f else 0.24f)
        )
    )
    val glassBg = FolioTheme.extendedColors.glassBackground

    Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val liquidBackdrop = LocalLiquidBackdrop.current
    val fallbackBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
            Color.Transparent,
            Color.White.copy(alpha = if (isDark) 0.08f else 0.24f)
        )
    )
    val glassBg = FolioTheme.extendedColors.glassBackground

    Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            FolioLibraryIcon(
                                tint = FolioTheme.extendedColors.accent,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = "Your Reading Journey Starts Here",
                            style = MaterialTheme.typography.titleLarge,
                            color = FolioTheme.extendedColors.textPrimary
                        )

                        Text(
                            text = "Explore your library and pick your first book to begin reading.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FolioTheme.extendedColors.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = onNavigateToLibrary,
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FolioTheme.extendedColors.accent
                            )
                        ) {
                            Text(
                                text = "Browse Library",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                ExploreSpotlightSection(
                    fallbackBorder = fallbackBorder,
                    isDark = isDark,
                    onNavigateToExplore = onNavigateToExplore
                )
            }
        }
    }
}

@Composable
private fun ExploreSpotlightSection(
    fallbackBorder: Brush,
    isDark: Boolean,
    onNavigateToExplore: () -> Unit
) {
    val accent = FolioTheme.extendedColors.accent
    val cardShape = RoundedCornerShape(20.dp)
    val liquidBackdrop = LocalLiquidBackdrop.current
    val glassBg = FolioTheme.extendedColors.glassBackground
    val ambientGlow = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = if (isDark) 0.16f else 0.11f),
            Color.Transparent,
            accent.copy(alpha = if (isDark) 0.08f else 0.05f)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "EXPLORE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = FolioTheme.extendedColors.textSecondary
        )

        val cardBody: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ambientGlow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (isDark) 0.24f else 0.14f))
                            .border(0.6.dp, fallbackBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        FolioBookBadgeIcon(
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Discover New Books",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FolioTheme.extendedColors.textPrimary
                        )
                        Text(
                            text = "Browse, preview & add straight to your library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioTheme.extendedColors.textSecondary
                        )
                    }

                    if (liquidBackdrop != null) {
                        LiquidButton(
                            onClick = onNavigateToExplore,
                            backdrop = liquidBackdrop,
                            tint = accent.copy(alpha = 0.92f),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Explore →",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Button(
                            onClick = onNavigateToExplore,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Explore →",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (liquidBackdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBackdrop(
                        backdrop = liquidBackdrop,
                        shape = { cardShape },
                        effects = {},
                        highlight = {
                            Highlight.Default.copy(
                                alpha = if (isDark) 0.22f else 0.36f,
                                width = 0.65.dp,
                                blurRadius = 0.85.dp
                            )
                        },
                        shadow = {
                            Shadow(radius = 8.dp, alpha = if (isDark) 0.28f else 0.10f)
                        },
                        onDrawSurface = { drawRect(glassBg) }
                    )
                    .clip(cardShape)
                    .combinedClickable(onClick = onNavigateToExplore)
            ) { cardBody() }
        } else {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(0.65.dp, fallbackBorder, cardShape)
                    .combinedClickable(onClick = onNavigateToExplore),
                shape = cardShape,
                elevation = 8.dp
            ) { cardBody() }
        }
    }
}
