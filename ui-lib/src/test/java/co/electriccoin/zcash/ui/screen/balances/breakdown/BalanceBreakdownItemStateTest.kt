package co.electriccoin.zcash.ui.screen.balances.breakdown

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.design.util.stringRes
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BalanceBreakdownItemStateTest {
    private fun item(isAmountDimmed: Boolean) =
        BalanceBreakdownItemState(
            title = stringRes("Pool"),
            amount = Zatoshi(0),
            fiat = null,
            isAmountDimmed = isAmountDimmed
        )

    @Test
    fun anEmptyPoolIsDimmedWhileBalancesAreVisible() = assertTrue(item(isAmountDimmed = true).isAmountShownDimmed(true))

    @Test
    fun anEmptyPoolIsNotDimmedWhileBalancesAreHidden() =
        assertFalse(item(isAmountDimmed = true).isAmountShownDimmed(false))

    @Test
    fun aFundedPoolIsNeverDimmed() {
        assertFalse(item(isAmountDimmed = false).isAmountShownDimmed(true))
        assertFalse(item(isAmountDimmed = false).isAmountShownDimmed(false))
    }
}
