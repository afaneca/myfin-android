package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.AnnualPlanAccount
import com.afaneca.myfin.domain.model.AnnualPlanAccountMove
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanMonth
import com.afaneca.myfin.domain.model.AnnualPlanMove
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.CategoryAmount
import com.afaneca.myfin.domain.model.LeftBudgetMonth
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.YearSummaryTotals
import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.ToJson
import java.math.BigDecimal
import java.math.RoundingMode

/*region Year-to-date summary (GET budgets/annual/{year}/summary)*/
@JsonClass(generateAdapter = true)
data class BudgetYearSummaryDto(
    @Json(name = "year") val year: Int,
    @Json(name = "last_month_to_date") val lastMonthToDate: Int?,
    @Json(name = "budget_months") val budgetMonths: List<Int>? = null,
    @Json(name = "categories") val categories: List<YearSummaryCategoryDto>? = null,
    @Json(name = "totals") val totals: YearSummaryTotalsDto? = null,
)

@JsonClass(generateAdapter = true)
data class YearSummaryTotalsDto(
    @Json(name = "planned_ytd") val plannedYtd: Double?,
    @Json(name = "actual_ytd") val actualYtd: Double?,
    @Json(name = "unbudgeted_actual_ytd") val unbudgetedActualYtd: Double?,
    @Json(name = "planned_year") val plannedYear: Double?,
    /** Income totals come from newer servers only. */
    @Json(name = "planned_income_ytd") val plannedIncomeYtd: Double? = null,
    @Json(name = "actual_income_ytd") val actualIncomeYtd: Double? = null,
    @Json(name = "planned_income_year") val plannedIncomeYear: Double? = null,
)

@JsonClass(generateAdapter = true)
data class YearSummaryCategoryDto(
    @Json(name = "category_id") val categoryId: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "color_gradient") val colorGradient: String? = null,
    @Json(name = "icon_key") val iconKey: String? = null,
    @Json(name = "exclude_from_budgets") val excludeFromBudgets: Int? = null,
    @Json(name = "months") val months: List<YearSummaryMonthDto>? = null,
    @Json(name = "planned_ytd") val plannedYtd: Double?,
    @Json(name = "actual_ytd") val actualYtd: Double?,
    @Json(name = "unbudgeted_actual_ytd") val unbudgetedActualYtd: Double?,
    @Json(name = "planned_year") val plannedYear: Double?,
)

@JsonClass(generateAdapter = true)
data class YearSummaryMonthDto(
    @Json(name = "month") val month: Int,
    @Json(name = "has_budget") val hasBudget: Boolean?,
    @Json(name = "planned") val planned: Double?,
    @Json(name = "actual") val actual: Double?,
)
/*endregion*/

/*region Annual plan overview (GET budgets/annual/{year})*/
@JsonClass(generateAdapter = true)
data class AnnualPlanOverviewDto(
    @Json(name = "enabled") val enabled: Boolean?,
    @Json(name = "year") val year: Int,
    @Json(name = "current_month") val currentMonth: Int? = null,
    @Json(name = "closed_months") val closedMonths: Int? = null,
    @Json(name = "inherited") val inherited: Boolean? = null,
    @Json(name = "categories") val categories: List<AnnualPlanCategoryDto>? = null,
    @Json(name = "left_budget") val leftBudget: AnnualPlanLeftBudgetDto? = null,
    @Json(name = "totals") val totals: AnnualPlanTotalsDto? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanCategoryDto(
    @Json(name = "category_id") val categoryId: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "color_gradient") val colorGradient: String? = null,
    @Json(name = "icon_key") val iconKey: String? = null,
    @Json(name = "margin") val margin: Double?,
    @Json(name = "closed_pool") val closedPool: Double?,
    @Json(name = "this_month_remaining") val thisMonthRemaining: Double?,
    @Json(name = "free_now") val freeNow: Double?,
    @Json(name = "envelope") val envelope: Double?,
    @Json(name = "spent_ytd") val spentYtd: Double?,
    @Json(name = "expected_to_date") val expectedToDate: Double?,
    @Json(name = "received") val received: Double?,
    @Json(name = "routed_out") val routedOut: Double?,
    @Json(name = "pace") val pace: String?,
    @Json(name = "received_from") val receivedFrom: List<CategoryAmountDto>? = null,
    @Json(name = "routed_to") val routedTo: List<CategoryAmountDto>? = null,
    @Json(name = "months") val months: List<AnnualPlanMonthDto>? = null,
    @Json(name = "keep_surplus") val keepSurplus: Boolean? = null,
    @Json(name = "account") val account: AnnualPlanAccountDto? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanAccountDto(
    @Json(name = "margin") val margin: Double?,
    @Json(name = "kept_surplus") val keptSurplus: Double?,
    @Json(name = "overspent") val overspent: Double?,
    @Json(name = "left_budget") val leftBudget: Double?,
    @Json(name = "received") val received: Double?,
    @Json(name = "routed_out") val routedOut: Double?,
    @Json(name = "moves") val moves: List<AnnualPlanAccountMoveDto>? = null,
    @Json(name = "this_month_remaining") val thisMonthRemaining: Double?,
    @Json(name = "free_now") val freeNow: Double?,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanAccountMoveDto(
    @Json(name = "move_id") val moveId: Long?,
    @Json(name = "category_id") val categoryId: Int? = null,
    @Json(name = "amount") val amount: Double?,
    @Json(name = "moved_timestamp") val movedTimestamp: Long?,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanMonthDto(
    @Json(name = "month") val month: Int,
    @Json(name = "has_budget") val hasBudget: Boolean?,
    @Json(name = "is_estimate") val isEstimate: Boolean?,
    @Json(name = "is_closed") val isClosed: Boolean?,
    @Json(name = "planned") val planned: Double?,
    @Json(name = "actual") val actual: Double?,
    @Json(name = "routed_out") val routedOut: Double?,
    @Json(name = "received") val received: Double?,
    @Json(name = "routed_to") val routedTo: List<CategoryAmountDto>? = null,
    @Json(name = "received_from") val receivedFrom: List<CategoryAmountDto>? = null,
)

@JsonClass(generateAdapter = true)
data class CategoryAmountDto(
    @Json(name = "category_id") val categoryId: Int?,
    @Json(name = "amount") val amount: Double?,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanLeftBudgetDto(
    @Json(name = "total") val total: Double?,
    @Json(name = "moved") val moved: Double? = null,
    @Json(name = "months") val months: List<AnnualPlanLeftBudgetMonthDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanLeftBudgetMonthDto(
    @Json(name = "month") val month: Int,
    @Json(name = "amount") val amount: Double?,
    @Json(name = "categories") val categories: List<CategoryAmountDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanTotalsDto(
    @Json(name = "free_now") val freeNow: Double?,
    @Json(name = "categories_to_watch") val categoriesToWatch: Int?,
    @Json(name = "routed") val routed: Double?,
)
/*endregion*/

/*region Annual plan configuration (GET/PUT budgets/annual/{year}/config)*/
@JsonClass(generateAdapter = true)
data class AnnualPlanConfigDto(
    @Json(name = "year") val year: Int,
    @Json(name = "version") val version: Int?,
    @Json(name = "inherited") val inherited: Boolean?,
    @Json(name = "inherited_from_year") val inheritedFromYear: Int? = null,
    @Json(name = "plans") val plans: List<AnnualPlanMarginDto>? = null,
    @Json(name = "routes") val routes: List<AnnualPlanRouteDto>? = null,
    @Json(name = "moves") val moves: List<AnnualPlanMoveDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanMarginDto(
    @Json(name = "category_id") val categoryId: Int?,
    @Json(name = "margin") val margin: Double?,
    @Json(name = "keep_surplus") val keepSurplus: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanMoveDto(
    @Json(name = "move_id") val moveId: Long? = null,
    @Json(name = "source_category_id") val sourceCategoryId: Int?,
    @Json(name = "destination_category_id") val destinationCategoryId: Int?,
    @Json(name = "amount") val amount: Double?,
    @Json(name = "moved_timestamp") val movedTimestamp: Long? = null,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanRouteDto(
    @Json(name = "source_category_id") val sourceCategoryId: Int?,
    @Json(name = "destination_category_id") val destinationCategoryId: Int?,
    @Json(name = "percent") val percent: Int?,
)

@JsonClass(generateAdapter = true)
data class SaveAnnualPlanConfigRequestDto(
    @Json(name = "version") val version: Int,
    @Json(name = "plans") val plans: List<SaveAnnualPlanMarginDto>,
    @Json(name = "routes") val routes: List<AnnualPlanRouteDto>,
    @Json(name = "moves") val moves: List<SaveAnnualPlanMoveDto>,
)

/** Margins travel as strings with two decimals so the server parses exact cents. */
@JsonClass(generateAdapter = true)
data class SaveAnnualPlanMarginDto(
    @Json(name = "category_id") val categoryId: Int,
    @Json(name = "margin") val margin: String,
    @Json(name = "keep_surplus") val keepSurplus: Boolean,
)

/**
 * A move without a timestamp is new and the server stamps it. Serialized by [SaveAnnualPlanMoveJsonAdapter],
 * because the server needs an explicit null destination for money that leaves the budget.
 */
data class SaveAnnualPlanMoveDto(
    val sourceCategoryId: Int,
    val destinationCategoryId: Int?,
    val amount: String,
    val movedTimestamp: Long? = null,
)

object SaveAnnualPlanMoveJsonAdapter {
    @ToJson
    fun toJson(writer: JsonWriter, move: SaveAnnualPlanMoveDto) {
        writer.beginObject()
        writer.name("source_category_id").value(move.sourceCategoryId)
        writer.name("destination_category_id")
        val destination = move.destinationCategoryId
        if (destination == null) {
            val serializeNulls = writer.serializeNulls
            writer.serializeNulls = true
            writer.nullValue()
            writer.serializeNulls = serializeNulls
        } else {
            writer.value(destination)
        }
        writer.name("amount").value(move.amount)
        move.movedTimestamp?.let { writer.name("moved_timestamp").value(it) }
        writer.endObject()
    }

    @FromJson
    fun fromJson(reader: JsonReader): SaveAnnualPlanMoveDto {
        var source = 0
        var destination: Int? = null
        var amount = ""
        var timestamp: Long? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "source_category_id" -> source = reader.nextInt()
                "destination_category_id" ->
                    destination = if (reader.peek() == JsonReader.Token.NULL) reader.nextNull() else reader.nextInt()
                "amount" -> amount = reader.nextString()
                "moved_timestamp" -> timestamp = reader.nextLong()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return SaveAnnualPlanMoveDto(source, destination, amount, timestamp)
    }
}
/*endregion*/

/*region Annual planning switch (PUT users/annual-planning)*/
@JsonClass(generateAdapter = true)
data class AnnualPlanningRequestDto(
    @Json(name = "enabled") val enabled: Boolean,
)

@JsonClass(generateAdapter = true)
data class AnnualPlanningResponseDto(
    @Json(name = "annual_planning_enabled") val enabled: Boolean?,
)
/*endregion*/

private fun Double?.toMoney(): BigDecimal =
    this?.let { BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP) } ?: BigDecimal.ZERO.setScale(2)

private fun List<CategoryAmountDto>?.toDomain(): List<CategoryAmount> = orEmpty().mapNotNull { item ->
    item.categoryId?.let { CategoryAmount(it, item.amount.toMoney()) }
}

fun BudgetYearSummaryDto.toDomain(): BudgetYearSummary = BudgetYearSummary(
    year = year,
    lastMonthToDate = lastMonthToDate ?: 0,
    budgetMonths = budgetMonths.orEmpty(),
    categories = categories.orEmpty().mapNotNull { it.toDomain() },
    totals = YearSummaryTotals(
        plannedYtd = totals?.plannedYtd.toMoney(),
        actualYtd = totals?.actualYtd.toMoney(),
        unbudgetedActualYtd = totals?.unbudgetedActualYtd.toMoney(),
        plannedYear = totals?.plannedYear.toMoney(),
        plannedIncomeYtd = totals?.plannedIncomeYtd?.toMoney(),
        actualIncomeYtd = totals?.actualIncomeYtd?.toMoney(),
        plannedIncomeYear = totals?.plannedIncomeYear?.toMoney(),
    ),
)

private fun YearSummaryCategoryDto.toDomain(): YearSummaryCategory? {
    val id = categoryId ?: return null
    return YearSummaryCategory(
        id = id,
        name = name.orEmpty(),
        colorGradient = colorGradient,
        iconKey = iconKey,
        isExcludedFromBudgets = excludeFromBudgets == 1,
        months = months.orEmpty().map {
            YearSummaryMonth(
                month = it.month,
                hasBudget = it.hasBudget == true,
                planned = it.planned.toMoney(),
                actual = it.actual.toMoney(),
            )
        },
        plannedYtd = plannedYtd.toMoney(),
        actualYtd = actualYtd.toMoney(),
        unbudgetedActualYtd = unbudgetedActualYtd.toMoney(),
        plannedYear = plannedYear.toMoney(),
    )
}

fun AnnualPlanOverviewDto.toDomain(): AnnualPlanOverview {
    if (enabled != true) return AnnualPlanOverview(year = year, isEnabled = false)
    return AnnualPlanOverview(
        year = year,
        isEnabled = true,
        plan = AnnualPlanDetails(
            currentMonth = currentMonth ?: 0,
            closedMonths = closedMonths ?: 0,
            isInherited = inherited == true,
            categories = categories.orEmpty().mapNotNull { it.toDomain() },
            leftBudgetTotal = leftBudget?.total.toMoney(),
            leftBudgetMoved = leftBudget?.moved.toMoney(),
            leftBudgetMonths = leftBudget?.months.orEmpty().map {
                LeftBudgetMonth(it.month, it.amount.toMoney(), it.categories.toDomain())
            },
            totalFreeNow = totals?.freeNow.toMoney(),
            categoriesToWatch = totals?.categoriesToWatch ?: 0,
            totalRouted = totals?.routed.toMoney(),
        ),
    )
}

private fun String?.toPace(): AnnualPlanPace = when (this) {
    "green" -> AnnualPlanPace.GREEN
    "amber" -> AnnualPlanPace.AMBER
    "red" -> AnnualPlanPace.RED
    else -> AnnualPlanPace.NONE
}

private fun AnnualPlanCategoryDto.toDomain(): AnnualPlanCategory? {
    val id = categoryId ?: return null
    return AnnualPlanCategory(
        id = id,
        name = name.orEmpty(),
        colorGradient = colorGradient,
        iconKey = iconKey,
        margin = margin.toMoney(),
        closedPool = closedPool.toMoney(),
        thisMonthRemaining = thisMonthRemaining.toMoney(),
        freeNow = freeNow.toMoney(),
        envelope = envelope.toMoney(),
        spentYtd = spentYtd.toMoney(),
        expectedToDate = expectedToDate.toMoney(),
        received = received.toMoney(),
        routedOut = routedOut.toMoney(),
        pace = pace.toPace(),
        receivedFrom = receivedFrom.toDomain(),
        routedTo = routedTo.toDomain(),
        months = months.orEmpty().map {
            AnnualPlanMonth(
                month = it.month,
                hasBudget = it.hasBudget == true,
                isEstimate = it.isEstimate == true,
                isClosed = it.isClosed == true,
                planned = it.planned.toMoney(),
                actual = it.actual.toMoney(),
                routedOut = it.routedOut.toMoney(),
                received = it.received.toMoney(),
                routedTo = it.routedTo.toDomain(),
                receivedFrom = it.receivedFrom.toDomain(),
            )
        },
        keepsSurplus = keepSurplus != false,
        account = account?.toDomain(),
    )
}

private fun AnnualPlanAccountDto.toDomain() = AnnualPlanAccount(
    margin = margin.toMoney(),
    keptSurplus = keptSurplus.toMoney(),
    overspent = overspent.toMoney(),
    leftBudget = leftBudget.toMoney(),
    received = received.toMoney(),
    routedOut = routedOut.toMoney(),
    moves = moves.orEmpty().mapNotNull { move ->
        move.moveId?.let { AnnualPlanAccountMove(it, move.categoryId, move.amount.toMoney(), move.movedTimestamp ?: 0) }
    },
    thisMonthRemaining = thisMonthRemaining.toMoney(),
    freeNow = freeNow.toMoney(),
)

fun AnnualPlanConfigDto.toDomain(): AnnualPlanConfig = AnnualPlanConfig(
    year = year,
    version = version ?: 0,
    isInherited = inherited == true,
    inheritedFromYear = inheritedFromYear,
    margins = plans.orEmpty().mapNotNull { plan ->
        plan.categoryId?.let { AnnualPlanMargin(it, plan.margin.toMoney(), plan.keepSurplus != false) }
    },
    routes = routes.orEmpty().mapNotNull { route ->
        val source = route.sourceCategoryId ?: return@mapNotNull null
        val destination = route.destinationCategoryId ?: return@mapNotNull null
        AnnualPlanRoute(source, destination, route.percent ?: 0)
    },
    moves = moves.orEmpty().mapNotNull { move ->
        val source = move.sourceCategoryId ?: return@mapNotNull null
        AnnualPlanMove(move.moveId, source, move.destinationCategoryId, move.amount.toMoney(), move.movedTimestamp)
    },
)

fun AnnualPlanConfig.toSaveRequest(): SaveAnnualPlanConfigRequestDto = SaveAnnualPlanConfigRequestDto(
    version = version,
    plans = margins.map {
        SaveAnnualPlanMarginDto(
            categoryId = it.categoryId,
            margin = it.margin.max(BigDecimal.ZERO).toCentsString(),
            keepSurplus = it.keepsSurplus,
        )
    },
    routes = routes.map {
        AnnualPlanRouteDto(it.sourceCategoryId, it.destinationCategoryId, it.percent)
    },
    moves = moves.map {
        SaveAnnualPlanMoveDto(it.sourceCategoryId, it.destinationCategoryId, it.amount.toCentsString(), it.movedTimestamp)
    },
)

private fun BigDecimal.toCentsString(): String = setScale(2, RoundingMode.HALF_UP).toPlainString()
