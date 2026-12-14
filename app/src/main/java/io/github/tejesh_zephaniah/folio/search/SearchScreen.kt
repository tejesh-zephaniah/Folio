package io.github.tejesh_zephaniah.folio.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioCloseIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioSearchIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassSurface
import io.github.tejesh_zephaniah.folio.core.designsystem.components.TactileBookCover
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.LiquidButton
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.GlassSearchSurface
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.collectAsState
import io.github.tejesh_zephaniah.folio.core.storage.BookRepository
import io.github.tejesh_zephaniah.folio.data.model.Book

@Composable
fun SearchScreen(
    onBookOpen: (Book) -> Unit,
    onBookOptions: (Book) -> Unit,
    onNavigateToExplore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember(context) { BookRepository.getInstance(context) }
    val allBooks by repository.books.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    val searchResults = remember(searchQuery, allBooks) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val q = searchQuery.trim().lowercase()
            allBooks.filter {
                it.title.lowercase().contains(q) ||
                it.author.lowercase().contains(q) ||
                it.genre.lowercase().contains(q)
            }
        }
    }

    data class AnnotationMatch(
        val id: String,
        val book: Book,
        val kind: String,
        val text: String
    )

    val allAnnotations by produceState<List<AnnotationMatch>>(emptyList(), allBooks) {
        val collected = mutableListOf<AnnotationMatch>()
        for (book in allBooks) {
            repository.getBookmarks(book.id).forEach { bm ->
                val label = bm.excerpt.ifBlank { bm.title.ifBlank { bm.chapter } }
                if (label.isNotBlank()) {
                    collected += AnnotationMatch(
                        id = "bm_${bm.id}",
                        book = book,
                        kind = "Bookmark · ${(bm.progression * 100).toInt()}%",
                        text = label
                    )
                }
            }
            repository.getHighlights(book.id).forEach { hl ->
                val snippet = runCatching {
                    org.json.JSONObject(hl.locatorJson)
                        .optJSONObject("text")
                        ?.optString("highlight")
                        ?.trim()
                }.getOrNull().orEmpty()
                if (snippet.isNotBlank()) {
                    collected += AnnotationMatch(
                        id = "hl_${hl.id}",
                        book = book,
                        kind = "Highlight",
                        text = snippet
                    )
                }
            }
        }
        value = collected
    }

    val annotationResults = remember(searchQuery, allAnnotations) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val q = searchQuery.trim().lowercase()
            allAnnotations.filter {
                it.text.lowercase().contains(q) || it.book.title.lowercase().contains(q)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.displayLarge,
                    color = FolioTheme.extendedColors.textPrimary
                )
            }

            // Dedicated Search Bar
            GlassSearchSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(50.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FolioSearchIcon(
                        tint = FolioTheme.extendedColors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search your library…",
                                color = FolioTheme.extendedColors.textSecondary,
                                fontSize = 15.sp
                            )
                        }

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = FolioTheme.extendedColors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(FolioTheme.extendedColors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnimatedVisibility(
                        visible = searchQuery.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = "" },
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

            val liquidBackdrop = LocalLiquidBackdrop.current
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val glassBorder = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
                    Color.Transparent,
                    Color.White.copy(alpha = if (isDark) 0.08f else 0.24f)
                )
            )
            val quickGenres = remember(allBooks) {
                allBooks.map { it.genre.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(8)
            }
            val suggestedBooks = remember(allBooks) {
                allBooks.take(6)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (searchQuery.isBlank()) {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (quickGenres.isNotEmpty()) {
                        item(key = "quick_genres") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "BROWSE BY GENRE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = FolioTheme.extendedColors.textSecondary
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(quickGenres, key = { it }) { genre ->
                                        if (liquidBackdrop != null) {
                                            LiquidButton(
                                                onClick = { searchQuery = genre },
                                                backdrop = liquidBackdrop,
                                                blurDp = 4f,
                                                refractionHeightDp = 7f,
                                                refractionAmountDp = 12f,
                                                surfaceColor = MaterialTheme.colorScheme.surface.copy(
                                                    alpha = if (isDark) 0.42f else 0.48f
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = genre,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = FolioTheme.extendedColors.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (suggestedBooks.isNotEmpty()) {
                        item(key = "quick_picks_header") {
                            Text(
                                text = "IN YOUR LIBRARY",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = FolioTheme.extendedColors.textSecondary
                            )
                        }
                        items(items = suggestedBooks, key = { "suggest_${it.id}" }) { book ->
                            SearchResultBookRow(
                                book = book,
                                glassBorder = glassBorder,
                                onBookOpen = onBookOpen,
                                onBookOptions = onBookOptions
                            )
                        }
                    } else {
                        item(key = "empty_library_explore") {
                            GlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, glassBorder, RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                elevation = 6.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Discover Books",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                        color = FolioTheme.extendedColors.textPrimary
                                    )
                                    Text(
                                        text = "Your library is empty. Head to Explore to find and download your first book.",
                                        fontSize = 13.5.sp,
                                        color = FolioTheme.extendedColors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    if (liquidBackdrop != null) {
                                        LiquidButton(
                                            onClick = onNavigateToExplore,
                                            backdrop = liquidBackdrop,
                                            tint = FolioTheme.extendedColors.accent.copy(alpha = 0.92f),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = "Explore →",
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (searchResults.isEmpty() && annotationResults.isEmpty()) {
                // Empty Results State
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, glassBorder, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        elevation = 6.dp
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No Books Found",
                                fontFamily = FontFamily.Serif,
                                fontSize = 20.sp,
                                color = FolioTheme.extendedColors.textPrimary
                            )
                            Text(
                                text = "No matches for \"$searchQuery\" in your library.",
                                fontSize = 14.sp,
                                color = FolioTheme.extendedColors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (liquidBackdrop != null) {
                                LiquidButton(
                                    onClick = onNavigateToExplore,
                                    backdrop = liquidBackdrop,
                                    tint = FolioTheme.extendedColors.accent.copy(alpha = 0.92f),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "Find on Explore →",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onNavigateToExplore,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FolioTheme.extendedColors.accent
                                    )
                                ) {
                                    Text("Find on Explore →", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                // Results List
                val totalCount = searchResults.size + annotationResults.size
                Text(
                    text = "$totalCount RESULT${if (totalCount > 1) "S" else ""}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = FolioTheme.extendedColors.textSecondary,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                )

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = searchResults,
                        key = { it.id }
                    ) { book ->
                        SearchResultBookRow(
                            book = book,
                            glassBorder = glassBorder,
                            onBookOpen = onBookOpen,
                            onBookOptions = onBookOptions
                        )
                    }

                    if (annotationResults.isNotEmpty()) {
                        item(key = "annotations_header") {
                            Text(
                                text = "BOOKMARKS & HIGHLIGHTS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = FolioTheme.extendedColors.textSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        items(
                            items = annotationResults,
                            key = { it.id }
                        ) { match ->
                            val cardShape = RoundedCornerShape(16.dp)
                            GlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .border(0.6.dp, glassBorder, cardShape)
                                    .clickable { onBookOpen(match.book) },
                                shape = cardShape,
                                elevation = 4.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${match.book.title} · ${match.kind}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FolioTheme.extendedColors.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = match.text,
                                        fontSize = 14.sp,
                                        color = FolioTheme.extendedColors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultBookRow(
    book: Book,
    glassBorder: Brush,
    onBookOpen: (Book) -> Unit,
    onBookOptions: (Book) -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    val liquidBackdrop = LocalLiquidBackdrop.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassBg = FolioTheme.extendedColors.glassBackground
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileBookCover(
                title = book.title,
                author = book.author,
                palette = book.palette,
                style = book.coverStyle,
                coverPath = book.coverPath,
                modifier = Modifier.width(56.dp),
                elevation = 6.dp
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = book.title,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = FolioTheme.extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = book.author,
                    fontSize = 13.5.sp,
                    color = FolioTheme.extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FolioTheme.extendedColors.accent.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = book.genre,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = FolioTheme.extendedColors.accent
                        )
                    }

                    if (book.currentPage > 0) {
                        Text(
                            text = "${book.progressPercentage}% read",
                            fontSize = 11.sp,
                            color = FolioTheme.extendedColors.textTertiary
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
                            alpha = if (isDark) 0.20f else 0.34f,
                            width = 0.65.dp,
                            blurRadius = 0.85.dp
                        )
                    },
                    shadow = {
                        Shadow(radius = 6.dp, alpha = if (isDark) 0.24f else 0.08f)
                    },
                    onDrawSurface = { drawRect(glassBg) }
                )
                .clip(cardShape)
                .combinedClickable(
                    onClick = { onBookOpen(book) },
                    onLongClick = { onBookOptions(book) },
                    onLongClickLabel = "Book options"
                )
        ) { rowContent() }
    } else {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .border(0.6.dp, glassBorder, cardShape)
                .combinedClickable(
                    onClick = { onBookOpen(book) },
                    onLongClick = { onBookOptions(book) },
                    onLongClickLabel = "Book options"
                ),
            shape = cardShape,
            elevation = 4.dp
        ) { rowContent() }
    }
}
