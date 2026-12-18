package co.electriccoin.zcash.ui.screen.pqmigration.announcement

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PqAnnouncementVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val pqMigrationEntry: PqMigrationEntry,
) : ViewModel() {
    val state: StateFlow<PqAnnouncementState> =
        MutableStateFlow(
            PqAnnouncementState.create(
                onNotNow = ::onNotNow,
                onMoveFunds = ::onMoveFunds,
                onBack = ::onBack
            )
        )

    private fun onBack() = navigationRouter.back()

    /** Not Now closes the sheet and the Home banner for good; closing the sheet any other way keeps the banner. */
    private fun onNotNow() {
        pqMigrationEntry.onAnnouncementDismissed()
        navigationRouter.back()
    }

    /** Every visit starts from the default selection (transparent only, shielded at max). */
    private fun onMoveFunds() {
        selectionRepository.clear()
        navigationRouter.replace(PqSelectFundsArgs)
    }
}
