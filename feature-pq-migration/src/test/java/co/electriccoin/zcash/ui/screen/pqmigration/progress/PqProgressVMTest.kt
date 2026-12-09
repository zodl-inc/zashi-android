package co.electriccoin.zcash.ui.screen.pqmigration.progress

import cash.z.ecc.android.sdk.PqMigrationException
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.PqSubmitState
import co.electriccoin.zcash.ui.screen.transactionprogress.TransactionProgressState.Background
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class PqProgressVMTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val repository = PqMigrationRepositoryImpl()
    private val selection = PqMigrationSelectionRepositoryImpl()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun followsTheSubmitState() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = PqProgressVM(router, repository, selection)
            backgroundScope.launch { vm.state.collect() }
            assertNull(vm.state.value)

            repository.setSubmitState(PqSubmitState.Submitting)
            assertNull(assertNotNull(vm.state.value).background)
            assertNull(assertNotNull(vm.state.value).primaryButton)

            repository.setSubmitState(PqSubmitState.Failure(PqMigrationException.NotSynced))
            assertEquals(Background.ERROR, assertNotNull(vm.state.value).background)
            assertNotNull(assertNotNull(vm.state.value).primaryButton)
        }

    @Test
    fun closingClearsTheFlowAndGoesHome() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = PqProgressVM(router, repository, selection)
            backgroundScope.launch { vm.state.collect() }
            selection.onShieldedToggled()
            repository.setSubmitState(PqSubmitState.Submitting)

            assertNotNull(vm.state.value).onBack()

            assertNull(repository.submitState.value)
            assertEquals(false, selection.selection.value.includeShielded)
            verify(exactly = 1) { router.backToRoot() }
        }
}
