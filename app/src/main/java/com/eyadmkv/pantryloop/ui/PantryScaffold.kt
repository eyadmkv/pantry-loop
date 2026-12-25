package com.eyadmkv.pantryloop.ui

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.eyadmkv.pantryloop.ui.theme.Spacing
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
import com.eyadmkv.pantryloop.ui.components.LocalBackdropBlurSupported
import com.eyadmkv.pantryloop.ui.components.iosTint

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
    /** The message the undo bar is showing, if any. Latest wins; see UndoBar. */
    barText: String? = null,
    barActionLabel: String? = null,
    onBarAction: () -> Unit = {},
    onBarDismiss: () -> Unit = {},
    /** False for screens that draw their own header under the status bar. */
    consumeTopInset: Boolean = true,
    /**
     * The widest the content column gets. One readable column of rows wants a
     * narrower measure than two panes standing side by side, so the caller sets
     * it per layout instead of one number serving both badly.
     */
    contentMaxWidth: androidx.compose.ui.unit.Dp = 760.dp,
    content: @Composable (PaddingValues) -> Unit,
) {
    val topLevel = current is Route.Home || current is Route.Inventory ||
        current is Route.Shopping || current is Route.Settings

    val colors = LocalPantryColors.current
    val hazeState = androidx.compose.runtime.remember { HazeState() }
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
    ) {
    // One breakpoint, one change: below it the four destinations float at the
    // bottom; at or above it they stand up the leading edge, where a thumb is not
    // and where a wide window has room. Content keeps its own column either way.
    val expanded = maxWidth >= 600.dp
    androidx.compose.foundation.layout.Row(
        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
    ) {
    if (expanded && topLevel) {
        PantryRail(current = current, onNavigate = onNavigate)
    }
    Box(modifier = androidx.compose.ui.Modifier.weight(1f)) {
    Scaffold(
        containerColor = colors.canvas,
        snackbarHost = {},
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
            Box(
                modifier = androidx.compose.ui.Modifier
                    // Order matters: the max width has to be applied before the
                    // fill, or the fill wins and the column stretches again.
                    .fillMaxHeight()
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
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
            }
        },
    )
        if (topLevel && !expanded) {
            Box(
                modifier = androidx.compose.ui.Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.sm),
            ) {
                IosTabBar(current = current, onNavigate = onNavigate)
            }
        }
        // Above the capsule, never on top of it.
        Box(
            modifier = androidx.compose.ui.Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (topLevel && !expanded) 80.dp else Spacing.md),
        ) {
            com.eyadmkv.pantryloop.ui.components.UndoBar(
                text = barText,
                actionLabel = barActionLabel,
                onAction = onBarAction,
                onDismiss = onBarDismiss,
            )
        }
    }
    }
    }
}

/**
 * The same four destinations standing up the leading edge on a wide window.
 * Same icons, same single tint, same labels; a hairline instead of a floating
 * capsule, because a rail is part of the furniture rather than a floating control.
 */
@Composable
private fun PantryRail(current: Route, onNavigate: (Route) -> Unit) {
    val colors = LocalPantryColors.current
    Column(
        modifier = androidx.compose.ui.Modifier
            .width(88.dp)
            .fillMaxHeight()
            .background(colors.canvas)
            .drawBehind {
                drawLine(
                    color = colors.separator,
                    start = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = 1f,
                )
            }
            .statusBarsPadding()
            .padding(top = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RailItem(
            selected = current is Route.Home,
            iconRes = R.drawable.ic_house,
            label = stringResource(R.string.nav_home),
            onClick = { onNavigate(Route.Home) },
        )
        RailItem(
            selected = current is Route.Inventory,
            iconRes = R.drawable.ic_archive,
            label = stringResource(R.string.nav_inventory),
            onClick = { onNavigate(Route.Inventory) },
        )
        RailItem(
            selected = current is Route.Shopping,
            iconRes = R.drawable.ic_shopping_cart,
            label = stringResource(R.string.nav_shopping),
            onClick = { onNavigate(Route.Shopping) },
        )
        RailItem(
            selected = current is Route.Settings,
            iconRes = R.drawable.ic_settings,
            label = stringResource(R.string.nav_settings),
            onClick = { onNavigate(Route.Settings) },
        )
    }
}

@Composable
private fun RailItem(
    selected: Boolean,
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .iosPressable(onClick)
            .padding(vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(iconRes),
            contentDescription = null,
            tint = if (selected) iosTint() else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = androidx.compose.ui.Modifier.size(24.dp),
        )
        Spacer(androidx.compose.ui.Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) iosTint() else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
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
) {
    val colors = LocalPantryColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Solid, opaque, one hairline. No blur, no translucency, no cream.
            // The shadow is for a floating element in light mode only.
            .then(
                if (colors.isDark) {
                    Modifier
                } else {
                    Modifier.shadow(elevation = 8.dp, shape = RoundedCornerShape(50), clip = false)
                },
            )
            .height(64.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.surfaceRaised)
            .border(1.dp, colors.separator, RoundedCornerShape(50))
            .padding(horizontal = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
            TabItem(
                selected = current is Route.Home,
                iconRes = R.drawable.ic_house,
                label = stringResource(R.string.nav_home),
                onClick = { onNavigate(Route.Home) },
            )
            TabItem(
                selected = current is Route.Inventory,
                iconRes = R.drawable.ic_archive,
                label = stringResource(R.string.nav_inventory),
                onClick = { onNavigate(Route.Inventory) },
            )
            TabItem(
                selected = current is Route.Shopping,
                iconRes = R.drawable.ic_shopping_cart,
                label = stringResource(R.string.nav_shopping),
                onClick = { onNavigate(Route.Shopping) },
            )
            TabItem(
                selected = current is Route.Settings,
                iconRes = R.drawable.ic_settings,
                label = stringResource(R.string.nav_settings),
                onClick = { onNavigate(Route.Settings) },
            )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    selected: Boolean,
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalPantryColors.current
    val tint = if (selected) colors.tint else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.fill else Color.Transparent)
            .iosPressable(onClick)
            .padding(vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(iconRes),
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
