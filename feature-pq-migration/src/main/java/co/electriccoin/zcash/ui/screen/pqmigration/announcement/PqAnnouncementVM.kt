package co.electriccoin.zcash.ui.screen.pqmigration.announcement

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PqAnnouncementVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
) : ViewModel() {
    val state: StateFlow<PqAnnouncementState> =
        MutableStateFlow(
            PqAnnouncementState.create(
                onNotNow = ::onBack,
                onMoveFunds = ::onMoveFunds,
                onBack = ::onBack
            )
        )

    private fun onBack() = navigationRouter.back()

    private fun onMoveFunds() {
        // Every visit starts from the default selection (transparent only, shielded at max).
        selectionRepository.clear()
        navigationRouter.replace(PqSelectFundsArgs)
    }
}
