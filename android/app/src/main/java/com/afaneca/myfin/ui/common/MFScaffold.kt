package com.afaneca.myfin.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MFScaffold(
    title: String,
    navigationIcon: @Composable (() -> Unit) = {},
    snackbarHost: @Composable (() -> Unit) = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val statusBarHeight = with(density) {
        WindowInsets.statusBars.getTop(this).toDp()
    }
    val topBarHeight = 64.dp + statusBarHeight
    val topInset = with(density) {
        (topBarHeight.toPx() + scrollBehavior.state.heightOffset)
            .coerceAtLeast(statusBarHeight.toPx())
            .toDp()
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        snackbarHost = snackbarHost,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            content(
                PaddingValues(
                    start = padding.calculateStartPadding(layoutDirection),
                    top = topInset,
                    end = padding.calculateEndPadding(layoutDirection),
                    bottom = padding.calculateBottomPadding(),
                ),
            )
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                title = { Text(text = title) },
                actions = actions,
                navigationIcon = navigationIcon,
                scrollBehavior = scrollBehavior,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MFScaffoldWithNavDrawer(
    title: String,
    onNavigationIconClicked: () -> Unit = {},
    snackbarHost: @Composable (() -> Unit) = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    MFScaffold(
        title = title,
        navigationIcon = {
            IconButton(onClick = onNavigationIconClicked) {
                Icon(
                    painter = painterResource(R.drawable.menu_24),
                    contentDescription = stringResource(R.string.go_back),
                )
            }
        },
        snackbarHost = snackbarHost,
        actions = actions,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MFScaffoldWithBackNav(
    title: String,
    onNavigationIconClicked: () -> Unit = {},
    snackbarHost: @Composable (() -> Unit) = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    MFScaffold(
        title = title,
        navigationIcon = {
            IconButton(onClick = onNavigationIconClicked) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back_24),
                    contentDescription = stringResource(R.string.go_back),
                )
            }
        },
        snackbarHost = snackbarHost,
        actions = actions,
        content = content,
    )
}

@Composable
fun MFNoToolbarScaffold(
    snackbarHost: @Composable (() -> Unit) = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        snackbarHost = snackbarHost,
    ) { padding ->
        content(padding)
    }
}