package com.afaneca.myfin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.theme.LocalSpacing

@Composable
fun MFBottomSheet(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    onDismissClicked: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        MFBottomSheetHeader(
            title = title,
            subtitle = subtitle,
            trailingContent = trailingContent,
            onDismissClicked = onDismissClicked,
        )
        content()
    }
}

@Composable
private fun MFBottomSheetHeader(
    title: String,
    subtitle: String?,
    trailingContent: (@Composable () -> Unit)?,
    onDismissClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        trailingContent?.invoke()
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDismissClicked)
                .border(1.dp, MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .padding(LocalSpacing.current.extraSmall),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.close_24),
                contentDescription = stringResource(R.string.cancel),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Preview
@Composable
private fun MFBottomSheetPreview() {
    MFBottomSheet(
        title = "Title",
        subtitle = "Subtitle",
        onDismissClicked = {},
        modifier = Modifier,
        content = {

        }
    )
}
