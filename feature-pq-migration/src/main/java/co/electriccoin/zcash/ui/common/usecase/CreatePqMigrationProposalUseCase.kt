package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.PqMigrationFailure
import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepository
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.screen.error.ErrorArgs
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.review.PqReviewArgs
import kotlinx.coroutines.flow.first

/** Builds the migration proposal for the current selection and opens Review, or shows the generic error sheet. */
class CreatePqMigrationProposalUseCase(
    private val pqMigrationSdk: PqMigrationSdk,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val pqMigrationRepository: PqMigrationRepository,
    private val navigationRouter: NavigationRouter,
    private val navigateToError: NavigateToErrorUseCase,
) {
    @Suppress("TooGenericExceptionCaught")
    suspend operator fun invoke() {
        val balances = pqMigrationSdk.observeBalances().first()
        val selection = selectionRepository.selection.value.toSdkSelection(balances)
        try {
            pqMigrationRepository.setProposal(pqMigrationSdk.proposeMigration(selection))
            navigationRouter.forward(PqReviewArgs)
        } catch (e: PqMigrationFailure) {
            navigateToError(ErrorArgs.General(e))
        }
    }
}
