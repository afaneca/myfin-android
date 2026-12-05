package com.afaneca.myfin.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.model.StatsEvolutionPoint
import com.afaneca.myfin.domain.model.StatsYearlyItem
import com.afaneca.myfin.ui.common.CategoryIconBadge
import com.afaneca.myfin.ui.common.MFChip
import com.afaneca.myfin.ui.common.MFHorizontalScrollRow
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormatSymbols
import com.afaneca.myfin.ui.utils.appLocale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ExpandedChart {
    NET_WORTH,
    SPENDING,
}

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun StatsContent(
    uiState: StatsContract.MainState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onAddTransactionClicked: () -> Unit = {},
    onTransactionsClicked: () -> Unit = {},
    onAccountsClicked: () -> Unit = {},
    onBudgetsClicked: () -> Unit = {},
    onDimensionSelected: (StatsDimension) -> Unit = {},
    onItemSelected: (Int) -> Unit = {},
    onRefresh: () -> Unit = {},
) {
    val loadingState = LocalLoadingState.current
    val layoutDirection = LocalLayoutDirection.current
    val spacing = LocalSpacing.current
    val projectionValues = uiState.dashboard?.projections.orEmpty().map { it.plannedFinalBalance }
    var expandedChart by remember { mutableStateOf<ExpandedChart?>(null) }
    var expandedChartIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding() + spacing.medium,
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding() + spacing.larger3,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.large),
        ) {
            item {
                StatsIntro()
            }
            item {
                StatsHeroCard(
                    netWorth = uiState.balanceDigest.netWorth,
                    currency = uiState.balanceDigest.currency,
                    projectionValues = projectionValues,
                    projectionLabels = uiState.dashboard?.projections.orEmpty()
                        .map { monthLabel(it.month, it.year) },
                    onExpand = {
                        expandedChart = ExpandedChart.NET_WORTH
                        expandedChartIndex = it
                    },
                )
            }
            item {
                StatsMetricRail(
                    counters = uiState.dashboard?.counters,
                )
            }
            item {
                StatsSpendingPulse(
                    uiState = uiState,
                    year = uiState.dashboard?.year ?: 0,
                    currency = uiState.balanceDigest.currency,
                    onDimensionSelected = onDimensionSelected,
                    onItemSelected = onItemSelected,
                    onExpand = {
                        expandedChart = ExpandedChart.SPENDING
                        expandedChartIndex = it
                    },
                )
            }
        }
    }

    val expandedData = when (expandedChart) {
        ExpandedChart.NET_WORTH -> ChartData(
            title = stringResource(R.string.stats_projection_label),
            subtitle = stringResource(R.string.stats_net_worth_evolution_description),
            values = projectionValues,
            labels = uiState.dashboard?.projections.orEmpty().map { monthLabel(it.month, it.year) },
            color = MaterialTheme.colorScheme.primary,
        )
        ExpandedChart.SPENDING -> ChartData(
            title = uiState.selectedItem?.name ?: stringResource(R.string.stats_spending_pulse),
            subtitle = stringResource(R.string.stats_spending_evolution_description),
            values = uiState.selectedEvolution.map(StatsEvolutionPoint::value),
            labels = uiState.selectedEvolution.map { monthLabel(it.month, it.year) },
            color = MaterialTheme.colorScheme.error,
        )
        null -> null
    }
    expandedData?.takeIf { it.values.isNotEmpty() }?.let { data ->
        StatsExpandedChartDialog(
            data = data,
            currency = uiState.balanceDigest.currency,
            initialIndex = expandedChartIndex,
            onDismiss = {
                expandedChart = null
                expandedChartIndex = null
            },
        )
    }
}

private data class ChartData(
    val title: String,
    val subtitle: String,
    val values: List<BigDecimal>,
    val labels: List<String>,
    val color: Color,
)

@Composable
private fun StatsIntro() {
    val spacing = LocalSpacing.current
    Column(
        modifier = Modifier.padding(horizontal = spacing.large),
        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
    ) {
        Text(
            text = stringResource(R.string.stats_header_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.stats_header_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatsHeroCard(
    netWorth: BigDecimal,
    currency: String,
    projectionValues: List<BigDecimal>,
    projectionLabels: List<String>,
    onExpand: (Int) -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.large),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.primaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.stats_current_net_worth),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                )
                Surface(
                    color = colors.onPrimaryContainer.copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = stringResource(R.string.stats_live),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer,
                    )
                }
            }
            Text(
                text = netWorth.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer,
            )
            Text(
                text = stringResource(R.string.stats_projection_label),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPrimaryContainer.copy(alpha = 0.72f),
            )
            if (projectionValues.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_no_projection),
                    modifier = Modifier.padding(vertical = spacing.large),
                    color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                )
            } else {
                StatsLineChart(
                    values = projectionValues,
                    color = colors.onPrimaryContainer,
                    fillColor = colors.onPrimaryContainer.copy(alpha = 0.12f),
                    gridColor = colors.onPrimaryContainer.copy(alpha = 0.18f),
                    onPointSelected = onExpand,
                )
                ChartLabels(
                    first = projectionLabels.firstOrNull().orEmpty(),
                    last = projectionLabels.lastOrNull().orEmpty(),
                    color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun StatsMetricRail(
    counters: com.afaneca.myfin.domain.model.StatsCounters?,
) {
    val spacing = LocalSpacing.current
    Row(
        modifier = Modifier.padding(horizontal = spacing.large),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        StatsMetricTile(
            label = stringResource(R.string.accounts),
            value = counters?.accounts?.toString() ?: "—",
            supporting = null,
            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        StatsMetricTile(
            label = stringResource(R.string.transactions),
            value = counters?.transactions?.toString() ?: "—",
            supporting = null,
            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatsMetricTile(
    label: String,
    value: String,
    supporting: String?,
    supportingColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            supporting?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = supportingColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun StatsSpendingPulse(
    uiState: StatsContract.MainState,
    year: Int,
    currency: String,
    onDimensionSelected: (StatsDimension) -> Unit,
    onItemSelected: (Int) -> Unit,
    onExpand: (Int) -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    val selectedItem = uiState.selectedItem
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.large),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_spending_pulse),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.stats_spending_evolution_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                selectedItem?.let {
                    Text(
                        text = it.expense.formatLocalizedCurrency(currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.error,
                    )
                }
            }
            MFHorizontalScrollRow(
                contentPadding = PaddingValues(),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                StatsDimension.values().forEach { dimension ->
                    MFChip(
                        onClick = { onDimensionSelected(dimension) },
                        label = stringResource(dimension.labelRes()),
                        enabled = dimension != uiState.selectedDimension,
                    )
                }
            }
            MFHorizontalScrollRow(
                contentPadding = PaddingValues(),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                uiState.selectedItems.take(MAX_SERIES_CHOICES).forEach { item ->
                    MFChip(
                        onClick = { onItemSelected(item.id) },
                        label = item.name,
                        enabled = item.id != uiState.selectedItemId,
                    )
                }
            }
            if (selectedItem == null) {
                Text(stringResource(R.string.stats_no_series), color = colors.onSurfaceVariant)
            } else if (uiState.isEvolutionLoading) {
                Text(stringResource(R.string.stats_loading_series), color = colors.onSurfaceVariant)
            } else if (uiState.selectedEvolution.isEmpty()) {
                Text(stringResource(R.string.stats_no_data), color = colors.onSurfaceVariant)
            } else {
                Text(
                    text = selectedItem.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                StatsLineChart(
                    values = uiState.selectedEvolution.map(StatsEvolutionPoint::value),
                    color = colors.error,
                    fillColor = colors.error.copy(alpha = 0.10f),
                    gridColor = colors.outlineVariant.copy(alpha = 0.7f),
                    onPointSelected = onExpand,
                )
                ChartLabels(
                    first = monthLabel(uiState.selectedEvolution.first().month, uiState.selectedEvolution.first().year),
                    last = monthLabel(uiState.selectedEvolution.last().month, uiState.selectedEvolution.last().year),
                    color = colors.onSurfaceVariant,
                )
            }
            StatsDrivers(
                items = uiState.selectedItems,
                year = year,
                currency = currency,
            )
        }
    }
}

@Composable
private fun StatsDrivers(
    items: List<StatsYearlyItem>,
    year: Int,
    currency: String,
) {
    val spacing = LocalSpacing.current
    val visibleItems = items.take(MAX_DRIVER_ITEMS)
    if (visibleItems.isNotEmpty()) {
        Text(
            text = stringResource(R.string.stats_top_drivers, year),
            modifier = Modifier.padding(top = spacing.small),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val maximum = visibleItems.maxOf { it.expense }.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
        visibleItems.forEachIndexed { index, item ->
            Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.expense.formatLocalizedCurrency(currency), style = MaterialTheme.typography.labelLarge)
                }
                StatsBar(
                    progress = item.expense.divide(maximum, 4, RoundingMode.HALF_UP).toFloat(),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (index < visibleItems.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun StatsLineChart(
    values: List<BigDecimal>,
    color: Color,
    fillColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 150.dp,
    onPointSelected: (Int) -> Unit = {},
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .pointerInput(values) {
                detectTapGestures { offset ->
                    if (values.isNotEmpty()) {
                        val index = if (values.size == 1) {
                            0
                        } else {
                            (offset.x / size.width * (values.size - 1))
                                .roundToInt()
                                .coerceIn(0, values.lastIndex)
                        }
                        onPointSelected(index)
                    }
                }
            },
    ) {
        val floatValues = values.map { it.toFloat() }
        val min = floatValues.minOrNull() ?: 0f
        val max = floatValues.maxOrNull() ?: 1f
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val points = floatValues.mapIndexed { index, value ->
            val x = if (floatValues.size == 1) size.width / 2f else {
                size.width * index / (floatValues.size - 1).toFloat()
            }
            val y = size.height - ((value - min) / range * (size.height - 12.dp.toPx())) - 6.dp.toPx()
            androidx.compose.ui.geometry.Offset(x, y)
        }
        drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), 1.dp.toPx())
        drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width, size.height / 2f), 1.dp.toPx())
        val linePath = Path().apply {
            points.forEachIndexed { index, point ->
                if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
        }
        val fillPath = Path().apply {
            if (points.isNotEmpty()) {
                moveTo(points.first().x, size.height)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, size.height)
                close()
            }
        }
        drawPath(fillPath, fillColor)
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        points.forEach { point -> drawCircle(color, radius = 4.dp.toPx(), center = point) }
    }
}

@Composable
private fun StatsExpandedChartDialog(
    data: ChartData,
    currency: String,
    initialIndex: Int?,
    onDismiss: () -> Unit,
) {
    var selectedIndex by remember(data, initialIndex) { mutableStateOf(initialIndex) }
    val density = LocalDensity.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.close_24),
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(data.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(data.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val widthPx = with(density) { maxWidth.toPx() }
                    val chartHeight = maxHeight
                    val heightPx = with(density) { chartHeight.toPx() }
                    val selected = selectedIndex?.takeIf { it in data.values.indices }
                    StatsLineChart(
                        values = data.values,
                        color = data.color,
                        fillColor = data.color.copy(alpha = 0.12f),
                        gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        chartHeight = chartHeight,
                        onPointSelected = { selectedIndex = it },
                    )
                    selected?.let { index ->
                        val point = chartPoint(
                            values = data.values,
                            index = index,
                            width = widthPx,
                            height = heightPx,
                            verticalPadding = with(density) { 12.dp.toPx() },
                        )
                        val tooltipWidth = with(density) { 188.dp.toPx() }
                        val edgePadding = with(density) { 8.dp.toPx() }
                        val tooltipX = (point.x - tooltipWidth / 2f)
                            .coerceIn(edgePadding, widthPx - tooltipWidth - edgePadding)
                        val tooltipY = max(edgePadding, point.y - with(density) { 86.dp.toPx() })
                        Surface(
                            modifier = Modifier.offset {
                                IntOffset(tooltipX.roundToInt(), tooltipY.roundToInt())
                            },
                            color = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            shape = MaterialTheme.shapes.medium,
                            shadowElevation = 6.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(data.labels.getOrNull(index).orEmpty(), style = MaterialTheme.typography.labelMedium)
                                Text(
                                    data.values[index].formatLocalizedCurrency(currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(data.labels.firstOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(data.labels.lastOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = stringResource(R.string.stats_chart_tap_hint),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}


private fun chartPoint(
    values: List<BigDecimal>,
    index: Int,
    width: Float,
    height: Float,
    verticalPadding: Float,
): androidx.compose.ui.geometry.Offset {
    val floatValues = values.map { it.toFloat() }
    val minValue = floatValues.minOrNull() ?: 0f
    val maxValue = floatValues.maxOrNull() ?: 1f
    val range = (maxValue - minValue).takeIf { it > 0f } ?: 1f
    val x = if (values.size == 1) width / 2f else width * index / (values.size - 1).toFloat()
    val y = height - ((floatValues[index] - minValue) / range * (height - verticalPadding)) - verticalPadding / 2f
    return androidx.compose.ui.geometry.Offset(x, y)
}

@Composable
private fun ChartLabels(first: String, last: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(first, style = MaterialTheme.typography.labelSmall, color = color)
        Text(last, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun StatsBar(progress: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.outlineVariant,
            shape = MaterialTheme.shapes.small,
        ) {}
        Surface(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxSize(),
            color = color,
            shape = MaterialTheme.shapes.small,
        ) {}
    }
}

private fun StatsDimension.labelRes() = when (this) {
    StatsDimension.CATEGORY -> R.string.stats_categories
    StatsDimension.ENTITY -> R.string.stats_entities
    StatsDimension.TAG -> R.string.stats_tags
}

@Composable
private fun monthLabel(month: Int, year: Int): String {
    val name = DateFormatSymbols(appLocale()).shortMonths.getOrNull(month - 1).orEmpty()
    return "$name ${year.toString().takeLast(2)}"
}

private const val MAX_DRIVER_ITEMS = 5
private const val MAX_SERIES_CHOICES = 6
