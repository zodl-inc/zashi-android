package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes

data class PqSelectFundsState(
    val title: StringResource,
    val onBack: () -> Unit,
) {
    companion object {
        val preview = create(onBack = {})

        fun create(onBack: () -> Unit) =
            PqSelectFundsState(
                title = stringRes(co.electriccoin.zcash.ui.design.R.string.pqMigration_selectFunds_title),
                onBack = onBack
            )
    }
}
