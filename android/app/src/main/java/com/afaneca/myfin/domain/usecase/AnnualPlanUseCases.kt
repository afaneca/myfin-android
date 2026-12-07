package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.model.BudgetAnnualRows
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.buildBudgetAnnualRows
import com.afaneca.myfin.domain.repository.AnnualPlanGateway
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.math.BigDecimal
import javax.inject.Inject

class GetBudgetYearSummaryUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    suspend operator fun invoke(year: Int): Result<BudgetYearSummary, DomainError> =
        annualPlanGateway.getBudgetYearSummary(year)
}

class GetAnnualPlanOverviewUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    suspend operator fun invoke(year: Int): Result<AnnualPlanOverview, DomainError> =
        annualPlanGateway.getAnnualPlanOverview(year)
}

class GetAnnualPlanConfigUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    suspend operator fun invoke(year: Int): Result<AnnualPlanConfig, DomainError> =
        annualPlanGateway.getAnnualPlanConfig(year)
}

/**
 * Saves the yearly margins or the leftover destinations of a year. Monthly budgets never change:
 * margins only add a yearly allowance, and routes only decide where closed months' leftovers go.
 */
class SaveAnnualPlanConfigUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    sealed interface Params {
        val config: AnnualPlanConfig

        /** Replaces the margins; leftover destinations that lost their margin are dropped. */
        data class Margins(
            override val config: AnnualPlanConfig,
            val margins: List<AnnualPlanMargin>,
        ) : Params

        /** Replaces the leftover destinations; destinations without a margin join with a margin of 0. */
        data class Routes(
            override val config: AnnualPlanConfig,
            val routes: List<AnnualPlanRoute>,
        ) : Params
    }

    sealed interface FeatureError {
        /** Margins must be zero or more; each source needs valid, distinct destinations totalling at most 100%. */
        data object InvalidInput : FeatureError

        /** The configuration changed elsewhere; reload it before saving again. */
        data object Conflict : FeatureError
        data object GenericError : FeatureError
    }

    suspend operator fun invoke(params: Params): Result<AnnualPlanConfig, FeatureError> {
        val updated = when (params) {
            is Params.Margins -> withMargins(params.config, params.margins)
            is Params.Routes -> withRoutes(params.config, params.routes)
        } ?: return Result.Error(FeatureError.InvalidInput)
        return when (val result = annualPlanGateway.saveAnnualPlanConfig(updated)) {
            is Result.Success -> result
            is Result.Error -> Result.Error(
                if (result.error == DomainError.Conflict) FeatureError.Conflict else FeatureError.GenericError,
            )
        }
    }

    companion object {
        fun withMargins(config: AnnualPlanConfig, margins: List<AnnualPlanMargin>): AnnualPlanConfig? {
            if (margins.any { it.margin.signum() < 0 }) return null
            if (margins.map { it.categoryId }.toSet().size != margins.size) return null
            val plannedIds = margins.map { it.categoryId }.toSet()
            return config.copy(
                margins = margins,
                routes = config.routes.filter { it.destinationCategoryId in plannedIds },
            )
        }

        fun withRoutes(config: AnnualPlanConfig, routes: List<AnnualPlanRoute>): AnnualPlanConfig? {
            if (!areValidRoutes(routes)) return null
            val plannedIds = config.margins.map { it.categoryId }.toSet()
            val joining = routes.map { it.destinationCategoryId }
                .distinct()
                .filterNot { it in plannedIds }
                .map { AnnualPlanMargin(it, BigDecimal.ZERO) }
            return config.copy(margins = config.margins + joining, routes = routes)
        }

        fun areValidRoutes(routes: List<AnnualPlanRoute>): Boolean = routes
            .groupBy { it.sourceCategoryId }
            .all { (source, sourceRoutes) ->
                sourceRoutes.all { it.percent in 1..100 && it.destinationCategoryId != source } &&
                    sourceRoutes.map { it.destinationCategoryId }.toSet().size == sourceRoutes.size &&
                    sourceRoutes.sumOf { it.percent } <= 100
            }
    }
}

class GetAnnualPlanningEnabledUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    /** Null when the instance does not support annual planning. */
    operator fun invoke(): Boolean? = annualPlanGateway.getAnnualPlanningEnabled()
}

class SetAnnualPlanningEnabledUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    suspend operator fun invoke(enabled: Boolean): Result<Boolean, DomainError> =
        annualPlanGateway.setAnnualPlanningEnabled(enabled)
}

class GetFavoriteCategoriesUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    suspend operator fun invoke(): Set<Int> = annualPlanGateway.getFavoriteCategoryIds()
}

class ToggleFavoriteCategoryUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    /** Adds or removes the category from the favorites and returns the new set. */
    suspend operator fun invoke(categoryId: Int): Set<Int> {
        val current = annualPlanGateway.getFavoriteCategoryIds()
        val updated = if (categoryId in current) current - categoryId else current + categoryId
        annualPlanGateway.setFavoriteCategoryIds(updated)
        return updated
    }
}

/**
 * Loads what the yearly plan says about each category of one monthly budget. Succeeds with null when
 * annual planning is off, so screens can simply show nothing.
 */
class GetBudgetAnnualRowsUseCase @Inject constructor(
    private val annualPlanGateway: AnnualPlanGateway,
) {
    suspend operator fun invoke(year: Int, month: Int): Result<BudgetAnnualRows?, DomainError> = coroutineScope {
        val overview = when (val result = annualPlanGateway.getAnnualPlanOverview(year)) {
            is Result.Error -> return@coroutineScope result
            is Result.Success -> result.data
        }
        val plan = overview.plan
        if (!overview.isEnabled || plan == null) return@coroutineScope Result.Success(null)
        val summary = async { annualPlanGateway.getBudgetYearSummary(year) }
        val config = async { annualPlanGateway.getAnnualPlanConfig(year) }
        Result.Success(
            buildBudgetAnnualRows(
                year = year,
                month = month,
                plan = plan,
                summary = (summary.await() as? Result.Success)?.data,
                config = (config.await() as? Result.Success)?.data,
            ),
        )
    }
}
