package co.electriccoin.zcash.ui.screen.balances.breakdown

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ModalBottomSheetState
import co.electriccoin.zcash.ui.design.util.StringResource

data class BalanceBreakdownState(
    val title: StringResource,
    val subtitle: StringResource,
    val total: BalanceBreakdownItemState,
    val pools: List<BalanceBreakdownItemState>,
    /** The PQ Transparent tile, with its own Move Funds button while anything is left to move. */
    val tpqPool: BalanceBreakdownItemState? = null,
    val positive: ButtonState,
    override val onBack: () -> Unit,
) : ModalBottomSheetState

data class BalanceBreakdownItemState(
    val title: StringResource,
    val amount: Zatoshi,
    /** Fiat equivalent; `null` when currency conversion is disabled or unavailable. */
    val fiat: StringResource?,
    /** A button at the end of the card, such as Move Funds on the PQ Transparent tile. */
    val action: ButtonState? = null,
    /** Shows [amount] in the label colour, as a pool that holds nothing does. */
    val isAmountDimmed: Boolean = false,
) {
    /**
     * Whether [amount] is drawn dimmed. Never while balances are hidden: the placeholder takes the amount's colour, so
     * a dimmed placeholder would reveal which pools are empty.
     */
    fun isAmountShownDimmed(isBalanceVisible: Boolean) = isAmountDimmed && isBalanceVisible
}
