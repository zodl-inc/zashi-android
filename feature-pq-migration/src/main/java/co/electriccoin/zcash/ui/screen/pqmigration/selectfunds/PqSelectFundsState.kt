package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.annotation.DrawableRes
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.IconButtonState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.pqmigration.R as PqR
import co.electriccoin.zcash.ui.R as UiR

data class PqSelectFundsState(
    val appBarTitle: StringResource,
    val title: StringResource,
    val subtitle: StringResource,
    val shielded: PqPoolCardState,
    val transparent: PqPoolCardState,
    val totalLabel: StringResource,
    val total: StringResource,
    val sendToLabel: StringResource,
    val sendTo: StringResource,
    /** Pinned above Review: the shielded-becomes-public warning (only while shielded is selected) and a hint. */
    val notes: List<PqNoteState>,
    val reviewButton: ButtonState,
    /** The "?" in the app bar; opens the help sheet. */
    val helpButton: IconButtonState,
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
            shieldedPoolCount: Int,
            transparentChecked: Boolean,
            shieldedChecked: Boolean,
            total: StringResource,
            isReviewEnabled: Boolean,
            onTransparentClick: () -> Unit,
            onShieldedClick: () -> Unit,
            onEditAmountClick: () -> Unit,
            onReviewClick: () -> Unit,
            onHelpClick: () -> Unit,
            onBack: () -> Unit,
        ) = PqSelectFundsState(
            appBarTitle = stringRes(R.string.pqMigration_selectFunds_appBarTitle),
            title = stringRes(R.string.pqMigration_selectFunds_title),
            subtitle = stringRes(R.string.pqMigration_selectFunds_subtitle),
            shielded =
                PqPoolCardState(
                    title = stringRes(R.string.pqMigration_selectFunds_shielded),
                    icon = UiR.drawable.ic_shield_tick,
                    amount = shieldedAmount,
                    caption =
                        when (shieldedPoolCount) {
                            0 -> null
                            1 -> stringRes(R.string.pqMigration_selectFunds_inOnePool)
                            else -> stringRes(R.string.pqMigration_selectFunds_inPools, shieldedPoolCount)
                        },
                    isChecked = shieldedChecked,
                    editAmountButton =
                        ButtonState(
                            text = stringRes(R.string.pqMigration_selectFunds_editAmount),
                            style = ButtonStyle.SECONDARY,
                            onClick = onEditAmountClick
                        ).takeIf { shieldedChecked },
                    onClick = onShieldedClick
                ),
            transparent =
                PqPoolCardState(
                    title = stringRes(R.string.pqMigration_selectFunds_transparent),
                    icon = UiR.drawable.ic_shield_off,
                    amount = transparentAmount,
                    caption = null,
                    isChecked = transparentChecked,
                    // The transparent balance always moves in full.
                    editAmountButton = null,
                    onClick = onTransparentClick
                ),
            totalLabel = stringRes(R.string.pqMigration_selectFunds_total),
            total = total,
            sendToLabel = stringRes(R.string.pqMigration_selectFunds_sendTo),
            sendTo = stringRes(R.string.pqMigration_selectFunds_quantumSafeAddress),
            notes =
                listOfNotNull(
                    PqNoteState(
                        icon = UiR.drawable.ic_warning_triangle,
                        text = stringRes(R.string.pqMigration_selectFunds_shieldedDisclaimer),
                        isWarning = true
                    ).takeIf { shieldedChecked },
                    PqNoteState(
                        icon = R.drawable.ic_info,
                        text = stringRes(R.string.pqMigration_selectFunds_limitedSupport),
                        isWarning = false
                    ),
                ),
            reviewButton =
                ButtonState(
                    text = stringRes(R.string.pqMigration_selectFunds_review),
                    style = ButtonStyle.PRIMARY,
                    isEnabled = isReviewEnabled,
                    onClick = onReviewClick
                ),
            helpButton = IconButtonState(UiR.drawable.ic_help, onClick = onHelpClick),
            onBack = onBack
        )

        private fun preview(
            transparentChecked: Boolean,
            shieldedChecked: Boolean
        ) = create(
            transparentAmount = stringRes("0.100 ZEC"),
            shieldedAmount = stringRes("6.023 ZEC"),
            shieldedPoolCount = 3,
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
            onHelpClick = {},
            onBack = {}
        )
    }
}

/** One pool card: icon and title, the amount, an optional caption, an Edit Amount button and the checkbox. */
data class PqPoolCardState(
    val title: StringResource,
    @param:DrawableRes val icon: Int,
    val amount: StringResource,
    val caption: StringResource?,
    val isChecked: Boolean,
    val editAmountButton: ButtonState?,
    val onClick: () -> Unit,
)

data class PqNoteState(
    @param:DrawableRes val icon: Int,
    val text: StringResource,
    val isWarning: Boolean,
)
