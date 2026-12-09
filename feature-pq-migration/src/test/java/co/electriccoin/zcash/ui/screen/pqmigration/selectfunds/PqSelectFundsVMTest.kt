package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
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
class PqSelectFundsVMTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val repository = PqMigrationSelectionRepositoryImpl()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = PqSelectFundsVM(router, repository, FakePqMigrationSdk())

    @Test
    fun startsWithTransparentCheckedShieldedUncheckedAndNoEditButton() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            val state = assertNotNull(vm.state.value)
            assertTrue(state.transparent.checkbox.isChecked)
            assertFalse(state.shielded.checkbox.isChecked)
            assertNull(state.transparent.editAmountButton)
            assertNull(state.shielded.editAmountButton)
            assertNull(state.shieldedDisclaimer)
            assertTrue(state.reviewButton.isEnabled)
        }

    @Test
    fun checkingShieldedShowsEditAmountAndDisclaimer() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).shielded.checkbox.onClick()

            val state = assertNotNull(vm.state.value)
            assertTrue(state.shielded.checkbox.isChecked)
            assertNotNull(state.shielded.editAmountButton)
            assertNotNull(state.shieldedDisclaimer)
            // The transparent pool never offers an amount edit.
            assertNull(state.transparent.editAmountButton)
        }

    @Test
    fun reviewIsDisabledWhenNothingIsSelected() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).transparent.checkbox.onClick()

            assertFalse(assertNotNull(vm.state.value).reviewButton.isEnabled)
        }

    @Test
    fun editAmountOpensTheDrawer() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }
            assertNotNull(vm.state.value).shielded.checkbox.onClick()

            assertNotNull(assertNotNull(vm.state.value).shielded.editAmountButton).onClick()

            verify(exactly = 1) { router.forward(PqEditAmountArgs) }
        }

    @Test
    fun backClearsTheSelectionAndNavigatesBack() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }
            repository.onShieldedToggled()

            assertNotNull(vm.state.value).onBack()

            assertEquals(false, repository.selection.value.includeShielded)
            verify(exactly = 1) { router.back() }
        }
}
