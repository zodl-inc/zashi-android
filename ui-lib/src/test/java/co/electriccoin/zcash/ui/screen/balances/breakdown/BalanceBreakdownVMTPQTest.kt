package co.electriccoin.zcash.ui.screen.balances.breakdown

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.ExchangeRateRepository
import co.electriccoin.zcash.ui.common.tpqmigration.TPQMigrationEntry
import co.electriccoin.zcash.ui.common.tpqmigration.TPQMoveState
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.wallet.ExchangeRateState
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BalanceBreakdownVMTPQTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val entry = mockk<TPQMigrationEntry>(relaxed = true)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(balancePools: BalancePools = zeroPools()): BalanceBreakdownVM {
        val pools =
            mockk<GetBalancePoolsUseCase> {
                every { observe() } returns flowOf(balancePools)
            }
        val exchangeRate =
            mockk<ExchangeRateRepository> { every { state } returns MutableStateFlow(ExchangeRateState.OptedOut) }
        return BalanceBreakdownVM(pools, exchangeRate, router, entry)
    }

    @Test
    fun noTPQTileBeforeNu8OrForAccountsWithoutTheMigration() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(null)
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNull(assertNotNull(vm.state.value).tpqPool)
        }

    @Test
    fun tpqFundsInTheTotalShowTheTileWithoutAButtonEvenWhileTheEntryPointsAreHidden() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(null)
            val zero = Zatoshi(0L)
            val vm = vm(BalancePools(Zatoshi(7L), zero, zero, zero, zero, tpq = Zatoshi(7L)))
            backgroundScope.launch { vm.state.collect() }

            val tile = assertNotNull(assertNotNull(vm.state.value).tpqPool)
            assertEquals(Zatoshi(7L), tile.amount)
            assertNull(tile.action)
        }

    @Test
    fun theTileHasItsOwnMoveFundsButtonWhileAnythingIsLeftToMove() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(TPQMoveState(Zatoshi(42L), hasMovableFunds = true))
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            val tile = assertNotNull(assertNotNull(vm.state.value).tpqPool)
            assertEquals(Zatoshi(42L), tile.amount)
            val action = assertNotNull(tile.action)

            action.onClick()
            coVerify(exactly = 1) { entry.navigateToTPQMigration() }
        }

    @Test
    fun theTileHasNoButtonOnceAllFundsAreInTPQ() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(TPQMoveState(Zatoshi(42L), hasMovableFunds = false))
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            val tile = assertNotNull(assertNotNull(vm.state.value).tpqPool)
            assertEquals(Zatoshi(42L), tile.amount)
            assertNull(tile.action)
        }

    @Test
    fun whileTheTPQTileShowsAPoolAtExactlyZeroIsDimmedAndAPoolWithFundsIsNot() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(TPQMoveState(Zatoshi(0L), hasMovableFunds = true))
            val vm = vm(onlyOrchard())
            backgroundScope.launch { vm.state.collect() }

            val state = assertNotNull(vm.state.value)
            assertFalse(state.pools.single { it.amount == Zatoshi(1L) }.isAmountDimmed)
            assertEquals(3, state.pools.count { it.amount == Zatoshi(0L) && it.isAmountDimmed })
        }

    @Test
    fun withoutTheTPQTileNoPoolIsDimmed() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(null)
            val vm = vm(onlyOrchard())
            backgroundScope.launch { vm.state.collect() }

            assertTrue(assertNotNull(vm.state.value).pools.none { it.isAmountDimmed })
        }

    @Test
    fun theTPQTileAtZeroIsDimmed() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(TPQMoveState(Zatoshi(0L), hasMovableFunds = true))
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertTrue(assertNotNull(assertNotNull(vm.state.value).tpqPool).isAmountDimmed)
        }

    @Test
    fun theTPQTileWithFundsIsNotDimmed() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.observeMoveState() } returns flowOf(TPQMoveState(Zatoshi(42L), hasMovableFunds = false))
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertFalse(assertNotNull(assertNotNull(vm.state.value).tpqPool).isAmountDimmed)
        }

    private fun onlyOrchard() =
        BalancePools(
            total = Zatoshi(1L),
            orchard = Zatoshi(1L),
            sapling = Zatoshi(0L),
            transparent = Zatoshi(0L),
            ironwood = Zatoshi(0L)
        )

    private fun zeroPools(): BalancePools {
        val zero = Zatoshi(0L)
        return BalancePools(zero, zero, zero, zero, zero)
    }
}
