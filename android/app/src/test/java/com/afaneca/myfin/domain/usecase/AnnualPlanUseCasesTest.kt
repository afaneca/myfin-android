package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanMove
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
import java.math.BigDecimal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnualPlanUseCasesTest {
    private val config = AnnualPlanConfig(
        year = 2026, version = 4, isInherited = false, inheritedFromYear = null,
        margins = listOf(AnnualPlanMargin(1, money("300")), AnnualPlanMargin(2, money("0"))),
        routes = listOf(AnnualPlanRoute(5, 1, 50), AnnualPlanRoute(5, 2, 30), AnnualPlanRoute(1, 2, 100)),
    )

    private val withPlan = SaveAnnualPlanConfigUseCase::withPlan

    @Test fun destinationsOfSurplusAndMovesJoinThePlanWithAZeroMargin() {
        val margins = listOf(AnnualPlanMargin(1, money("500"), keepsSurplus = false))
        val routes = listOf(AnnualPlanRoute(5, 9, 40))
        val moves = listOf(AnnualPlanMove(sourceCategoryId = 1, destinationCategoryId = 8, amount = money("20")))
        val updated = withPlan(config, margins, routes, moves)!!
        assertEquals(
            margins + AnnualPlanMargin(9, BigDecimal.ZERO) + AnnualPlanMargin(8, BigDecimal.ZERO),
            updated.margins,
        )
        assertEquals(routes, updated.routes)
        assertEquals(moves, updated.moves)
        assertEquals(4, updated.version)
    }

    @Test fun marginsMustBePositiveAndDistinct() {
        assertNull(withPlan(config, listOf(AnnualPlanMargin(1, money("-1"))), emptyList(), emptyList()))
        assertNull(
            withPlan(config, listOf(AnnualPlanMargin(1, money("1")), AnnualPlanMargin(1, money("2"))), emptyList(), emptyList()),
        )
    }

    @Test fun movesNeedAPlannedSourceAPositiveAmountAndAnotherDestination() {
        val margins = listOf(AnnualPlanMargin(1, money("300")))
        fun move(source: Int, destination: Int?, amount: String) = AnnualPlanMove(
            sourceCategoryId = source,
            destinationCategoryId = destination,
            amount = money(amount),
        )
        assertNotNull(withPlan(config, margins, emptyList(), listOf(move(1, null, "10"))))
        assertNull(withPlan(config, margins, emptyList(), listOf(move(2, null, "10"))))
        assertNull(withPlan(config, margins, emptyList(), listOf(move(1, null, "0"))))
        assertNull(withPlan(config, margins, emptyList(), listOf(move(1, 1, "10"))))
    }

    @Test fun routesAreValidatedPerSource() {
        val valid = SaveAnnualPlanConfigUseCase::areValidRoutes
        assertTrue(valid(listOf(AnnualPlanRoute(5, 1, 60), AnnualPlanRoute(5, 2, 40), AnnualPlanRoute(6, 1, 100))))
        assertFalse(valid(listOf(AnnualPlanRoute(5, 1, 0))))
        assertFalse(valid(listOf(AnnualPlanRoute(5, 1, 101))))
        assertFalse(valid(listOf(AnnualPlanRoute(5, 5, 10))))
        assertFalse(valid(listOf(AnnualPlanRoute(5, 1, 10), AnnualPlanRoute(5, 1, 20))))
        assertFalse(valid(listOf(AnnualPlanRoute(5, 1, 60), AnnualPlanRoute(5, 2, 50))))
    }

    @Test fun saveMapsAVersionConflict() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { saveResult = { Result.Error(DomainError.Conflict) } }
        val result = SaveAnnualPlanConfigUseCase(gateway)(
            SaveAnnualPlanConfigUseCase.Params(config, listOf(AnnualPlanMargin(1, money("10"))), emptyList(), emptyList()),
        )
        assertEquals(Result.Error(SaveAnnualPlanConfigUseCase.FeatureError.Conflict), result)
        assertEquals(4, gateway.savedConfigs.single().version)
    }

    @Test fun invalidInputIsNotSent() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val result = SaveAnnualPlanConfigUseCase(gateway)(
            SaveAnnualPlanConfigUseCase.Params(config, config.margins, listOf(AnnualPlanRoute(5, 5, 10)), emptyList()),
        )
        assertEquals(Result.Error(SaveAnnualPlanConfigUseCase.FeatureError.InvalidInput), result)
        assertTrue(gateway.savedConfigs.isEmpty())
    }

    @Test fun togglingAFavoriteAddsAndRemovesIt() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val toggle = ToggleFavoriteCategoryUseCase(gateway)
        assertEquals(setOf(3), toggle(3))
        assertEquals(setOf(3, 4), toggle(4))
        assertEquals(setOf(4), toggle(3))
        assertEquals(setOf(4), GetFavoriteCategoriesUseCase(gateway)())
    }

    @Test fun budgetRowsAreNullWhenAnnualPlanningIsOff() = runTest {
        val gateway = FakeAnnualPlanGateway()
        assertEquals(Result.Success(null), GetBudgetAnnualRowsUseCase(gateway)(2026, 3))
        assertTrue(gateway.summaryRequests.isEmpty())
    }

    @Test fun budgetRowsToleratePartialFailures() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            overview = { Result.Success(AnnualPlanOverview(it, true, annualPlanDetails())) }
            config = { Result.Error(DomainError.Network) }
        }
        val result = GetBudgetAnnualRowsUseCase(gateway)(2026, 3)
        assertNotNull((result as Result.Success).data?.rows?.get(1))
    }
}
