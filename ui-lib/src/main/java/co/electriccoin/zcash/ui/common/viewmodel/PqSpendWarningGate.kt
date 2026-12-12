package co.electriccoin.zcash.ui.common.viewmodel

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.repository.PqTestToolsRepository
import co.electriccoin.zcash.ui.design.component.ZashiConfirmationState
import co.electriccoin.zcash.ui.screen.reviewtransaction.PqSpendFlow
import co.electriccoin.zcash.ui.screen.reviewtransaction.pqSpendUseAtInput
import co.electriccoin.zcash.ui.screen.reviewtransaction.pqSpendingWarningSheetState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration.Companion.milliseconds

/** How long the sheet gets to animate out after Continue Anyway before the quote request starts and can navigate. */
private const val SHEET_HIDE_DELAY_MS = 350L

/**
 * The PQ spending warning (MOB-2986) on the Pay and Swap input screens. [confirm] shows it over the screen when the
 * user taps Review (Pay) or Get a Quote (Swap) and the spend would use PQ transparent funds (see [pqSpendUseAtInput]),
 * and suspends until the user answers. This is the only place a Pay or Swap shows the warning: the quote's Confirm
 * and the review screen never show it again, so it appears once per transaction. A swap into ZEC spends no ZEC from
 * the wallet and never asks.
 *
 * [flow] picks the noun of the copy: [PqSpendFlow.PAYMENT] or [PqSpendFlow.SWAP].
 */
internal class PqSpendWarningGate(
    private val flow: PqSpendFlow,
    private val pqTestTools: PqTestToolsRepository,
) {
    private val sheetFlow = MutableStateFlow<ZashiConfirmationState?>(null)

    private var pendingAnswer: CompletableDeferred<Boolean>? = null

    /** The warning sheet while it is shown, null otherwise. */
    val sheet: StateFlow<ZashiConfirmationState?> = sheetFlow.asStateFlow()

    /**
     * Whether the Review or Get a Quote tap may go on: true right away when [account] spending [amount] uses no PQ
     * transparent funds, otherwise once the user taps Continue Anyway on the warning. Cancel and back answer false
     * and leave the input screen with its values as it is. A new call answers a still pending one with false.
     */
    suspend fun confirm(
        account: WalletAccount?,
        amount: Zatoshi?
    ): Boolean {
        val use = pqSpendUseAtInput(pqTestTools.spendSimulation.value, account, amount) ?: return true
        val previous = pendingAnswer
        val answer = CompletableDeferred<Boolean>()
        pendingAnswer = answer
        previous?.complete(false)
        sheetFlow.update {
            pqSpendingWarningSheetState(
                flow = flow,
                use = use,
                onContinue = { answer.complete(true) },
                onCancel = { answer.complete(false) },
            )
        }
        val isConfirmed =
            try {
                answer.await()
            } finally {
                if (pendingAnswer === answer) {
                    pendingAnswer = null
                    sheetFlow.update { null }
                }
            }
        if (isConfirmed) delay(SHEET_HIDE_DELAY_MS.milliseconds)
        return isConfirmed
    }
}
