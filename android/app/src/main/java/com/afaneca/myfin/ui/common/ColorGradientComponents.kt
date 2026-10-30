package com.afaneca.myfin.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.colorGradientColors
import com.afaneca.myfin.ui.utils.colorGradientOptions

@Composable
fun ColorGradientIcon(
    colorGradient: String?,
    iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val gradient = colorGradientColors(colorGradient)
    val background = if (gradient.isTransparent) {
        Modifier.background(MaterialTheme.colorScheme.primaryContainer)
    } else {
        Modifier.background(Brush.linearGradient(listOf(gradient.start, gradient.end)))
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .then(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (gradient.isTransparent) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                if (gradient.start.luminance() < 0.62f) Color.White else Color.Black
            },
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
fun ColorGradientIcon(
    colorGradient: String?,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val gradient = colorGradientColors(colorGradient)
    val background = if (gradient.isTransparent) {
        Modifier.background(MaterialTheme.colorScheme.primaryContainer)
    } else {
        Modifier.background(Brush.linearGradient(listOf(gradient.start, gradient.end)))
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .then(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (gradient.isTransparent) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                if (gradient.start.luminance() < 0.62f) Color.White else Color.Black
            },
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
fun ColorGradientSwatch(
    colorGradient: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradient = colorGradientColors(colorGradient)
    val background = if (gradient.isTransparent) {
        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
    } else {
        Modifier.background(Brush.linearGradient(listOf(gradient.start, gradient.end)))
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .then(background)
            .border(
                BorderStroke(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                CircleShape,
            )
            .clickable(onClick = onClick),
    )
}

@Composable
fun MFColorGradientPicker(
    title: String,
    selectedColorGradient: String?,
    onColorGradientSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
    options: List<String> = colorGradientOptions,
) {
    val spacing = LocalSpacing.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.medium),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.small + spacing.extraSmall),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = spacing.medium),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MFHorizontalScrollRow(
                contentPadding = PaddingValues(horizontal = spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                options.forEach { option ->
                    ColorGradientSwatch(
                        colorGradient = option.ifBlank { null },
                        selected = selectedColorGradient.orEmpty() == option,
                        onClick = { onColorGradientSelected(option.ifBlank { null }) },
                    )
                }
            }
        }
    }
}
