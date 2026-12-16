package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.annotation.DrawableRes
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.IconButtonState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.R as UiR

data class PqSelectFundsState(
    val appBarTitle: StringResource,
    val title: StringResource,
    val subtitle: StringResource,
    /**
     * The Transparent card comes first. A card is null (not shown) when it cannot move on its own: Transparent below
     * the movable threshold, Shielded (Sapling, Orchard and Ironwood together) below it.
     */
    val transparent: PqPoolCardState?,
    val shielded: PqPoolCardState?,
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

        /**
         * Only Shielded is shown (frame 4a): the Transparent row is hidden, so the screen opens with nothing ticked and
         * Review disabled until the user ticks Shielded.
         */
        val previewShieldedOnly = preview(transparentChecked = false, shieldedChecked = false, showTransparent = false)

        /** After Done in the drawer: the Shielded card shows "X of Y" (frame 7). */
        val previewAfterDone =
            preview(
                transparentChecked = true,
                shieldedChecked = true,
                shieldedAmount = "4.423 ZEC",
                shieldedCaption = "of 6.023 ZEC",
                total = "4.523 ZEC"
            )

        /** The SDK refuses the ticked funds as too large for one transaction: a red note, Review disabled. */
        val previewTooLarge = preview(transparentChecked = false, shieldedChecked = true, isTooLarge = true)

        /**
         * [transparentAmount] and [shieldedAmount] are null for a row that is not shown. [shieldedCaption] says which
         * pools hold the funds, or "of Y" once less than everything moves.
         */
        @Suppress("LongParameterList")
        fun create(
            transparentAmount: StringResource?,
            shieldedAmount: StringResource?,
            shieldedCaption: StringResource?,
            transparentChecked: Boolean,
            shieldedChecked: Boolean,
            total: StringResource,
            isReviewEnabled: Boolean,
            isTooLarge: Boolean,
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
            transparent =
                transparentAmount?.let {
                    PqPoolCardState(
                        title = stringRes(R.string.pqMigration_selectFunds_transparent),
                        icon = UiR.drawable.ic_shield_off,
                        amount = it,
                        caption = null,
                        isChecked = transparentChecked,
                        isDimmed = false,
                        // The transparent balance always moves in full.
                        editAmountButton = null,
                        onClick = onTransparentClick
                    )
                },
            shielded =
                shieldedAmount?.let {
                    PqPoolCardState(
                        title = stringRes(R.string.pqMigration_selectFunds_shielded),
                        icon = UiR.drawable.ic_shield_tick,
                        amount = it,
                        caption = shieldedCaption,
                        isChecked = shieldedChecked,
                        isDimmed = !shieldedChecked,
                        editAmountButton =
                            ButtonState(
                                text = stringRes(R.string.pqMigration_selectFunds_editAmount),
                                style = ButtonStyle.SECONDARY,
                                onClick = onEditAmountClick
                            ).takeIf { shieldedChecked },
                        onClick = onShieldedClick
                    )
                },
            totalLabel = stringRes(R.string.pqMigration_selectFunds_total),
            total = total,
            sendToLabel = stringRes(R.string.pqMigration_selectFunds_sendTo),
            sendTo = stringRes(R.string.pqMigration_selectFunds_quantumSafeAddress),
            notes =
                listOfNotNull(
                    PqNoteState(
                        icon = UiR.drawable.ic_warning_triangle,
                        text = stringRes(R.string.pqMigration_selectFunds_tooLarge),
                        isWarning = true
                    ).takeIf { isTooLarge },
                    PqNoteState(
                        icon = UiR.drawable.ic_warning_triangle,
                        text = stringRes(R.string.pqMigration_selectFunds_shieldedDisclaimer),
                        isWarning = true
                    ).takeIf { shieldedChecked },
                    PqNoteState(
                        icon = R.drawable.ic_info,
                        text = stringRes(R.string.pqMigration_selectFunds_infoNote),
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

        @Suppress("LongParameterList")
        private fun preview(
            transparentChecked: Boolean,
            shieldedChecked: Boolean,
            showTransparent: Boolean = true,
            shieldedAmount: String = "6.023 ZEC",
            shieldedCaption: String = "in 3 pools",
            total: String? = null,
            isTooLarge: Boolean = false
        ) = create(
            transparentAmount = stringRes("0.100 ZEC").takeIf { showTransparent },
            shieldedAmount = stringRes(shieldedAmount),
            shieldedCaption = stringRes(shieldedCaption),
            transparentChecked = transparentChecked,
            shieldedChecked = shieldedChecked,
            total =
                stringRes(
                    total
                        ?: when {
                            transparentChecked && shieldedChecked -> "6.123 ZEC"
                            transparentChecked -> "0.100 ZEC"
                            shieldedChecked -> "6.023 ZEC"
                            else -> "0 ZEC"
                        }
                ),
            isReviewEnabled = (transparentChecked || shieldedChecked) && !isTooLarge,
            isTooLarge = isTooLarge,
            onTransparentClick = {},
            onShieldedClick = {},
            onEditAmountClick = {},
            onReviewClick = {},
            onHelpClick = {},
            onBack = {}
        )
    }
}

/**
 * One pool card: icon and title, the amount, an optional caption, an Edit Amount button and the checkbox. [isDimmed]
 * shows the title and amount in the secondary text colour, as the Shielded card does until it is ticked.
 */
data class PqPoolCardState(
    val title: StringResource,
    @param:DrawableRes val icon: Int,
    val amount: StringResource,
    val caption: StringResource?,
    val isChecked: Boolean,
    val isDimmed: Boolean,
    val editAmountButton: ButtonState?,
    val onClick: () -> Unit,
)

data class PqNoteState(
    @param:DrawableRes val icon: Int,
    val text: StringResource,
    val isWarning: Boolean,
)
