package co.electriccoin.zcash.ui.screen.balances.breakdown

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ModalBottomSheetState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.StringResourceColor
import co.electriccoin.zcash.ui.design.util.StyledStringResource
import co.electriccoin.zcash.ui.design.util.StyledStringStyle
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.design.util.withStyle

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
    /**
     * The amount in ZEC, in the label colour for a pool that holds nothing. While balances are hidden the placeholder
     * shows in its own colour, so it never reveals which pools are empty.
     */
    val amount: StyledStringResource,
    /** Fiat equivalent; `null` when currency conversion is disabled or unavailable. */
    val fiat: StringResource?,
    /** A button at the end of the card, such as Move Funds on the PQ Transparent tile. */
    val action: ButtonState? = null,
) {
    companion object {
        /** A card of [amount] in ZEC, dimmed to the label colour when [isAmountDimmed]. */
        fun create(
            title: StringResource,
            amount: Zatoshi,
            fiat: StringResource?,
            isAmountDimmed: Boolean = false,
            action: ButtonState? = null,
        ) = BalanceBreakdownItemState(
            title = title,
            amount =
                stringRes(amount) withStyle
                    StyledStringStyle(
                        color = if (isAmountDimmed) StringResourceColor.TERTIARY else StringResourceColor.PRIMARY
                    ),
            fiat = fiat,
            action = action,
        )
    }
}
