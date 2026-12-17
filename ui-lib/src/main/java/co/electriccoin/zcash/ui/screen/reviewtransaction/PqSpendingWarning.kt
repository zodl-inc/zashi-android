package co.electriccoin.zcash.ui.screen.reviewtransaction

import cash.z.ecc.android.sdk.model.Proposal
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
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
 * `null` while the proposal does not spend PQ transparent funds, as [Proposal.usesPqTransparentInputs] and
 * [Proposal.amountDrawnFrom] with [TransactionPool.PQ_TRANSPARENT] report them.
 */
internal fun Proposal.pqSpendUse(simulation: PqSpendSimulation = PqSpendSimulation.OFF): PqSpendUse? =
    when (simulation) {
        // RUST-PQ(spend-input) test only: remove with the real detection. The debug menu fakes the PQ draw so testers
        // see the warning although no proposal can spend PQ transparent funds yet.
        PqSpendSimulation.PQ_ONLY -> PqSpendUse(usesShieldedFunds = false)

        PqSpendSimulation.SHIELDED_PLUS_PQ -> PqSpendUse(usesShieldedFunds = true)

        PqSpendSimulation.OFF -> realPqSpendUse()
    }

/**
 * A payment proposal of this app spends transparent coins only when they are PQ coins: an account derived from the seed
 * spends shielded funds first and then PQ transparent coins, and takes no legacy transparent coin (those can only be
 * shielded), see `quantum_safe::pq_spend::spend_policy` in the SDK. The SDK cannot mark a PQ input yet
 * (`proposal.proto` has no PQ pool, so [Proposal.usesPqTransparentInputs] is always false), so the transparent draw of
 * the proposal is the PQ draw. Only for payment proposals: a PQ move draws legacy transparent coins.
 */
private fun Proposal.drawsPqTransparentFunds() =
    usesPqTransparentInputs() || amountDrawnFrom(TransactionPool.TRANSPARENT).value > 0L

private fun Proposal.realPqSpendUse(): PqSpendUse? =
    if (drawsPqTransparentFunds()) {
        PqSpendUse(
            usesShieldedFunds =
                listOf(TransactionPool.SAPLING, TransactionPool.ORCHARD, TransactionPool.IRONWOOD)
                    .any { amountDrawnFrom(it).value > 0L }
        )
    } else {
        null
    }

/**
 * How a Pay or Swap from ZEC of [amount] would use PQ transparent funds of [account], decided on the input screen when
 * the user taps Review or Get a Quote, before any quote or proposal exists (MOB-2986, as iOS decides it). The debug
 * [simulation] fakes it like [pqSpendUse] does. Otherwise it follows core's selection policy, shielded funds first and
 * PQ transparent funds only for the rest: they are used when [amount] is more than the shielded spendable balance and
 * the account holds spendable PQ transparent funds. [amount] is the ZEC the user spends before fees; for Pay it is the
 * ZEC equivalent of the requested amount at current prices. `null` while the account cannot spend PQ funds
 * ([ZodlAccount.isPqSpendingEnabled]); only a [ZodlAccount] ever can.
 */
internal fun pqSpendUseAtInput(
    simulation: PqSpendSimulation,
    account: WalletAccount?,
    amount: Zatoshi?,
): PqSpendUse? =
    when (simulation) {
        PqSpendSimulation.PQ_ONLY -> PqSpendUse(usesShieldedFunds = false)
        PqSpendSimulation.SHIELDED_PLUS_PQ -> PqSpendUse(usesShieldedFunds = true)
        PqSpendSimulation.OFF -> (account as? ZodlAccount)?.pqSpendUseOf(amount)
    }

private fun ZodlAccount.pqSpendUseOf(amount: Zatoshi?): PqSpendUse? {
    val spendable = spendableShieldedBalance
    if (amount == null || spendable == null || !canSpendPqFunds()) return null
    val shielded = spendable - pqTransparentBalance.spendable
    return if (amount.value > shielded.value) PqSpendUse(usesShieldedFunds = shielded.value > 0L) else null
}

private fun ZodlAccount.canSpendPqFunds() = isPqSpendingEnabled && pqTransparentBalance.spendable.value > 0L

/**
 * The bottom sheet shown before a Send, Pay or Swap that uses PQ transparent funds (MOB-2986): on the Send
 * confirmation screen, over the Pay and Swap input screens when the user taps Review or Get a Quote, and over the quote
 * at Confirm when only the proposal reveals the PQ funds and the input screen did not ask. It reuses the
 * Orchard privacy warning sheet: same layout, "Continue Anyway" in the destructive style over the dark "Cancel". Cancel
 * and back only dismiss it, the user stays where they are.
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
