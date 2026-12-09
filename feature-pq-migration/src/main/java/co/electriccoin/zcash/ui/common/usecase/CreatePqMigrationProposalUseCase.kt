package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.PqMigrationFailure
import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.AccountOperationUnsupportedException
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.ZashiProposalRepository
import co.electriccoin.zcash.ui.screen.error.ErrorArgs
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReviewTransactionArgs
import kotlinx.coroutines.flow.first

/**
 * Builds the migration proposal for the current selection, adopts it as the wallet's current transaction and opens the
 * shared review screen, or shows the generic error sheet. Only a wallet with its own spending key can migrate for now.
 */
class CreatePqMigrationProposalUseCase(
    private val pqMigrationSdk: PqMigrationSdk,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val zashiProposalRepository: ZashiProposalRepository,
    private val accountDataSource: AccountDataSource,
    private val navigationRouter: NavigationRouter,
    private val navigateToError: NavigateToErrorUseCase,
) {
    suspend operator fun invoke() {
        when (accountDataSource.getSelectedAccount()) {
            is ZodlAccount -> {
                propose()
            }

            is ViewOnlyAccount -> {
                navigateToError(ErrorArgs.General(AccountOperationUnsupportedException.viewOnly()))
            }

            is LedgerAccount -> {
                navigateToError(ErrorArgs.General(AccountOperationUnsupportedException.ledger()))
            }

            is KeystoneAccount -> {
                navigateToError(
                    ErrorArgs.General(UnsupportedOperationException("This action is not available for Keystone yet."))
                )
            }
        }
    }

    private suspend fun propose() {
        val balances = pqMigrationSdk.observeBalances().first()
        val selection = selectionRepository.selection.value.toSdkSelection(balances)
        try {
            zashiProposalRepository.setPqMigrationProposal(pqMigrationSdk.proposeMigration(selection))
            navigationRouter.forward(ReviewTransactionArgs)
        } catch (e: PqMigrationFailure) {
            navigateToError(ErrorArgs.General(e))
        }
    }
}
