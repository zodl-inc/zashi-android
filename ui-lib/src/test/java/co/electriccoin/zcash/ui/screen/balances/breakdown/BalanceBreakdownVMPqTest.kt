package co.electriccoin.zcash.ui.screen.balances.breakdown

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.repository.ExchangeRateRepository
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.wallet.ExchangeRateState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class BalanceBreakdownVMPqTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val entry = mockk<PqMigrationEntry>(relaxed = true)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(): BalanceBreakdownVM {
        val zero = Zatoshi(0L)
        val pools =
            mockk<GetBalancePoolsUseCase> {
                every { observe() } returns flowOf(BalancePools(zero, zero, zero, zero, zero))
            }
        val exchangeRate =
            mockk<ExchangeRateRepository> { every { state } returns MutableStateFlow(ExchangeRateState.OptedOut) }
        return BalanceBreakdownVM(pools, exchangeRate, router, entry)
    }

    @Test
    fun noQuantumSafeCardWhileTheEntryIsDisabled() =
        runTest(UnconfinedTestDispatcher()) {
            // A disabled (or non-spending-key) entry reports no balance at all.
            every { entry.observePqBalance() } returns flowOf(null)
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNull(assertNotNull(vm.state.value).pqPool)
        }

    @Test
    fun quantumSafeCardShowsItsBalanceAndOpensTheMigration() =
        runTest(UnconfinedTestDispatcher()) {
            every { entry.isEnabled } returns true
            every { entry.observePqBalance() } returns flowOf(Zatoshi(42L))
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            val card = assertNotNull(assertNotNull(vm.state.value).pqPool)
            assertEquals(Zatoshi(42L), card.amount)
            assertNotNull(card.hint)

            card.onClick?.invoke()
            verify(exactly = 1) { entry.navigateToPqMigration() }
        }
}
