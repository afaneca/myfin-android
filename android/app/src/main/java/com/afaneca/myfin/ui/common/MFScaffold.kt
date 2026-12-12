package com.afaneca.myfin.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.afaneca.myfin.R


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MFScaffold(
    title: String,
    navigationIcon: @Composable (() -> Unit) = {},
    snackbarHost: @Composable (() -> Unit) = {},
    actions: @Composable RowScope.() -> Unit = {},
    subtitle: String? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    if (subtitle == null) {
                        Text(text = title)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = actions,
                navigationIcon = navigationIcon,
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        snackbarHost = snackbarHost,
    ) { padding ->
        content(padding)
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
    subtitle: String? = null,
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
        subtitle = subtitle,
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
