package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.CheckboxState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes

data class PqSelectFundsState(
    val title: StringResource,
    val subtitle: StringResource,
    val transparent: PqPoolCardState,
    val shielded: PqPoolCardState,
    val totalLabel: StringResource,
    val total: StringResource,
    val sendToLabel: StringResource,
    val sendTo: StringResource,
    /** Shown while shielded funds are selected, since they become public once moved. */
    val shieldedDisclaimer: StringResource?,
    val reviewButton: ButtonState,
    val onBack: () -> Unit,
) {
    companion object {
        val preview = preview(transparentChecked = true, shieldedChecked = false)

        val previewBothChecked = preview(transparentChecked = true, shieldedChecked = true)

        val previewNothingChecked = preview(transparentChecked = false, shieldedChecked = false)

        @Suppress("LongParameterList")
        fun create(
            transparentAmount: StringResource,
            shieldedAmount: StringResource,
            transparentChecked: Boolean,
            shieldedChecked: Boolean,
            total: StringResource,
            isReviewEnabled: Boolean,
            onTransparentClick: () -> Unit,
            onShieldedClick: () -> Unit,
            onEditAmountClick: () -> Unit,
            onReviewClick: () -> Unit,
            onBack: () -> Unit,
        ) = PqSelectFundsState(
            title = stringRes(R.string.pqMigration_selectFunds_title),
            subtitle = stringRes(R.string.pqMigration_selectFunds_subtitle),
            transparent =
                PqPoolCardState(
                    checkbox =
                        CheckboxState(
                            title = stringRes(R.string.pqMigration_selectFunds_transparent),
                            subtitle = transparentAmount,
                            isChecked = transparentChecked,
                            onClick = onTransparentClick
                        ),
                    // The transparent balance always moves in full.
                    editAmountButton = null
                ),
            shielded =
                PqPoolCardState(
                    checkbox =
                        CheckboxState(
                            title = stringRes(R.string.pqMigration_selectFunds_shielded),
                            subtitle = shieldedAmount,
                            isChecked = shieldedChecked,
                            onClick = onShieldedClick
                        ),
                    editAmountButton =
                        ButtonState(
                            text = stringRes(R.string.pqMigration_selectFunds_editAmount),
                            style = ButtonStyle.SECONDARY,
                            onClick = onEditAmountClick
                        ).takeIf { shieldedChecked }
                ),
            totalLabel = stringRes(R.string.pqMigration_selectFunds_total),
            total = total,
            sendToLabel = stringRes(R.string.pqMigration_selectFunds_sendTo),
            sendTo = stringRes(R.string.pqMigration_selectFunds_quantumSafeAddress),
            shieldedDisclaimer =
                stringRes(R.string.pqMigration_selectFunds_shieldedDisclaimer).takeIf { shieldedChecked },
            reviewButton =
                ButtonState(
                    text = stringRes(R.string.pqMigration_selectFunds_review),
                    style = ButtonStyle.PRIMARY,
                    isEnabled = isReviewEnabled,
                    onClick = onReviewClick
                ),
            onBack = onBack
        )

        private fun preview(
            transparentChecked: Boolean,
            shieldedChecked: Boolean
        ) = create(
            transparentAmount = stringRes("0.100 ZEC"),
            shieldedAmount = stringRes("6.023 ZEC"),
            transparentChecked = transparentChecked,
            shieldedChecked = shieldedChecked,
            total =
                stringRes(
                    when {
                        transparentChecked && shieldedChecked -> "6.123 ZEC"
                        transparentChecked -> "0.100 ZEC"
                        shieldedChecked -> "6.023 ZEC"
                        else -> "0 ZEC"
                    }
                ),
            isReviewEnabled = transparentChecked || shieldedChecked,
            onTransparentClick = {},
            onShieldedClick = {},
            onEditAmountClick = {},
            onReviewClick = {},
            onBack = {}
        )
    }
}

/** One pool row: its checkbox, and an Edit Amount button for pools whose amount the user can change. */
data class PqPoolCardState(
    val checkbox: CheckboxState,
    val editAmountButton: ButtonState?,
)
