package com.eyadmkv.pantryloop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.pantryloop.ui.components.glassSurfaceAlpha
import com.eyadmkv.pantryloop.ui.components.isBackdropBlurSupported
import com.eyadmkv.pantryloop.ui.components.iosPressable
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import com.eyadmkv.pantryloop.R

/**
 * The app shell: content plus the four-destination bottom navigation.
 *
 * Extracted so the navigation can be rendered and inspected on its own, and so the
 * selected state, the active indicator and the filled/outlined icon swap live in one
 * place. Insets come from the Scaffold, so content scrolls under the system bars
 * while the ledger columns stay clear of them.
 */
@Composable
fun PantryScaffold(
    current: Route,
    onNavigate: (Route) -> Unit,
    snackbarHostState: SnackbarHostState,
    /** False for screens that draw their own header under the status bar. */
    consumeTopInset: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    val topLevel = current is Route.Home || current is Route.Inventory ||
        current is Route.Shopping || current is Route.Settings

    val colors = LocalPantryColors.current
    val hazeState = androidx.compose.runtime.remember { HazeState() }
    Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = colors.canvas,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = if (consumeTopInset) {
            WindowInsets.safeDrawing
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        },
        bottomBar = {},
        content = { padding ->
            Box(
                modifier = androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState),
            ) {
            content(
                PaddingValues(
                    start = padding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    // The list runs under the translucent bar, as iOS does; each
                    // screen ends with its own bottom spacer so the last row clears it.
                    bottom = 0.dp,
                ),
            )
            }
        },
    )
        if (topLevel) {
            Box(
                modifier = androidx.compose.ui.Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            ) {
                IosTabBar(current = current, onNavigate = onNavigate, hazeState = hazeState)
            }
        }
    }
}

/**
 * The iOS tab bar: icon above a small label, a hairline on top, a translucent
 * surface, and the tint on the selected item only. No pill indicator, no ripple.
 */
@Composable
private fun IosTabBar(
    current: Route,
    onNavigate: (Route) -> Unit,
    hazeState: HazeState,
) {
    val colors = LocalPantryColors.current
    val blurSupported = isBackdropBlurSupported()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(50), clip = false)
            .clip(RoundedCornerShape(50))
            // Real backdrop blur of the content behind the capsule, then the warm
            // tint on top of it. The tint stays high-alpha so that if capture is
            // unavailable the capsule degrades to a clean solid, not to glass.
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color.Transparent,
                    tint = HazeTint(Color.Transparent),
                    blurRadius = 24.dp,
                    noiseFactor = 0f,
                ),
            )
            // The warm cast is drawn here, at a known alpha, so the glass is
            // measurably translucent instead of the library's opaque tint.
            .background(
                (if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFFBF7F1))
                    .copy(alpha = glassSurfaceAlpha(blurSupported)),
            )
            .border(
                width = 0.5.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f),
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
            TabItem(
                selected = current is Route.Home,
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Filled.Home,
                label = stringResource(R.string.nav_home),
                onClick = { onNavigate(Route.Home) },
            )
            TabItem(
                selected = current is Route.Inventory,
                icon = Icons.Outlined.Inventory2,
                selectedIcon = Icons.Filled.Inventory2,
                label = stringResource(R.string.nav_inventory),
                onClick = { onNavigate(Route.Inventory) },
            )
            TabItem(
                selected = current is Route.Shopping,
                icon = Icons.Outlined.ShoppingBasket,
                selectedIcon = Icons.Filled.ShoppingBasket,
                label = stringResource(R.string.nav_shopping),
                onClick = { onNavigate(Route.Shopping) },
            )
            TabItem(
                selected = current is Route.Settings,
                icon = Icons.Outlined.Settings,
                selectedIcon = Icons.Filled.Settings,
                label = stringResource(R.string.nav_settings),
                onClick = { onNavigate(Route.Settings) },
            )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalPantryColors.current
    val tint = if (selected) colors.tint else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(50))
            .background(if (selected) (if (colors.isDark) Color(0xFF3A3A3C) else Color.White) else Color.Transparent)
            .iosPressable(onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(25.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = tint,
            maxLines = 1,
        )
    }
}
