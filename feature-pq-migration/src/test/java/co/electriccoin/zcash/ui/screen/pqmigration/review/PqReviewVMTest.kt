package co.electriccoin.zcash.ui.screen.pqmigration.review

import cash.z.ecc.android.sdk.PqMigrationProposal
import cash.z.ecc.android.sdk.PqMigrationSelection
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepositoryImpl
import co.electriccoin.zcash.ui.common.usecase.SubmitPqMigrationUseCase
import co.electriccoin.zcash.ui.screen.reviewtransaction.AcknowledgementState
import io.mockk.coVerify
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
class PqReviewVMTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val submit = mockk<SubmitPqMigrationUseCase>(relaxed = true)
    private val repository = PqMigrationRepositoryImpl()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun proposal(from: Map<PqSourcePool, Zatoshi>) =
        PqMigrationProposal(
            selection = PqMigrationSelection(includeTransparent = true, shieldedAmounts = emptyMap()),
            fromPools = from,
            destinationAddress = "t1abcdefghijklmnopqrstuvwxyz",
            fee = Zatoshi(20_000L),
            amountReceived = Zatoshi(from.values.sumOf { it.value } - 20_000L)
        )

    @Test
    fun hasNoStateUntilThereIsAProposal() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = PqReviewVM(router, repository, submit)
            backgroundScope.launch { vm.state.collect() }

            assertNull(vm.state.value)
        }

    @Test
    fun moveStaysDisabledUntilTheAcknowledgementIsTicked() =
        runTest(UnconfinedTestDispatcher()) {
            repository.setProposal(proposal(mapOf(PqSourcePool.TRANSPARENT to Zatoshi(10_000_000L))))
            val vm = PqReviewVM(router, repository, submit)
            backgroundScope.launch { vm.state.collect() }

            assertFalse(assertNotNull(vm.state.value).primaryButton.isEnabled)

            val acknowledgement = assertNotNull(vm.state.value).items.filterIsInstance<AcknowledgementState>().single()
            acknowledgement.checkbox.onClick()

            assertTrue(assertNotNull(vm.state.value).primaryButton.isEnabled)
        }

    @Test
    fun onlyPoolsThatMoveFundsGetAFromRow() =
        runTest(UnconfinedTestDispatcher()) {
            repository.setProposal(proposal(mapOf(PqSourcePool.ORCHARD to Zatoshi(50_000L))))
            val vm = PqReviewVM(router, repository, submit)
            backgroundScope.launch { vm.state.collect() }

            // Shielded row, receiver, divider, fee, receive, acknowledgement; no transparent row.
            assertEquals(6, assertNotNull(vm.state.value).items.size)
        }

    @Test
    fun confirmSubmitsAndBackNavigatesBack() =
        runTest(UnconfinedTestDispatcher()) {
            repository.setProposal(proposal(mapOf(PqSourcePool.TRANSPARENT to Zatoshi(10_000_000L))))
            val vm = PqReviewVM(router, repository, submit)
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).primaryButton.onClick()
            coVerify(exactly = 1) { submit() }

            assertNotNull(vm.state.value).onBack()
            verify(exactly = 1) { router.back() }
        }
}
