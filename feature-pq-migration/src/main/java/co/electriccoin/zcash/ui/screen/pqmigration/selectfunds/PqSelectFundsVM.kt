package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqSelection
import co.electriccoin.zcash.ui.common.repository.get
import co.electriccoin.zcash.ui.common.repository.heldWhileEmpty
import co.electriccoin.zcash.ui.common.repository.isMovable
import co.electriccoin.zcash.ui.common.repository.shielded
import co.electriccoin.zcash.ui.common.repository.showsShielded
import co.electriccoin.zcash.ui.common.repository.showsTransparent
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.CreatePqMigrationProposalUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.pqmigration.common.label
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpArgs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PqSelectFundsVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
    spendablePools: GetSpendableBalancePoolsUseCase,
    private val createPqMigrationProposal: CreatePqMigrationProposalUseCase,
    private val getPqMinMovable: GetPqMinMovableUseCase,
) : ViewModel() {
    private var reviewJob: Job? = null

    init {
        viewModelScope.launch {
            applyStartingSelection(spendablePools.observe().filterNotNull().first(), getPqMinMovable.get())
        }
    }

    val state: StateFlow<PqSelectFundsState?> =
        combine(
            selectionRepository.selection,
            spendablePools.observe().heldWhileEmpty(),
            getPqMinMovable.observe(),
            ::createState
        ).stateIn(this)

    private fun createState(
        selection: PqSelection,
        balances: BalancePools,
        minMovable: Zatoshi
    ): PqSelectFundsState {
        val shieldedMoves = selection.movesShielded(balances, minMovable)
        val shieldedMoving = selection.shieldedTotal(balances, minMovable)
        val total = selection.total(balances, minMovable)
        return PqSelectFundsState.create(
            transparentAmount = stringRes(balances.transparent).takeIf { balances.showsTransparent(minMovable) },
            // While selected, the card shows what moves (it follows Edit Amount), otherwise the whole balance.
            shieldedAmount =
                stringRes(if (shieldedMoves) shieldedMoving else balances.shielded)
                    .takeIf { balances.showsShielded(minMovable) },
            shieldedCaption =
                if (shieldedMoves && shieldedMoving.value < balances.shielded.value) {
                    stringRes(R.string.pqMigration_selectFunds_ofTotal, stringRes(balances.shielded))
                } else {
                    poolsCaption(balances)
                },
            transparentChecked = selection.movesTransparent(balances, minMovable),
            shieldedChecked = shieldedMoves,
            total =
                if (total.value == 0L) {
                    stringRes(R.string.pqMigration_selectFunds_zeroTotal)
                } else {
                    stringRes(total)
                },
            isReviewEnabled = total.isMovable(minMovable),
            onTransparentClick = selectionRepository::onTransparentToggled,
            onShieldedClick = selectionRepository::onShieldedToggled,
            onEditAmountClick = ::onEditAmountClick,
            onReviewClick = ::onReviewClick,
            onHelpClick = ::onHelpClick,
            onBack = ::onBack
        )
    }

    /** Which pools hold the shielded funds: "in Ironwood", "in Orchard and Ironwood", "in 3 pools". */
    private fun poolsCaption(balances: BalancePools): StringResource? {
        val pools = PqSelection.shieldedPools.filter { balances[it].value > 0 }
        return when (pools.size) {
            0 -> null
            1 -> stringRes(R.string.pqMigration_selectFunds_inPool, pools[0].label())
            2 -> stringRes(R.string.pqMigration_selectFunds_inTwoPools, pools[0].label(), pools[1].label())
            else -> stringRes(R.string.pqMigration_selectFunds_inPools, pools.size)
        }
    }

    /**
     * The starting ticks: Transparent when its row is shown, otherwise nothing, so Review waits for the user to tick
     * Shielded. Shielded is never ticked up front. Only a selection nobody touched is replaced, so coming back to the
     * screen keeps the user's ticks.
     */
    private fun applyStartingSelection(
        balances: BalancePools,
        minMovable: Zatoshi
    ) {
        if (selectionRepository.selection.value == PqSelection() && !balances.showsTransparent(minMovable)) {
            selectionRepository.setTicks(includeTransparent = false, includeShielded = false)
        }
    }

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
