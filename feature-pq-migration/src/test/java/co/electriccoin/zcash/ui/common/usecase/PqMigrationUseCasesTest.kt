package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.PqMigrationSdk
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.PqMigrationTransactionProposal
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.ZashiProposalRepository
import co.electriccoin.zcash.ui.screen.error.ErrorArgs
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReviewTransactionArgs
import io.mockk.coEvery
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
    private val sdk = FakePqMigrationSdk()

    private fun create(
        account: WalletAccount = mockk<ZodlAccount>(),
        fake: FakePqMigrationSdk = sdk
    ) = CreatePqMigrationProposalUseCase(
        pqMigrationSdk = fake,
        selectionRepository = selection,
        zashiProposalRepository = proposals,
        accountDataSource = mockk<AccountDataSource> { coEvery { getSelectedAccount() } returns account },
        navigationRouter = router,
        navigateToError = navigateToError
    )

    @Test
    fun adoptsTheProposalAndOpensTheSharedReview() =
        runBlocking<Unit> {
            create()()

            verify(exactly = 1) { proposals.setPqMigrationProposal(any()) }
            verify(exactly = 1) { router.forward(ReviewTransactionArgs) }
        }

    @Test
    fun adoptedProposalIsTheOneTheSdkBuilt() {
        // PqMigrationTransactionProposal wraps exactly what the SDK proposed.
        val proposal = runBlocking { sdk.proposeMigration(sdk.defaultSelection()) }

        kotlin.test.assertEquals(proposal, PqMigrationTransactionProposal(proposal).migration)
    }

    @Test
    fun showsTheGenericErrorWhenNothingIsSelected() =
        runBlocking<Unit> {
            selection.onTransparentToggled()

            create()()

            verify(exactly = 0) { proposals.setPqMigrationProposal(any()) }
            verify(exactly = 1) { navigateToError(ofType<ErrorArgs.General>(), any()) }
        }

    @Test
    fun failsWithoutOpeningReviewOnAnEmptyWallet() =
        runBlocking<Unit> {
            val empty = Zatoshi(0L)

            create(fake = FakePqMigrationSdk(PqMigrationBalances(empty, empty, empty, empty)))()

            verify(exactly = 0) { router.forward(ReviewTransactionArgs) }
        }

    @Test
    fun accountsWithoutASpendingKeyGetTheUnsupportedError() =
        runBlocking<Unit> {
            create(account = mockk<ViewOnlyAccount>())()
            create(account = mockk<KeystoneAccount>())()

            verify(exactly = 2) { navigateToError(ofType<ErrorArgs.General>(), any()) }
            verify(exactly = 0) { proposals.setPqMigrationProposal(any()) }
        }

    @Test
    fun anUnexpectedSdkExceptionShowsTheGenericErrorInsteadOfCrashing() =
        runBlocking<Unit> {
            val throwing =
                mockk<PqMigrationSdk> {
                    every { observeBalances() } returns sdk.observeBalances()
                    coEvery { proposeMigration(any()) } throws IllegalStateException("boom")
                }
            val useCase =
                CreatePqMigrationProposalUseCase(
                    pqMigrationSdk = throwing,
                    selectionRepository = selection,
                    zashiProposalRepository = proposals,
                    accountDataSource =
                        mockk<AccountDataSource> { coEvery { getSelectedAccount() } returns mockk<ZodlAccount>() },
                    navigationRouter = router,
                    navigateToError = navigateToError
                )

            useCase()

            verify(exactly = 0) { router.forward(ReviewTransactionArgs) }
            verify(exactly = 1) { navigateToError(ofType<ErrorArgs.General>(), any()) }
        }
}
