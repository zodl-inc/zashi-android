package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.sdk.ANDROID_STATE_FLOW_TIMEOUT
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqMoveMinimum
import co.electriccoin.zcash.ui.common.repository.PqMoveRequest
import co.electriccoin.zcash.ui.common.repository.PqSelection
import co.electriccoin.zcash.ui.common.repository.get
import co.electriccoin.zcash.ui.common.repository.heldWhileEmpty
import co.electriccoin.zcash.ui.common.repository.isMovable
import co.electriccoin.zcash.ui.common.repository.isTooLargeFor
import co.electriccoin.zcash.ui.common.repository.minimumOf
import co.electriccoin.zcash.ui.common.repository.moveMinimums
import co.electriccoin.zcash.ui.common.repository.shielded
import co.electriccoin.zcash.ui.common.repository.showsShielded
import co.electriccoin.zcash.ui.common.repository.showsTransparent
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.CreatePqMigrationProposalUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.usecase.PqFees
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.pqmigration.common.label
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpArgs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

/**
 * Select Funds. A row shows while its balance reaches the movable threshold on its own ([GetPqMinMovableUseCase]);
 * Review is enabled once the minimum of exactly the ticked sources (the PQ coin spend fee plus the SDK's move fee for
 * them) is known and the ticked total reaches it. When the SDK refuses the ticked sources as too large for one
 * transaction, Review stays disabled and a note says to move a smaller amount first.
 */
class PqSelectFundsVM(
    private val navigationRouter: NavigationRouter,
    private val selectionRepository: PqMigrationSelectionRepository,
    spendablePools: GetSpendableBalancePoolsUseCase,
    private val createPqMigrationProposal: CreatePqMigrationProposalUseCase,
    getPqMinMovable: GetPqMinMovableUseCase,
) : ViewModel() {
    private var reviewJob: Job? = null

    /** One held copy shared by the rows and the minimum lookup, so both see the same balances. */
    private val balances: StateFlow<BalancePools?> = spendablePools.observe().heldWhileEmpty().stateIn(this)

    /** One fees collection shared by the rows and the minimum lookup, so the tip is followed once. */
    private val fees: Flow<PqFees> =
        getPqMinMovable
            .observeFees()
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(ANDROID_STATE_FLOW_TIMEOUT), replay = 1)

    private val minMovable: Flow<Zatoshi> = fees.map { it.minMovable }.distinctUntilChanged()

    val state: StateFlow<PqSelectFundsState?> =
        combine(
            selectionRepository.selection,
            balances.filterNotNull(),
            minMovable,
            combine(selectionRepository.selection, balances.filterNotNull(), minMovable) { selection, pools, min ->
                PqMoveRequest(selection.toSources(pools, min), pools)
            }.moveMinimums { getPqMinMovable.observePrice(it, fees) },
            ::createState
        ).stateIn(this)

    /** While selected, the shielded card shows what moves (it follows Edit Amount), otherwise the whole balance. */
    private fun createState(
        selection: PqSelection,
        balances: BalancePools,
        minMovable: Zatoshi,
        moveMinimum: PqMoveMinimum?
    ): PqSelectFundsState {
        val shieldedMoves = selection.movesShielded(balances, minMovable)
        val shieldedMoving = selection.shieldedTotal(balances, minMovable)
        val total = selection.total(balances, minMovable)
        val sources = selection.toSources(balances, minMovable)
        val minimum = moveMinimum.minimumOf(sources)
        return PqSelectFundsState.create(
            transparentAmount = stringRes(balances.transparent).takeIf { balances.showsTransparent(minMovable) },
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
            isReviewEnabled = minimum != null && total.isMovable(minimum),
            isTooLarge = moveMinimum.isTooLargeFor(sources),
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
