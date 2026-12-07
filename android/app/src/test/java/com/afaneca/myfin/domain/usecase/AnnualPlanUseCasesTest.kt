package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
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

    @Test fun marginsKeepRoutesWhoseDestinationIsStillPlannedWhateverTheSource() {
        val updated = SaveAnnualPlanConfigUseCase.withMargins(config, listOf(AnnualPlanMargin(1, money("500"))))
        assertEquals(listOf(AnnualPlanMargin(1, money("500"))), updated?.margins)
        // Category 5 has no margin of its own but can still send its leftovers to category 1.
        assertEquals(listOf(AnnualPlanRoute(5, 1, 50)), updated?.routes)
    }

    @Test fun marginsRejectNegativeOrRepeatedCategories() {
        assertNull(SaveAnnualPlanConfigUseCase.withMargins(config, listOf(AnnualPlanMargin(1, money("-1")))))
        assertNull(
            SaveAnnualPlanConfigUseCase.withMargins(
                config,
                listOf(AnnualPlanMargin(1, money("1")), AnnualPlanMargin(1, money("2"))),
            ),
        )
    }

    @Test fun routesAddDestinationsWithoutAMarginAtZero() {
        val updated = SaveAnnualPlanConfigUseCase.withRoutes(config, listOf(AnnualPlanRoute(5, 9, 40)))
        assertEquals(listOf(AnnualPlanRoute(5, 9, 40)), updated?.routes)
        assertEquals(config.margins + AnnualPlanMargin(9, java.math.BigDecimal.ZERO), updated?.margins)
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
            SaveAnnualPlanConfigUseCase.Params.Margins(config, listOf(AnnualPlanMargin(1, money("10")))),
        )
        assertEquals(Result.Error(SaveAnnualPlanConfigUseCase.FeatureError.Conflict), result)
        assertEquals(4, gateway.savedConfigs.single().version)
    }

    @Test fun invalidInputIsNotSent() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val result = SaveAnnualPlanConfigUseCase(gateway)(
            SaveAnnualPlanConfigUseCase.Params.Routes(config, listOf(AnnualPlanRoute(5, 5, 10))),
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
