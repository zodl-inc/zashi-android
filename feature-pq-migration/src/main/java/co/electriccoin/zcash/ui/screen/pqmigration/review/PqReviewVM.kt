package co.electriccoin.zcash.ui.screen.pqmigration.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cash.z.ecc.android.sdk.PqMigrationProposal
import cash.z.ecc.android.sdk.PqSourcePool
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepository
import co.electriccoin.zcash.ui.common.usecase.SubmitPqMigrationUseCase
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.CheckboxState
import co.electriccoin.zcash.ui.design.util.Ellipsize
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.design.util.stringResByAddress
import co.electriccoin.zcash.ui.screen.reviewtransaction.AcknowledgementState
import co.electriccoin.zcash.ui.screen.reviewtransaction.DividerState
import co.electriccoin.zcash.ui.screen.reviewtransaction.FinancialInfoState
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReceiverState
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReviewTransactionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PqReviewVM(
    private val navigationRouter: NavigationRouter,
    pqMigrationRepository: PqMigrationRepository,
    private val submitPqMigration: SubmitPqMigrationUseCase,
) : ViewModel() {
    private val isAcknowledged = MutableStateFlow(false)

    val state: StateFlow<ReviewTransactionState?> =
        combine(pqMigrationRepository.proposal.filterNotNull(), isAcknowledged, ::createState).stateIn(this)

    private var confirmJob: Job? = null

    private fun createState(
        proposal: PqMigrationProposal,
        isAcknowledged: Boolean
    ) = ReviewTransactionState(
        title = stringRes(R.string.pqMigration_review_title),
        items =
            listOfNotNull(
                proposal.fromPools.shielded().takeIf { it > 0 }?.let {
                    FinancialInfoState(stringRes(R.string.pqMigration_review_fromShielded), zatoshi(it))
                },
                proposal.fromPools[PqSourcePool.TRANSPARENT]?.let {
                    FinancialInfoState(stringRes(R.string.pqMigration_review_fromTransparent), it)
                },
                ReceiverState(
                    title = stringRes(R.string.pqMigration_selectFunds_sendTo),
                    name = stringRes(R.string.pqMigration_selectFunds_quantumSafeAddress),
                    address = stringResByAddress(proposal.destinationAddress, Ellipsize.MIDDLE)
                ),
                DividerState,
                FinancialInfoState(stringRes(R.string.pqMigration_review_fee), proposal.fee),
                FinancialInfoState(stringRes(R.string.pqMigration_review_receive), proposal.amountReceived),
                AcknowledgementState(
                    CheckboxState(
                        title = stringRes(R.string.pqMigration_review_acknowledge),
                        isChecked = isAcknowledged,
                        onClick = ::onAcknowledgeClick
                    )
                ),
            ),
        primaryButton =
            ButtonState(
                text = stringRes(R.string.pqMigration_review_move, stringRes(proposal.amountReceived)),
                style = ButtonStyle.PRIMARY,
                isEnabled = isAcknowledged,
                onClick = ::onConfirmClick
            ),
        onBack = ::onBack
    )

    private fun onAcknowledgeClick() = isAcknowledged.update { !it }

    private fun onConfirmClick() {
        if (confirmJob?.isActive == true) return
        confirmJob = viewModelScope.launch { submitPqMigration() }
    }

    private fun onBack() {
        confirmJob?.cancel()
        navigationRouter.back()
    }
}

private fun Map<PqSourcePool, cash.z.ecc.android.sdk.model.Zatoshi>.shielded() =
    filterKeys { it.isShielded }.values.sumOf { it.value }

private fun zatoshi(value: Long) =
    cash.z.ecc.android.sdk.model
        .Zatoshi(value)
