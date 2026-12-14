package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.PqDraw
import cash.z.ecc.android.sdk.model.Proposal
import cash.z.ecc.android.sdk.model.TransactionPool
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.TEST_MIN_MOVABLE
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.minMovableOf
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.ZashiProposalRepository
import co.electriccoin.zcash.ui.common.spendablePoolsOf
import co.electriccoin.zcash.ui.common.testPools
import co.electriccoin.zcash.ui.screen.error.ErrorArgs
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReviewTransactionArgs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

class PqMigrationUseCasesTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val navigateToError = mockk<NavigateToErrorUseCase>(relaxed = true)
    private val proposals = mockk<ZashiProposalRepository>(relaxed = true)
    private val selection = PqMigrationSelectionRepositoryImpl()
    private val sdkAccount = mockk<Account>()
    private val proposal = mockk<Proposal>()
    private val fakeSynchronizer = mockk<Synchronizer>()

    private fun zodl() = mockk<ZodlAccount> { every { sdkAccount } returns this@PqMigrationUseCasesTest.sdkAccount }

    private fun create(
        account: WalletAccount = zodl(),
        pools: BalancePools = testPools()
    ) = CreatePqMigrationProposalUseCase(
        synchronizerProvider = mockk<SynchronizerProvider> { coEvery { getSynchronizer() } returns fakeSynchronizer },
        spendablePools = spendablePoolsOf(pools),
        selectionRepository = selection,
        zashiProposalRepository = proposals,
        accountDataSource = mockk<AccountDataSource> { coEvery { getSelectedAccount() } returns account },
        navigationRouter = router,
        navigateToError = navigateToError,
        getPqMinMovable = minMovableOf()
    )

    @Test
    fun adoptsTheProposalTheSynchronizerBuiltAndOpensTheSharedReview() =
        runBlocking<Unit> {
            coEvery { fakeSynchronizer.proposePqMigration(any(), any()) } returns proposal

            create()()

            coVerify(exactly = 1) {
                fakeSynchronizer.proposePqMigration(
                    sdkAccount,
                    mapOf(TransactionPool.TRANSPARENT to PqDraw.All)
                )
            }
            verify(exactly = 1) { proposals.setPqMigrationProposal(proposal) }
            verify(exactly = 1) { router.forward(ReviewTransactionArgs) }
        }

    @Test
    fun showsTheGenericErrorWhenTheSynchronizerRefuses() =
        runBlocking<Unit> {
            coEvery { fakeSynchronizer.proposePqMigration(any(), any()) } throws IllegalStateException("boom")

            create()()

            verify(exactly = 0) { proposals.setPqMigrationProposal(any()) }
            verify(exactly = 0) { router.forward(ReviewTransactionArgs) }
            verify(exactly = 1) { navigateToError(ofType<ErrorArgs.General>(), any()) }
        }

    @Test
    fun aLiveTotalBelowTheMovableThresholdProposesNothing() =
        runBlocking<Unit> {
            val dust = testPools(transparent = TEST_MIN_MOVABLE.value - 1, orchard = 0L, sapling = 0L, ironwood = 0L)

            create(pools = dust)()

            coVerify(exactly = 0) { fakeSynchronizer.proposePqMigration(any(), any()) }
            verify(exactly = 0) { proposals.setPqMigrationProposal(any()) }
            verify(exactly = 0) { router.forward(*anyVararg()) }
            verify(exactly = 0) { navigateToError(any(), any()) }
        }

    @Test
    fun aDustTransparentBalanceIsNotSweptIntoAShieldedMove() =
        runBlocking<Unit> {
            coEvery { fakeSynchronizer.proposePqMigration(any(), any()) } returns proposal
            selection.onShieldedToggled()
            val dustTransparent =
                testPools(transparent = TEST_MIN_MOVABLE.value - 1, orchard = 100_000_000L, sapling = 0L)

            create(pools = dustTransparent)()

            coVerify(exactly = 1) {
                fakeSynchronizer.proposePqMigration(sdkAccount, mapOf(TransactionPool.ORCHARD to PqDraw.All))
            }
        }

    // Defensive only: no entry point is shown for these accounts, so the user cannot reach the use case from the UI.
    @Test
    fun accountsWithoutASpendingKeyGetTheUnsupportedError() =
        runBlocking<Unit> {
            create(account = mockk<ViewOnlyAccount>())()
            create(account = mockk<KeystoneAccount>())()
            create(account = mockk<LedgerAccount>())()

            verify(exactly = 3) { navigateToError(ofType<ErrorArgs.General>(), any()) }
            verify(exactly = 0) { proposals.setPqMigrationProposal(any()) }
            coVerify(exactly = 0) { fakeSynchronizer.proposePqMigration(any(), any()) }
        }
}
