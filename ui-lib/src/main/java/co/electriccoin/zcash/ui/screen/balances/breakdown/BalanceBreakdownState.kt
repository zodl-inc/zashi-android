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
    /** The Quantum Safe pool card; opens the PQ migration. Null while the migration entry is disabled. */
    val pqPool: BalanceBreakdownItemState? = null,
    val positive: ButtonState,
    override val onBack: () -> Unit,
) : ModalBottomSheetState

data class BalanceBreakdownItemState(
    val title: StringResource,
    val amount: Zatoshi,
    /** Fiat equivalent; `null` when currency conversion is disabled or unavailable. */
    val fiat: StringResource?,
    /** Makes the whole card tappable, with [hint] as its call to action. */
    val onClick: (() -> Unit)? = null,
    val hint: StringResource? = null,
)
