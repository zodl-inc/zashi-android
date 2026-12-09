package co.electriccoin.zcash.ui.screen.pqmigration.editamount

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.design.component.NumberTextFieldInnerState
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.math.BigDecimal
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PqEditAmountVMTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val repository = PqMigrationSelectionRepositoryImpl()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    // Fake balances: Orchard 3.1 ZEC, Sapling 2.813 ZEC, Ironwood 0.
    private fun TestScope.vm(): PqEditAmountVM {
        val vm = PqEditAmountVM(router, repository, FakePqMigrationSdk())
        backgroundScope.launch { vm.state.collect() }
        return vm
    }

    private fun PqEditAmountVM.current() = assertNotNull(state.value)

    private fun zec(value: String) = NumberTextFieldInnerState.fromAmount(BigDecimal(value))

    @Test
    fun editsTheFirstPoolWithFundsAndTucksEmptyPoolsAway() =
        runTest(UnconfinedTestDispatcher()) {
            val state = vm().current()

            assertEquals(2, state.pools.size)
            assertTrue(state.pools[0].isSelected)
            assertFalse(state.pools[1].isSelected)
            val emptyPools = assertNotNull(state.emptyPools)
            assertEquals(1, emptyPools.pools.size)
            assertFalse(emptyPools.isExpanded)
            assertTrue(state.doneButton.isEnabled)
        }

    @Test
    fun selectingAChipSwitchesTheEditedPoolAndTogglingExpandsEmptyPools() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()

            vm
                .current()
                .pools[1]
                .chip
                .onClick()
            vm.current().emptyPools!!.onToggle()

            assertTrue(vm.current().pools[1].isSelected)
            assertTrue(vm.current().emptyPools!!.isExpanded)
        }

    @Test
    fun amountAboveTheBalanceShowsAnErrorAndDisablesDone() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()

            vm
                .current()
                .editedPool!!
                .amount
                .onValueChange(zec("3.2"))

            assertNotNull(
                vm
                    .current()
                    .editedPool!!
                    .amount.explicitError
            )
            assertFalse(vm.current().doneButton.isEnabled)
            // Max puts the whole balance back.
            vm
                .current()
                .editedPool!!
                .maxChip
                .onClick()
            assertNull(
                vm
                    .current()
                    .editedPool!!
                    .amount.explicitError
            )
            assertTrue(vm.current().doneButton.isEnabled)
        }

    @Test
    fun doneStoresOnlyThePoolsThatMoveLessThanTheirBalance() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            vm
                .current()
                .editedPool!!
                .amount
                .onValueChange(zec("1"))
            vm
                .current()
                .pools[1]
                .chip
                .onClick()
            // Sapling typed to its full balance: stays on "max", nothing stored.
            vm
                .current()
                .editedPool!!
                .amount
                .onValueChange(zec("2.813"))

            vm.current().doneButton.onClick()

            assertEquals(
                mapOf(PqSourcePool.ORCHARD to Zatoshi(100_000_000L)),
                repository.selection.value.customAmounts
            )
            verify(exactly = 1) { router.back() }
        }

    @Test
    fun backDiscardsTheDraft() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            vm
                .current()
                .editedPool!!
                .amount
                .onValueChange(zec("1"))

            vm.current().onBack()

            assertEquals(emptyMap(), repository.selection.value.customAmounts)
            verify(exactly = 1) { router.back() }
        }
}
