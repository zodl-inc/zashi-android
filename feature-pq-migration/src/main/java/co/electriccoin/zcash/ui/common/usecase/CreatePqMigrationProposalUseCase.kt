package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.Account
import co.electriccoin.zcash.spackle.Twig
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.AccountOperationUnsupportedException
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.model.isProposalTooLarge
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.ZashiProposalRepository
import co.electriccoin.zcash.ui.common.repository.isMovable
import co.electriccoin.zcash.ui.screen.error.ErrorArgs
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReviewTransactionArgs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

/**
 * Builds the migration proposal for the current selection, adopts it as the wallet's current transaction and opens the
 * shared review screen, or shows the generic error sheet. Only a wallet with its own spending key can migrate for now.
 * A ticked total that the live balances put below the minimum of exactly these sources (the PQ coin spend fee plus the
 * SDK's move fee), or that the SDK cannot price, proposes nothing: Select Funds recomputes from the same balances and
 * disables Review.
 */
class CreatePqMigrationProposalUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val spendablePools: GetSpendableBalancePoolsUseCase,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val zashiProposalRepository: ZashiProposalRepository,
    private val accountDataSource: AccountDataSource,
    private val navigationRouter: NavigationRouter,
    private val navigateToError: NavigateToErrorUseCase,
    private val getPqMinMovable: GetPqMinMovableUseCase,
) {
    suspend operator fun invoke() {
        // Only a ZodlAccount can migrate. The other branches are a defensive fallback: no entry point is shown for
        // those accounts, so the user cannot get here from the UI.
        when (val account = accountDataSource.getSelectedAccount()) {
            is ZodlAccount -> {
                propose(account.sdkAccount)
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

    // Whatever the SDK throws (typed failure or not) ends in the generic error sheet, never in a crash. A too-large
    // refusal is the one exception: Select Funds already says to move a smaller amount.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun propose(account: Account) {
        try {
            val balances = spendablePools.observe().filterNotNull().first()
            val selection = selectionRepository.selection.value
            val fees = getPqMinMovable.observeFees().first()
            val sources = selection.toSources(balances, fees.minMovable)
            val minimum = getPqMinMovable.observe(sources, flowOf(fees)).first()
            if (minimum == null) {
                if (sources.isNotEmpty()) Twig.warn { "PQ migration not proposed: the move cannot be priced" }
                return
            }
            if (!selection.total(balances, fees.minMovable).isMovable(minimum)) {
                Twig.warn { "PQ migration not proposed: the selected total is below the minimum" }
                return
            }
            val synchronizer = synchronizerProvider.getSynchronizer()
            zashiProposalRepository.setPqMigrationProposal(synchronizer.proposePqMigration(account, sources))
            navigationRouter.forward(ReviewTransactionArgs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.isProposalTooLarge()) {
                // Select Funds shows "move a smaller amount first" for a selection the SDK refuses as too large (it
                // prices the same sources first); this is the fallback when the refusal only comes at the proposal.
                Twig.warn { "PQ migration not proposed: the selection is too large for one transaction" }
            } else {
                navigateToError(ErrorArgs.General(e))
            }
        }
    }
}
