package io.github.tejesh_zephaniah.folio.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.LiquidBottomTab
import io.github.tejesh_zephaniah.folio.core.designsystem.components.kyant.LiquidBottomTabs

enum class FolioTab(val label: String) {
    Home("Home"),
    Library("Library"),
    Explore("Explore"),
    Search("Search")
}

@Composable
internal fun GlassPillBar(
    selectedTab: FolioTab,
    onTabSelected: (FolioTab) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    libraryReceivePulseTick: Int = 0,
    onLibraryIconPositioned: (Offset) -> Unit = {}
) {
    val tabs = FolioTab.entries
    val libraryCatchScale = remember { Animatable(1f) }
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.45f
    // Deep, legible espresso-brown for light themes; crisp warm champagne-ivory for dark mode.
    val selectedInk = if (dark) {
        lerp(colors.primary, Color.White, 0.74f)
    } else {
        lerp(colors.primary, Color(0xFF281207), 0.68f)
    }
    val unselectedInk = if (dark) {
        colors.onSurface.copy(alpha = 0.74f)
    } else {
        colors.onSurface
    }
    val contrast = if (dark) Color.Black else Color.White
    val density = LocalDensity.current
    val labelShadow = with(density) {
        Shadow(contrast.copy(alpha = 0.55f), Offset(0f, 0.5.dp.toPx()), 1.5.dp.toPx())
    }

    LaunchedEffect(libraryReceivePulseTick) {
        if (libraryReceivePulseTick > 0) {
            libraryCatchScale.snapTo(1f)
            libraryCatchScale.animateTo(1.26f, tween(130))
            libraryCatchScale.animateTo(
                1f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    LiquidBottomTabs(
        selectedTabIndex = selectedTab.ordinal,
        onTabSelected = { index -> onTabSelected(tabs[index]) },
        backdrop = backdrop,
        tabsCount = tabs.size,
        modifier = modifier
            .widthIn(max = 344.dp)
            .padding(horizontal = 4.dp)
    ) {
        tabs.forEach { tab ->
            val selected = tab == selectedTab
            val ink = if (selected) selectedInk else unselectedInk
            LiquidBottomTab(
                onClick = { onTabSelected(tab) }
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            if (tab == FolioTab.Library) {
                                val catchScale = libraryCatchScale.value
                                scaleX = catchScale
                                scaleY = catchScale
                            }
                        }
                        .then(
                            if (tab == FolioTab.Library) {
                                Modifier.onGloballyPositioned { coords ->
                                    val origin = coords.positionInWindow()
                                    onLibraryIconPositioned(
                                        Offset(
                                            origin.x + coords.size.width / 2f,
                                            origin.y + coords.size.height / 2f
                                        )
                                    )
                                }
                            } else Modifier
                        )
                ) {
                    tab.Icon(tint = ink, modifier = Modifier.matchParentSize())
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        shadow = labelShadow
                    )
                )
            }
        }
    }
}

@Composable
private fun FolioTab.Icon(tint: Color, modifier: Modifier) {
    when (this) {
        FolioTab.Home -> FolioHomeIcon(tint, modifier)
        FolioTab.Library -> FolioLibraryIcon(tint, modifier)
        FolioTab.Explore -> FolioExploreIcon(tint, modifier)
        FolioTab.Search -> FolioSearchIcon(tint, modifier)
    }
}
