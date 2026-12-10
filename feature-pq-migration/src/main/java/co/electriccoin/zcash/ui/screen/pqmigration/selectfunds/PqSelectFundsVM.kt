package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqSelection
import co.electriccoin.zcash.ui.common.repository.get
import co.electriccoin.zcash.ui.common.repository.shielded
import co.electriccoin.zcash.ui.common.usecase.CreatePqMigrationProposalUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpArgs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class PqSelectFundsVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
    spendablePools: GetSpendableBalancePoolsUseCase,
    private val createPqMigrationProposal: CreatePqMigrationProposalUseCase,
) : ViewModel() {
    private var reviewJob: Job? = null

    val state: StateFlow<PqSelectFundsState?> =
        combine(selectionRepository.selection, spendablePools.observe().filterNotNull()) { selection, balances ->
            val total = selection.total(balances)
            PqSelectFundsState.create(
                transparentAmount = stringRes(balances.transparent),
                // While selected, the card shows what moves (it follows Edit Amount), otherwise the whole balance.
                shieldedAmount =
                    stringRes(if (selection.includeShielded) selection.shieldedTotal(balances) else balances.shielded),
                shieldedPoolCount = PqSelection.shieldedPools.count { balances[it].value > 0 },
                transparentChecked = selection.includeTransparent,
                shieldedChecked = selection.includeShielded,
                total = stringRes(total),
                isReviewEnabled = total.value > 0,
                onTransparentClick = selectionRepository::onTransparentToggled,
                onShieldedClick = selectionRepository::onShieldedToggled,
                onEditAmountClick = ::onEditAmountClick,
                onReviewClick = ::onReviewClick,
                onHelpClick = ::onHelpClick,
                onBack = ::onBack
            )
        }.stateIn(this)

    private fun onReviewClick() {
        if (reviewJob?.isActive == true) return
        reviewJob = viewModelScope.launch { createPqMigrationProposal() }
    }

    private fun onHelpClick() = navigationRouter.forward(PqHelpArgs)

    private fun onEditAmountClick() = navigationRouter.forward(PqEditAmountArgs)

    private fun onBack() {
        reviewJob?.cancel()
        selectionRepository.clear()
        navigationRouter.back()
    }
}
