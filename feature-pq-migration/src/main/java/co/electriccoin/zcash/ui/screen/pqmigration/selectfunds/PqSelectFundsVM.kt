package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.lifecycle.ViewModel
import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.design.util.stringRes
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

class PqSelectFundsVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
    pqMigrationSdk: PqMigrationSdk,
) : ViewModel() {
    val state: StateFlow<PqSelectFundsState?> =
        combine(selectionRepository.selection, pqMigrationSdk.observeBalances()) { selection, balances ->
            val total = selection.total(balances)
            PqSelectFundsState.create(
                transparentAmount = stringRes(balances.transparent),
                shieldedAmount = stringRes(balances.shielded),
                transparentChecked = selection.includeTransparent,
                shieldedChecked = selection.includeShielded,
                total = stringRes(total),
                isReviewEnabled = total.value > 0,
                onTransparentClick = selectionRepository::onTransparentToggled,
                onShieldedClick = selectionRepository::onShieldedToggled,
                // Edit Amount and Review are wired in the following commits (drawer and review screen).
                onEditAmountClick = {},
                onReviewClick = {},
                onBack = ::onBack
            )
        }.stateIn(this)

    private fun onBack() {
        selectionRepository.clear()
        navigationRouter.back()
    }
}
