package com.afaneca.myfin.ui.budgets.year

import android.text.format.DateFormat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.EditorCategory
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.EditorError
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Event
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.MoveDraft
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.PlanDraft
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.PlanEditor
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.PlanError
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.SurplusMode
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFSelectionField
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.appLocale
import com.afaneca.myfin.ui.utils.colorGradientColors
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

private val PlanCardShape = RoundedCornerShape(28.dp)
private val PlanRowShape = RoundedCornerShape(20.dp)

/**
 * The "Plan the year" screen content: which categories have a yearly margin, what happens to each one's surplus and
 * the balance moved by hand. Shows the list of categories or the detail of one; back from the detail follows the
 * predictive back gesture.
 */
@Composable
fun YearPlanContent(
    uiState: YearPlanContract.MainState,
    currency: String,
    showHelp: Boolean,
    onEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editor = uiState.editor
    Column(modifier = modifier.fillMaxSize()) {
        when {
            editor != null -> {
                Box(modifier = Modifier.weight(1f)) {
                    PlanPanes(year = uiState.year, editor = editor, currency = currency, showHelp = showHelp, onEvent = onEvent)
                }
                PlanFooter(editor = editor, onEvent = onEvent)
            }
            uiState.hasLoadFailed -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalSpacing.current.medium),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlanMessage(stringResource(R.string.error_generic), isError = true)
                TextButton(onClick = { onEvent(Event.Retry) }) { Text(stringResource(R.string.annual_retry)) }
            }
        }
    }
}

/** The list, or one category's detail. The detail slides away as the back gesture progresses. */
@Composable
private fun PlanPanes(year: Int, editor: PlanEditor, currency: String, showHelp: Boolean, onEvent: (Event) -> Unit) {
    val selectedId = editor.selectedId
    val transitionState = remember { SeekableTransitionState(selectedId) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(selectedId) {
        if (transitionState.targetState != selectedId || transitionState.currentState != selectedId) {
            transitionState.animateTo(selectedId)
        }
    }
    PredictiveBackHandler(enabled = selectedId != null) { progress ->
        try {
            progress.collect { event -> transitionState.seekTo(event.progress, targetState = null) }
            onEvent(Event.BackClicked)
        } catch (cancelled: CancellationException) {
            scope.launch { transitionState.animateTo(selectedId) }
            throw cancelled
        }
    }
    val transition = rememberTransition(transitionState, label = "year-plan-pane")
    transition.AnimatedContent(
        transitionSpec = {
            if (targetState != null) {
                slideInHorizontally(initialOffsetX = { it }) togetherWith slideOutHorizontally(targetOffsetX = { -it / 4 })
            } else {
                slideInHorizontally(initialOffsetX = { -it / 4 }) togetherWith slideOutHorizontally(targetOffsetX = { it })
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { id ->
        // Each pane is opaque so it slides in as one page instead of drawing over the other one.
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val category = editor.category(id)
            if (category != null) {
                CategoryPlanDetail(year = year, category = category, editor = editor, currency = currency, onEvent = onEvent)
            } else {
                PlanList(year = year, editor = editor, currency = currency, showHelp = showHelp, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun PlanFooter(editor: PlanEditor, onEvent: (Event) -> Unit) {
    val spacing = LocalSpacing.current
    val withErrors = editor.categoriesWithErrors
    val pending = editor.pendingChanges
    Column(
        modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        val status = when {
            withErrors > 0 -> pluralStringResource(R.plurals.budget_year_planner_fix_before_saving, withErrors, withErrors)
            pending > 0 -> pluralStringResource(R.plurals.budget_year_planner_pending, pending, pending)
            else -> null
        }
        status?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = if (withErrors > 0) AnnualColors.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MFPrimaryButton(
            text = stringResource(R.string.save),
            isEnabled = !editor.isSaving && withErrors == 0,
            onClick = { onEvent(Event.SaveClicked) },
        )
    }
}

/*region List*/

@Composable
private fun PlanList(year: Int, editor: PlanEditor, currency: String, showHelp: Boolean, onEvent: (Event) -> Unit) {
    val spacing = LocalSpacing.current
    val listed = editor.listed
    LazyColumn(
        contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        item(key = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                Text(
                    text = stringResource(R.string.budget_year_planner_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnimatedVisibility(visible = showHelp) { HelpSteps() }
                val inheritedFrom = editor.config.inheritedFromYear
                if (editor.config.isInherited && inheritedFrom != null) {
                    PlanMessage(stringResource(R.string.budget_year_planner_inherited, inheritedFrom, year))
                }
                editorErrorText(editor.error)?.let { PlanMessage(it, isError = true) }
                PlanStats(editor = editor, currency = currency)
            }
        }
        item(key = "in-plan-title") { Overline(stringResource(R.string.budget_year_planner_list_in_plan), listed.size) }
        if (listed.isEmpty()) {
            item(key = "in-plan-empty") { MutedNote(stringResource(R.string.budget_year_planner_list_empty)) }
        }
        items(listed, key = { "plan-${it.id}" }) { category ->
            PlanListRow(
                category = category,
                subtitle = listSubtitle(editor, category.id, currency),
                hasErrors = editor.errors(category.id).isNotEmpty(),
                onClick = { onEvent(Event.CategorySelected(category.id)) },
            )
        }
        item(key = "out-of-plan") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                Spacer(modifier = Modifier.height(spacing.small))
                Overline(stringResource(R.string.budget_year_planner_list_out_of_plan), editor.outOfPlanCount)
                YearSearchField(
                    query = editor.query,
                    onQueryChanged = { onEvent(Event.QueryUpdated(it)) },
                    onClear = { onEvent(Event.QueryUpdated("")) },
                )
                val outOfPlan = editor.outOfPlan
                if (outOfPlan.isEmpty()) {
                    MutedNote(stringResource(R.string.budget_year_no_matches))
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        outOfPlan.forEach { category ->
                            AddCategoryChip(category = category, onClick = { onEvent(Event.CategoryAdded(category.id)) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpSteps() {
    val steps = listOf(
        R.string.budget_year_planner_help_margin,
        R.string.budget_year_planner_help_closed_months,
        R.string.budget_year_planner_help_refill,
        R.string.budget_year_planner_help_moves,
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PlanRowShape,
        color = AnnualColors.info.copy(alpha = 0.1f),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEachIndexed { index, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepNumber(number = index + 1, color = AnnualColors.info, size = 20)
                    Text(
                        text = stringResource(step),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanStats(editor: PlanEditor, currency: String) {
    val planned = editor.planned.size
    val rules = editor.sendingCount + editor.leavingCount
    Surface(modifier = Modifier.fillMaxWidth(), shape = PlanCardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            StatBlock(
                label = stringResource(R.string.budget_year_planner_stats_total_margin),
                value = editor.totalMargin.money(currency),
            ) {
                val total = editor.totalMargin
                if (total.signum() > 0) {
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        editor.marginShares.forEach { (category, value) ->
                            Box(
                                modifier = Modifier
                                    .weight(value.toFloat().coerceAtLeast(total.toFloat() * 0.02f))
                                    .height(6.dp)
                                    .background(categoryBrush(category, AnnualColors.success)),
                            )
                        }
                    }
                }
            }
            StatDivider()
            StatBlock(
                label = stringResource(R.string.budget_year_planner_stats_in_plan),
                value = pluralStringResource(R.plurals.budget_year_planner_categories, planned, planned),
                caption = editor.availableTotal?.let {
                    stringResource(R.string.budget_year_planner_stats_available_total, signedMoney(it, currency))
                },
                captionColor = if ((editor.availableTotal?.signum() ?: 0) < 0) AnnualColors.error else null,
            )
            StatDivider()
            StatBlock(
                label = stringResource(R.string.budget_year_planner_stats_surplus_rules),
                value = pluralStringResource(R.plurals.budget_year_planner_categories, rules, rules),
                caption = stringResource(
                    R.string.budget_year_planner_stats_surplus_rules_caption,
                    editor.sendingCount,
                    editor.leavingCount,
                ),
            )
        }
    }
}

@Composable
private fun StatBlock(
    label: String,
    value: String,
    caption: String? = null,
    captionColor: Color? = null,
    extra: @Composable () -> Unit = {},
) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        caption?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = captionColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        extra()
    }
}

@Composable
private fun StatDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun listSubtitle(editor: PlanEditor, id: Int, currency: String): AnnotatedString {
    val draft = editor.draft(id)
    val available = editor.available(id)
    val first = when {
        !draft.isInPlan -> stringResource(R.string.budget_year_planner_item_no_margin)
        editor.accounts.containsKey(id) && available.signum() < 0 ->
            stringResource(R.string.budget_year_planner_item_over, available.abs().money(currency))
        editor.accounts.containsKey(id) ->
            stringResource(R.string.budget_year_planner_item_available, available.money(currency))
        else -> stringResource(R.string.budget_year_planner_item_margin, draft.marginValue.money(currency))
    }
    val isOver = draft.isInPlan && editor.accounts.containsKey(id) && available.signum() < 0
    val parts = mutableListOf<String>()
    val incoming = editor.incomingSources(id)
    parts += when (draft.surplusMode) {
        SurplusMode.KEEP -> when {
            incoming.size == 1 -> stringResource(
                R.string.budget_year_planner_item_receives_from,
                editor.category(incoming.single())?.name.orEmpty(),
            )
            incoming.size > 1 ->
                pluralStringResource(R.plurals.budget_year_planner_item_receives_from_many, incoming.size, incoming.size)
            else -> stringResource(R.string.budget_year_planner_item_keeps)
        }
        SurplusMode.LEAVE -> stringResource(R.string.budget_year_planner_item_leaves)
        SurplusMode.SPLIT -> {
            val firstRoute = draft.routes.first()
            val destination = editor.category(firstRoute.destinationId)
            if (draft.routes.size == 1 && destination != null) {
                stringResource(R.string.budget_year_planner_item_sends, firstRoute.percentValue ?: 0, destination.name)
            } else {
                pluralStringResource(R.plurals.budget_year_planner_item_sends_many, draft.routes.size, draft.routes.size)
            }
        }
    }
    val errorColor = AnnualColors.error
    return buildAnnotatedString {
        if (isOver) {
            withStyle(SpanStyle(color = errorColor, fontWeight = FontWeight.SemiBold)) { append(first) }
        } else {
            append(first)
        }
        parts.forEach {
            append(", ")
            append(it)
        }
    }
}

@Composable
private fun PlanListRow(category: EditorCategory, subtitle: AnnotatedString, hasErrors: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PlanRowShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (hasErrors) BorderStroke(1.dp, AnnualColors.error.copy(alpha = 0.6f)) else null,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CategoryIcon(category, size = 36)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AddCategoryChip(category: EditorCategory, onClick: () -> Unit) {
    val description = stringResource(R.string.budget_year_planner_list_add, category.name)
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategoryIcon(category, size = 28)
            Text(text = category.name, style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
    }
}
/*endregion*/

/*region Detail*/

@Composable
private fun CategoryPlanDetail(
    year: Int,
    category: EditorCategory,
    editor: PlanEditor,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    val spacing = LocalSpacing.current
    val id = category.id
    val draft = editor.draft(id)
    LazyColumn(
        contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.medium),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CategoryIcon(category, size = 40)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    editor.yearBudgets[id]?.takeIf { it.signum() > 0 }?.let {
                        Text(
                            text = stringResource(R.string.budget_year_planner_detail_year_budget, year, it.money(currency)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item(key = "remove") {
            TextButton(onClick = { onEvent(Event.CategoryRemoved(id)) }) {
                Text(
                    text = stringResource(R.string.budget_year_planner_detail_remove),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "account") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepTitle(step = 1, text = stringResource(R.string.budget_year_planner_account_title))
                AccountCard(category = category, editor = editor, draft = draft, currency = currency, onEvent = onEvent)
            }
        }
        item(key = "surplus") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepTitle(step = 2, text = stringResource(R.string.budget_year_planner_surplus_title))
                SurplusOptions(mode = draft.surplusMode, onSelected = { onEvent(Event.SurplusModeSelected(id, it)) })
                if (draft.surplusMode == SurplusMode.SPLIT) {
                    SplitCard(category = category, editor = editor, draft = draft, onEvent = onEvent)
                }
                editor.errors(id).forEach { error ->
                    Text(text = planErrorText(error), style = MaterialTheme.typography.bodySmall, color = AnnualColors.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.budget_year_planner_surplus_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountCard(
    category: EditorCategory,
    editor: PlanEditor,
    draft: PlanDraft,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    val id = category.id
    val account = editor.accounts[id]?.account
    val available = editor.available(id)
    var isEditingMargin by remember(id) { mutableStateOf(false) }
    var isMenuOpen by remember(id) { mutableStateOf(false) }
    var isMoveOpen by remember(id) { mutableStateOf(false) }
    fun signOf(value: BigDecimal) = if (value.signum() < 0) "− " else "+ "

    Surface(modifier = Modifier.fillMaxWidth(), shape = PlanCardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!draft.isInPlan) {
                Text(
                    text = stringResource(R.string.budget_year_planner_account_no_margin),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = {
                    onEvent(Event.MarginAdded(id))
                    isEditingMargin = true
                }) {
                    Text(stringResource(R.string.budget_year_planner_account_set_margin))
                }
                return@Column
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.budget_year_planner_account_margin),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (isEditingMargin || !draft.isMarginValid) {
                    // Opens focused with the amount selected, so typing replaces it.
                    var fieldValue by remember(id, isEditingMargin) {
                        mutableStateOf(TextFieldValue(draft.margin, TextRange(0, draft.margin.length)))
                    }
                    if (fieldValue.text != draft.margin) {
                        fieldValue = TextFieldValue(draft.margin, TextRange(draft.margin.length))
                    }
                    val focusRequester = remember { FocusRequester() }
                    LaunchedEffect(isEditingMargin) {
                        if (isEditingMargin) focusRequester.requestFocus()
                    }
                    OutlinedTextField(
                        value = fieldValue,
                        onValueChange = {
                            fieldValue = it
                            if (it.text != draft.margin) onEvent(Event.MarginUpdated(id, it.text))
                        },
                        modifier = Modifier.width(150.dp).focusRequester(focusRequester),
                        singleLine = true,
                        isError = !draft.isMarginValid,
                        label = { Text(stringResource(R.string.budget_year_planner_account_margin_for, category.name), maxLines = 1) },
                        suffix = { Text(currencySymbol(currency)) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (draft.isMarginValid) isEditingMargin = false }),
                        shape = MaterialTheme.shapes.medium,
                        colors = mfOutlinedTextFieldColors(),
                    )
                } else {
                    Box {
                        IconButton(onClick = { isMenuOpen = true }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.budget_year_planner_account_edit_for, category.name),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                            MenuOption(
                                icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                title = stringResource(R.string.budget_year_planner_account_change_value),
                                help = stringResource(R.string.budget_year_planner_account_change_value_help),
                                onClick = {
                                    isMenuOpen = false
                                    isEditingMargin = true
                                },
                            )
                            MenuOption(
                                icon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
                                title = stringResource(R.string.budget_year_planner_account_move),
                                help = stringResource(R.string.budget_year_planner_account_move_help),
                                isEnabled = available.signum() > 0,
                                onClick = {
                                    isMenuOpen = false
                                    isMoveOpen = true
                                },
                            )
                        }
                    }
                    Text(
                        text = draft.marginValue.money(currency),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (account != null) {
                if (account.keptSurplus.signum() != 0) {
                    AccountRow(
                        label = stringResource(R.string.budget_year_planner_account_kept),
                        value = signOf(account.keptSurplus) + account.keptSurplus.abs().money(currency),
                        color = AnnualColors.success,
                    )
                }
                if (account.overspent.signum() != 0) {
                    AccountRow(
                        label = stringResource(R.string.budget_year_planner_account_overspent),
                        value = "− " + account.overspent.abs().money(currency),
                        color = AnnualColors.error,
                    )
                }
                if (account.received.signum() != 0) {
                    AccountRow(
                        label = stringResource(R.string.budget_year_planner_account_received),
                        value = signOf(account.received) + account.received.abs().money(currency),
                        color = AnnualColors.success,
                    )
                }
                if (account.thisMonthRemaining.signum() != 0) {
                    AccountRow(
                        label = stringResource(R.string.budget_year_planner_account_this_month),
                        value = signOf(account.thisMonthRemaining) + account.thisMonthRemaining.abs().money(currency),
                    )
                }
            }
            editor.movesOf(id).forEach { move ->
                MoveRow(move = move, categoryId = id, editor = editor, currency = currency, onEvent = onEvent)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.budget_year_planner_account_available),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = signedMoney(available, currency),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (available.signum() < 0) AnnualColors.error else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (available.signum() < 0) {
                Text(
                    text = stringResource(R.string.budget_year_planner_account_over, available.abs().money(currency)),
                    style = MaterialTheme.typography.bodySmall,
                    color = AnnualColors.error,
                )
            }
            if (account == null) {
                Text(
                    text = stringResource(R.string.budget_year_planner_account_after_save),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (isMoveOpen) {
        MoveDialog(
            category = category,
            available = available,
            destinations = editor.categories.filter { it.id != id },
            currency = currency,
            onDismiss = { isMoveOpen = false },
            onMove = { destinationId, amount ->
                onEvent(Event.MoveAdded(id, destinationId, amount))
                isMoveOpen = false
            },
        )
    }
}

@Composable
private fun MenuOption(
    icon: @Composable () -> Unit,
    title: String,
    help: String,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
) {
    DropdownMenuItem(
        text = {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = help,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        leadingIcon = icon,
        enabled = isEnabled,
        onClick = onClick,
        modifier = Modifier.width(300.dp),
    )
}

@Composable
private fun AccountRow(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun MoveRow(move: MoveDraft, categoryId: Int, editor: PlanEditor, currency: String, onEvent: (Event) -> Unit) {
    val amount = move.amountFor(categoryId)
    val isOut = amount.signum() < 0
    val other = editor.category(if (isOut) move.move.destinationCategoryId else move.move.sourceCategoryId)
    val label = when {
        isOut && move.move.destinationCategoryId == null -> stringResource(R.string.budget_year_planner_account_moved_out)
        isOut -> stringResource(R.string.budget_year_planner_account_moved_to, other?.name.orEmpty())
        else -> stringResource(R.string.budget_year_planner_account_moved_from, other?.name.orEmpty())
    }
    val timestamp = move.move.movedTimestamp
    val locale = appLocale()
    val date = remember(timestamp, locale) {
        timestamp?.takeIf { it > 0 }?.let {
            SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale).format(Date(it * 1000))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                other?.let { CategoryIcon(it, size = 20) }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (move.move.id == null) {
                AnnualChip(
                    label = stringResource(R.string.budget_year_planner_account_not_saved),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else if (date != null) {
                Text(
                    text = stringResource(R.string.budget_year_planner_account_moved_on, date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (isOut) {
            IconButton(onClick = { onEvent(Event.MoveUndone(move.key)) }, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.budget_year_planner_account_undo_move),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = (if (isOut) "− " else "+ ") + amount.abs().money(currency),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SurplusOptions(mode: SurplusMode, onSelected: (SurplusMode) -> Unit) {
    val options = listOf(
        SurplusMode.KEEP to R.string.budget_year_planner_surplus_keep,
        SurplusMode.LEAVE to R.string.budget_year_planner_surplus_leave,
        SurplusMode.SPLIT to R.string.budget_year_planner_surplus_split,
    )
    Surface(modifier = Modifier.fillMaxWidth(), shape = PlanRowShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            options.forEach { (option, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = mode == option, role = Role.RadioButton, onClick = { onSelected(option) })
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = mode == option, onClick = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(label), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun SplitCard(category: EditorCategory, editor: PlanEditor, draft: PlanDraft, onEvent: (Event) -> Unit) {
    val id = category.id
    val total = draft.totalPercent
    val rest = draft.restPercent
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        AnnualColors.warning,
    )
    val restColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
    val pickDestination = stringResource(R.string.budget_year_planner_surplus_pick_destination)
    val segments = draft.routes.mapIndexed { index, route ->
        val destination = editor.category(route.destinationId)
        Segment(
            key = route.key.toString(),
            label = destination?.name ?: pickDestination,
            percent = route.percent.trim().toIntOrNull() ?: 0,
            brush = if (total > 100) {
                Brush.linearGradient(listOf(AnnualColors.error, AnnualColors.error))
            } else {
                categoryBrush(destination, palette[index % palette.size])
            },
        )
    } + if (rest > 0) {
        listOf(
            Segment(
                key = "rest",
                label = stringResource(R.string.budget_year_planner_surplus_rest_label),
                percent = rest,
                brush = Brush.linearGradient(listOf(restColor, restColor)),
            ),
        )
    } else {
        emptyList()
    }
    val scale = maxOf(total, 100).toFloat()
    val destinations = editor.categories.filter { it.id != id }

    Surface(modifier = Modifier.fillMaxWidth(), shape = PlanCardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                segments.filter { it.percent > 0 }.forEach { segment ->
                    Box(
                        modifier = Modifier
                            .weight(segment.percent / scale)
                            .height(10.dp)
                            .background(segment.brush),
                    )
                }
                val empty = (scale - segments.sumOf { it.percent }) / scale
                if (empty > 0f) Spacer(modifier = Modifier.weight(empty))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                segments.forEach { segment ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(segment.brush),
                        )
                        Text(
                            text = segment.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(text = "${segment.percent}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            draft.routes.forEach { route ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Filled.SubdirectoryArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    CategoryPicker(
                        label = stringResource(R.string.budget_year_planner_surplus_destination),
                        selected = editor.category(route.destinationId),
                        placeholder = pickDestination,
                        options = destinations,
                        onSelected = { onEvent(Event.RouteDestinationUpdated(id, route.key, it.id)) },
                        modifier = Modifier.weight(1f),
                    )
                    val percentDescription = stringResource(R.string.budget_year_planner_surplus_percent_for, category.name)
                    OutlinedTextField(
                        value = route.percent,
                        onValueChange = { onEvent(Event.RoutePercentUpdated(id, route.key, it)) },
                        modifier = Modifier
                            .width(84.dp)
                            .semantics { contentDescription = percentDescription },
                        singleLine = true,
                        isError = !route.isPercentValid || total > 100,
                        suffix = { Text("%") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = MaterialTheme.shapes.medium,
                        colors = mfOutlinedTextFieldColors(),
                    )
                    IconButton(onClick = { onEvent(Event.RouteRemoved(id, route.key)) }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.budget_year_planner_surplus_remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            TextButton(onClick = { onEvent(Event.RouteAdded(id)) }, enabled = total < 100) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.budget_year_planner_surplus_add))
            }
            if (rest > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(R.string.budget_year_planner_surplus_rest, rest),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val keepsRest = draft.keepsRest
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = keepsRest,
                        onClick = { onEvent(Event.RestSelected(id, keeps = true)) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text(stringResource(R.string.budget_year_planner_surplus_keep), maxLines = 2) }
                    SegmentedButton(
                        selected = !keepsRest,
                        onClick = { onEvent(Event.RestSelected(id, keeps = false)) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text(stringResource(R.string.budget_year_planner_surplus_leave), maxLines = 2) }
                }
            }
        }
    }
}

private data class Segment(val key: String, val label: String, val percent: Int, val brush: Brush)

@Composable
private fun MoveDialog(
    category: EditorCategory,
    available: BigDecimal,
    destinations: List<EditorCategory>,
    currency: String,
    onDismiss: () -> Unit,
    onMove: (destinationId: Int?, amount: BigDecimal) -> Unit,
) {
    var amount by rememberSaveable { mutableStateOf("") }
    var hasDestination by rememberSaveable { mutableStateOf(false) }
    var destinationId by rememberSaveable { mutableStateOf<Int?>(null) }
    val value = if (YearPlanContract.isMoneyText(amount)) YearPlanContract.parseMoney(amount) else null
    val isAmountValid = amount.isNotBlank() && value != null && value.signum() > 0 && value <= available
    val outOfBudget = stringResource(R.string.budget_year_planner_move_out_of_budget)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = stringResource(R.string.budget_year_planner_move_title, category.name),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.budget_year_planner_move_available, available.money(currency)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.budget_year_planner_move_amount)) },
                    suffix = { Text(currencySymbol(currency)) },
                    isError = amount.isNotBlank() && !isAmountValid,
                    supportingText = if (amount.isNotBlank() && !isAmountValid) {
                        { Text(stringResource(R.string.budget_year_planner_move_invalid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    colors = mfOutlinedTextFieldColors(),
                )
                val outOfBudgetOption = remember(outOfBudget) { EditorCategory(OUT_OF_BUDGET_ID, outOfBudget, null, null) }
                CategoryPicker(
                    label = stringResource(R.string.budget_year_planner_move_destination),
                    selected = if (hasDestination) destinationId?.let { id -> destinations.firstOrNull { it.id == id } } ?: outOfBudgetOption else null,
                    placeholder = stringResource(R.string.budget_year_planner_surplus_pick_destination),
                    options = listOf(outOfBudgetOption) + destinations,
                    onSelected = {
                        hasDestination = true
                        destinationId = it.id.takeIf { id -> id != OUT_OF_BUDGET_ID }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { value?.let { onMove(destinationId, it) } },
                enabled = isAmountValid && hasDestination,
            ) { Text(stringResource(R.string.budget_year_planner_move_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private const val OUT_OF_BUDGET_ID = -1

/** Picks one category in the app's searchable selection sheet. */
@Composable
private fun CategoryPicker(
    label: String,
    selected: EditorCategory?,
    placeholder: String,
    options: List<EditorCategory>,
    onSelected: (EditorCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    MFSelectionField(
        label = label,
        placeholder = placeholder,
        items = options,
        selectedItems = listOfNotNull(selected),
        itemLabel = { it.name },
        onSelectionChange = { selection -> selection.firstOrNull()?.let(onSelected) },
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        itemLeadingContent = { CategoryIcon(it, size = 36) },
    )
}
/*endregion*/

/*region Small blocks*/

/** A category's colored circle with its icon scaled to the circle, legible at any size. */
@Composable
private fun CategoryIcon(category: EditorCategory, size: Int) {
    val isOutOfBudget = category.id == OUT_OF_BUDGET_ID
    val gradient = colorGradientColors(category.colorGradient)
    val hasGradient = !isOutOfBudget && !gradient.isTransparent
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                if (hasGradient) {
                    Brush.linearGradient(listOf(gradient.start, gradient.end))
                } else {
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer),
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isOutOfBudget) Icons.AutoMirrored.Filled.Logout else categoryIconForKey(category.iconKey),
            contentDescription = null,
            tint = when {
                !hasGradient -> MaterialTheme.colorScheme.onPrimaryContainer
                gradient.start.luminance() < 0.62f -> Color.White
                else -> Color.Black
            },
            modifier = Modifier.size((size * 0.56f).dp),
        )
    }
}

@Composable
private fun categoryBrush(category: EditorCategory?, fallback: Color): Brush {
    val gradient = colorGradientColors(category?.colorGradient)
    return if (category == null || gradient.isTransparent) {
        Brush.linearGradient(listOf(fallback, fallback))
    } else {
        Brush.linearGradient(listOf(gradient.start, gradient.end))
    }
}

/** Money with a typographic minus glued to the amount, so a negative value can't be read as positive. */
@Composable
private fun signedMoney(value: BigDecimal, currency: String): String =
    if (value.signum() < 0) "−" + value.abs().money(currency) else value.money(currency)

@Composable
private fun currencySymbol(currency: String): String {
    val locale = appLocale()
    return remember(currency, locale) {
        runCatching { Currency.getInstance(currency).getSymbol(locale) }.getOrDefault(currency)
    }
}

@Composable
private fun StepTitle(step: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StepNumber(number = step, color = MaterialTheme.colorScheme.primary, size = 24)
        Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepNumber(number: Int, color: Color, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = number.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun Overline(text: String, count: Int) {
    Row(modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(
            text = text.uppercase(appLocale()),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = count.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MutedNote(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PlanMessage(text: String, isError: Boolean = false) {
    val color = if (isError) AnnualColors.error else AnnualColors.info
    Surface(modifier = Modifier.fillMaxWidth(), shape = PlanRowShape, color = color.copy(alpha = 0.12f)) {
        Text(text = text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun editorErrorText(error: EditorError?): String? = when (error) {
    null -> null
    EditorError.INVALID -> stringResource(R.string.error_generic)
    EditorError.CONFLICT -> stringResource(R.string.budget_year_planner_conflict)
    EditorError.GENERIC -> stringResource(R.string.error_generic)
}

@Composable
private fun planErrorText(error: PlanError): String = stringResource(
    when (error) {
        PlanError.PERCENT -> R.string.budget_year_planner_error_percent
        PlanError.DESTINATION -> R.string.budget_year_planner_error_destination
        PlanError.DUPLICATE -> R.string.budget_year_planner_error_duplicate
        PlanError.TOTAL -> R.string.budget_year_planner_error_total
        PlanError.MARGIN -> R.string.budget_year_planner_error_margin
    },
)
/*endregion*/
