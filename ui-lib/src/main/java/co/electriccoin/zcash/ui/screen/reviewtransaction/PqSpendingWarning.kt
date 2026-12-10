package co.electriccoin.zcash.ui.screen.reviewtransaction

import cash.z.ecc.android.sdk.model.Proposal
import cash.z.ecc.android.sdk.model.TransactionPool
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.repository.PqSpendSimulation
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.ZashiConfirmationState
import co.electriccoin.zcash.ui.design.util.stringRes

/** The flow a spending warning belongs to; it only changes the noun in the copy. */
enum class PqSpendFlow {
    SEND,
    PAYMENT,
    SWAP
}

/**
 * How a proposal uses PQ transparent funds: [usesShieldedFunds] is true when shielded funds are spent too ("part of
 * this send"), false when the PQ transparent funds alone pay for it.
 */
internal data class PqSpendUse(
    val usesShieldedFunds: Boolean
)

/**
 * `null` while the proposal does not spend PQ transparent funds, which is always the case until core can select them:
 * RUST-PQ(spend-input) in the SDK is the one switch, [Proposal.usesPqTransparentInputs] and
 * [Proposal.amountDrawnFrom] with [TransactionPool.PQ_TRANSPARENT] report them once core marks the inputs.
 */
internal fun Proposal.pqSpendUse(simulation: PqSpendSimulation = PqSpendSimulation.OFF): PqSpendUse? =
    when (simulation) {
        // RUST-PQ(spend-input) test only: remove with the real detection. The debug menu fakes the PQ draw so testers
        // see the warning although no proposal can spend PQ transparent funds yet.
        PqSpendSimulation.PQ_ONLY -> PqSpendUse(usesShieldedFunds = false)

        PqSpendSimulation.SHIELDED_PLUS_PQ -> PqSpendUse(usesShieldedFunds = true)

        PqSpendSimulation.OFF -> realPqSpendUse()
    }

private fun Proposal.realPqSpendUse(): PqSpendUse? =
    if (usesPqTransparentInputs()) {
        PqSpendUse(
            usesShieldedFunds =
                listOf(TransactionPool.SAPLING, TransactionPool.ORCHARD, TransactionPool.IRONWOOD)
                    .any { amountDrawnFrom(it).value > 0L }
        )
    } else {
        null
    }

/**
 * The bottom sheet shown before a Send, Pay or Swap that uses PQ transparent funds (MOB-2986). It reuses the Orchard
 * privacy warning sheet: same layout, "Continue Anyway" in the destructive style over the dark "Cancel". Cancel and
 * back only dismiss it, the user stays where they are.
 */
internal fun pqSpendingWarningSheetState(
    flow: PqSpendFlow,
    use: PqSpendUse?,
    onContinue: () -> Unit,
    onCancel: () -> Unit,
): ZashiConfirmationState? =
    use?.let {
        ZashiConfirmationState(
            icon = R.drawable.ic_reset_zashi_warning,
            title = stringRes(titleOf(flow)),
            message = stringRes(messageOf(flow, it.usesShieldedFunds)),
            primaryAction =
                ButtonState(
                    text = stringRes(R.string.pqSpend_warning_continue),
                    style = ButtonStyle.DESTRUCTIVE1,
                    onClick = onContinue,
                ),
            secondaryAction =
                ButtonState(
                    text = stringRes(R.string.pqSpend_warning_cancel),
                    style = ButtonStyle.PRIMARY,
                    onClick = onCancel,
                ),
            onBack = onCancel,
        )
    }

private fun titleOf(flow: PqSpendFlow) =
    when (flow) {
        PqSpendFlow.SEND -> R.string.pqSpend_warning_title_send
        PqSpendFlow.PAYMENT -> R.string.pqSpend_warning_title_payment
        PqSpendFlow.SWAP -> R.string.pqSpend_warning_title_swap
    }

private fun messageOf(
    flow: PqSpendFlow,
    usesShieldedFunds: Boolean
) = when (flow) {
    PqSpendFlow.SEND -> {
        if (usesShieldedFunds) R.string.pqSpend_warning_message_send_part else R.string.pqSpend_warning_message_send
    }

    PqSpendFlow.PAYMENT -> {
        if (usesShieldedFunds) {
            R.string.pqSpend_warning_message_payment_part
        } else {
            R.string.pqSpend_warning_message_payment
        }
    }

    PqSpendFlow.SWAP -> {
        if (usesShieldedFunds) R.string.pqSpend_warning_message_swap_part else R.string.pqSpend_warning_message_swap
    }
}
