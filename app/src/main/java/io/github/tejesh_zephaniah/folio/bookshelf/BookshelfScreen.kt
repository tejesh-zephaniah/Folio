package io.github.tejesh_zephaniah.folio.bookshelf

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.tejesh_zephaniah.folio.bookshelf.components.ActiveDownloadGridItem
import io.github.tejesh_zephaniah.folio.bookshelf.components.ActiveDownloadListItem
import io.github.tejesh_zephaniah.folio.bookshelf.components.BookshelfActionButtons
import io.github.tejesh_zephaniah.folio.bookshelf.components.BookshelfTitle
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassMenuHostState
import io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassMenuOverlayHost
import io.github.tejesh_zephaniah.folio.core.designsystem.components.LocalGlassMenuHost
import io.github.tejesh_zephaniah.folio.core.designsystem.effects.LocalLiquidBackdrop
import io.github.tejesh_zephaniah.folio.bookshelf.components.BookGridItem
import io.github.tejesh_zephaniah.folio.bookshelf.components.BookListItem
import io.github.tejesh_zephaniah.folio.bookshelf.components.BookOverflowBottomSheet
import io.github.tejesh_zephaniah.folio.bookshelf.components.BookshelfHeader
import io.github.tejesh_zephaniah.folio.bookshelf.components.RenameBookDialog
import io.github.tejesh_zephaniah.folio.bookshelf.components.SearchFilterBar
import io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioAddIcon
import io.github.tejesh_zephaniah.folio.core.designsystem.theme.FolioTheme
import io.github.tejesh_zephaniah.folio.core.storage.AppThemeMode
import io.github.tejesh_zephaniah.folio.data.model.Book

@Composable
fun BookshelfScreen(
    state: BookshelfState = rememberBookshelfState(),
    appThemeMode: AppThemeMode,
    onAppThemeChange: (AppThemeMode) -> Unit,
    onBookOpen: (Book) -> Unit,
    onImportBooks: (List<Uri>) -> Unit,
    onCheckUpdatesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState = state.uiState
    val displayedBooks = uiState.filteredBooks
    val visibleDownloads = if (uiState.selectedFilter == BookshelfFilter.ALL && uiState.searchQuery.isBlank()) {
        uiState.activeDownloads.filter { it.isVisibleInLibrary }
    } else {
        emptyList()
    }
    val completedInFlightIds = visibleDownloads.mapNotNull { it.completedBook?.id }.toSet()
    val regularBooks = displayedBooks.filterNot { it.id in completedInFlightIds }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedBookIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val grid = rememberLazyGridState()
    val list = rememberLazyListState()
    val latestImport = state.latestExploreImport
    LaunchedEffect(latestImport, displayedBooks.firstOrNull()?.id, visibleDownloads.firstOrNull()?.id, uiState.viewMode) {
        if (latestImport != null && (displayedBooks.firstOrNull()?.id == latestImport || visibleDownloads.firstOrNull()?.id == latestImport)) {
            if (uiState.viewMode == BookshelfViewMode.GRID_2_COL) grid.scrollToItem(0)
            else list.scrollToItem(0)
            state.acknowledgeExploreImport(latestImport)
        }
    }

    // Storage Access Framework Document Picker Launcher
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) onImportBooks(uris)
    }

    fun launchBookPicker() {
        documentPickerLauncher.launch(
            arrayOf(
                "application/epub+zip",
                "application/pdf",
                "application/octet-stream"
            )
        )
    }

    val parentBackdrop = LocalLiquidBackdrop.current
    val contentBackdrop = rememberLayerBackdrop()
    val overlayBackdrop = if (parentBackdrop != null) {
        rememberCombinedBackdrop(parentBackdrop, contentBackdrop)
    } else {
        contentBackdrop
    }
    val menuHostState = remember { GlassMenuHostState() }

    @Composable
    fun ScrollableTopHeader(horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp - horizontalPadding, end = 20.dp - horizontalPadding, top = 4.dp, bottom = 6.dp)
                    .height(42.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BookshelfTitle(title = "Library")
            }
            SearchFilterBar(
                searchQuery = uiState.searchQuery,
                onSearchQueryChange = { state.onSearchQueryChanged(it) },
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = { state.onFilterSelected(it) },
                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Books Content Grid or List (captured into contentBackdrop so scrolled book covers
        // refract cleanly behind the floating top-right Liquid Glass buttons and open menus).
        // Inside contentBackdrop, children only sample parentBackdrop to avoid cyclic RenderNode graphs.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(contentBackdrop)
        ) {
                if (regularBooks.isEmpty() && visibleDownloads.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ScrollableTopHeader()
                        // Thoughtful, Editorial Empty State
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 90.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 36.dp)
                            ) {
                                Text(
                                    text = if (uiState.searchQuery.isNotBlank()) "No Matching Books" else "Your Library is Empty",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = FolioTheme.extendedColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (uiState.searchQuery.isNotBlank())
                                        "No books found matching \"${uiState.searchQuery}\"."
                                    else
                                        "Import your personal collection of EPUB and PDF books to read them offline with an immersive editorial experience.",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = FolioTheme.extendedColors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = { launchBookPicker() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FolioTheme.extendedColors.accent
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                                ) {
                                    FolioAddIcon(
                                        tint = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "Import Books",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    when (uiState.viewMode) {
                        BookshelfViewMode.GRID_2_COL -> {
                            LazyVerticalGrid(
                                state = grid,
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(
                                    start = 18.dp,
                                    end = 18.dp,
                                    top = 0.dp,
                                    bottom = 100.dp // Clear bottom pill bar
                                ),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(22.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(
                                    key = "library_header",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    // Offset SearchFilterBar's 20.dp horizontal padding relative to grid's 18.dp
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .statusBarsPadding()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 6.dp)
                                                    .height(42.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                BookshelfTitle(title = "Library")
                                            }
                                            SearchFilterBar(
                                                searchQuery = uiState.searchQuery,
                                                onSearchQueryChange = { state.onSearchQueryChanged(it) },
                                                selectedFilter = uiState.selectedFilter,
                                                onFilterSelected = { state.onFilterSelected(it) },
                                                horizontalPadding = 2.dp,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                                items(
                                    items = visibleDownloads,
                                    key = { "dl_${it.id}" }
                                ) { download ->
                                    ActiveDownloadGridItem(
                                        download = download,
                                        onRevealComplete = state::finishExploreDownloadAnimation,
                                        onCompletedBookClick = onBookOpen,
                                        onCompletedBookOptions = state::onOpenBookDetails
                                    )
                                }
                                items(
                                    items = regularBooks,
                                    key = { it.id }
                                ) { book ->
                                    val isSelected = book.id in selectedBookIds
                                    val itemScale by androidx.compose.animation.core.animateFloatAsState(
                                        targetValue = if (isMultiSelectMode && isSelected) 0.94f else 1f,
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.65f,
                                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                        ),
                                        label = "grid_select_scale"
                                    )
                                    Box(
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = itemScale
                                            scaleY = itemScale
                                        }
                                    ) {
                                        BookGridItem(
                                            book = book,
                                            onBookClick = {
                                                if (isMultiSelectMode) {
                                                    selectedBookIds = if (isSelected) selectedBookIds - book.id else selectedBookIds + book.id
                                                } else {
                                                    onBookOpen(it)
                                                }
                                            },
                                            onOptionsClick = {
                                                if (isMultiSelectMode) {
                                                    selectedBookIds = if (isSelected) selectedBookIds - book.id else selectedBookIds + book.id
                                                } else {
                                                    state.onOpenBookDetails(it)
                                                }
                                            },
                                            isNew = book.id in uiState.newBookIds,
                                            interceptChristmasOpen = !isMultiSelectMode
                                        )
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isMultiSelectMode,
                                            enter = androidx.compose.animation.scaleIn(initialScale = 0.6f) + androidx.compose.animation.fadeIn(),
                                            exit = androidx.compose.animation.scaleOut(targetScale = 0.6f) + androidx.compose.animation.fadeOut(),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                                    .background(
                                                        if (isSelected) FolioTheme.extendedColors.accent
                                                        else androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.42f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioCheckmarkIcon(
                                                        tint = androidx.compose.ui.graphics.Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        BookshelfViewMode.COMPACT_LIST -> {
                            LazyColumn(
                                state = list,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 0.dp,
                                    bottom = 100.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(key = "library_header") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 6.dp)
                                                .height(42.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            BookshelfTitle(title = "Library")
                                        }
                                        SearchFilterBar(
                                            searchQuery = uiState.searchQuery,
                                            onSearchQueryChange = { state.onSearchQueryChanged(it) },
                                            selectedFilter = uiState.selectedFilter,
                                            onFilterSelected = { state.onFilterSelected(it) },
                                            horizontalPadding = 4.dp,
                                            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                                        )
                                    }
                                }
                                items(
                                    items = visibleDownloads,
                                    key = { "dl_${it.id}" }
                                ) { download ->
                                    ActiveDownloadListItem(
                                        download = download,
                                        onRevealComplete = state::finishExploreDownloadAnimation
                                    )
                                }
                                items(
                                    items = regularBooks,
                                    key = { it.id }
                                ) { book ->
                                    val isSelected = book.id in selectedBookIds
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isMultiSelectMode) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(end = 10.dp)
                                                    .size(22.dp)
                                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                                    .background(
                                                        if (isSelected) FolioTheme.extendedColors.accent
                                                        else androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.28f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    io.github.tejesh_zephaniah.folio.core.designsystem.components.FolioCheckmarkIcon(
                                                        tint = androidx.compose.ui.graphics.Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            BookListItem(
                                                book = book,
                                                onBookClick = {
                                                    if (isMultiSelectMode) {
                                                        selectedBookIds = if (isSelected) selectedBookIds - book.id else selectedBookIds + book.id
                                                    } else {
                                                        onBookOpen(it)
                                                    }
                                                },
                                                onOptionsClick = {
                                                    if (isMultiSelectMode) {
                                                        selectedBookIds = if (isSelected) selectedBookIds - book.id else selectedBookIds + book.id
                                                    } else {
                                                        state.onOpenBookDetails(it)
                                                    }
                                                },
                                                isNew = book.id in uiState.newBookIds,
                                                interceptChristmasOpen = !isMultiSelectMode
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Only the 3 Liquid Glass action buttons (+, list view, 3 dots) stay floating at top-right
            // while Library title, Search bar, and Filter chips remain fixed at the top of the page.
            CompositionLocalProvider(
                LocalLiquidBackdrop provides overlayBackdrop,
                LocalGlassMenuHost provides menuHostState
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 4.dp, end = 20.dp)
                ) {
                    BookshelfActionButtons(
                        viewMode = uiState.viewMode,
                        sortOrder = uiState.sortOrder,
                        appThemeMode = appThemeMode,
                        onViewModeChange = { state.onViewModeSelected(it) },
                        onSortOrderChange = { state.onSortOrderSelected(it) },
                        onAppThemeChange = onAppThemeChange,
                        onImportBookClick = { launchBookPicker() },
                        onSelectMultipleClick = {
                            isMultiSelectMode = !isMultiSelectMode
                            selectedBookIds = emptySet()
                        },
                        onCheckUpdatesClick = onCheckUpdatesClick,
                        onAboutClick = { showAboutDialog = true }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isMultiSelectMode,
                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it / 2 },
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 92.dp, start = 20.dp, end = 20.dp)
                ) {
                    io.github.tejesh_zephaniah.folio.core.designsystem.components.GlassSurface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        elevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(FolioTheme.extendedColors.accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${selectedBookIds.size}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FolioTheme.extendedColors.accent
                                )
                            }
                            TextButton(
                                enabled = selectedBookIds.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                onClick = {
                                    regularBooks.filter { it.id in selectedBookIds }.forEach { state.onToggleRead(it) }
                                    isMultiSelectMode = false
                                    selectedBookIds = emptySet()
                                }
                            ) { Text("Read", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                            TextButton(
                                enabled = selectedBookIds.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                onClick = {
                                    regularBooks.filter { it.id in selectedBookIds }.forEach { state.onRemoveBook(it) }
                                    isMultiSelectMode = false
                                    selectedBookIds = emptySet()
                                }
                            ) { Text("Delete", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error) }
                            TextButton(
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                onClick = {
                                    isMultiSelectMode = false
                                    selectedBookIds = emptySet()
                                }
                            ) { Text("Done", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }

                if (showAboutDialog) {
                    val appVersion = remember(context) {
                        runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                        }.getOrNull() ?: "1.7"
                    }
                    AlertDialog(
                        onDismissRequest = { showAboutDialog = false },
                        title = { Text("Folio v$appVersion") },
                        text = {
                            Text("An Apple Books-inspired EPUB & PDF reader for Android with Kyant0 Liquid Glass, page curl animations, highlights, and in-app updates.")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showAboutDialog = false
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://github.com/tejesh-zephaniah/Folio")
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            ) { Text("GitHub") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
                        }
                    )
                }

                GlassMenuOverlayHost(hostState = menuHostState)
            }
        }
}

@Composable
internal fun BookActions(state: BookshelfState) {
    var bookToRemove by remember { mutableStateOf<Book?>(null) }

    BookOverflowBottomSheet(
        book = state.uiState.selectedBookForDetails,
        onDismiss = state::onDismissBookDetails,
        onRenameClick = state::onStartRename,
        onToggleReadStatus = state::onToggleRead,
        onRemoveClick = { bookToRemove = it }
    )

    bookToRemove?.let { book ->
        AlertDialog(
            onDismissRequest = { bookToRemove = null },
            title = { Text("Remove Book?") },
            text = { Text("Remove “${book.title}” and its reading progress, bookmarks, and highlights from Folio?") },
            confirmButton = {
                TextButton(onClick = {
                    state.onRemoveBook(book)
                    bookToRemove = null
                }) { Text("Remove Book") }
            },
            dismissButton = {
                TextButton(onClick = { bookToRemove = null }) { Text("Cancel") }
            }
        )
    }

    state.bookToRename?.let { book ->
        RenameBookDialog(
            initialTitle = book.title,
            onDismiss = state::onDismissRename,
            onConfirm = state::onConfirmRename
        )
    }
}
