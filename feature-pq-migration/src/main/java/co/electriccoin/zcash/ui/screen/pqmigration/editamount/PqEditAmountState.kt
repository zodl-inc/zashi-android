package co.electriccoin.zcash.ui.screen.pqmigration.editamount

import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.ChipButtonState
import co.electriccoin.zcash.ui.design.component.ModalBottomSheetState
import co.electriccoin.zcash.ui.design.component.NumberTextFieldInnerState
import co.electriccoin.zcash.ui.design.component.NumberTextFieldState
import co.electriccoin.zcash.ui.design.component.SendMaxChipState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes

/** Edit Amount drawer: how much to move from each shielded pool. */
data class PqEditAmountState(
    val title: StringResource,
    val subtitle: StringResource,
    /** Pools holding funds, one chip each; the edited pool's chip is selected. */
    val pools: List<ChipPoolState>,
    /** Pools with nothing to move, tucked into a collapsed section. */
    val emptyPools: EmptyPoolsState?,
    val editedPool: EditedPoolState?,
    val moving: StringResource,
    val doneButton: ButtonState,
    override val onBack: () -> Unit,
) : ModalBottomSheetState {
    data class ChipPoolState(
        val chip: ChipButtonState,
        val isSelected: Boolean,
    )

    data class EmptyPoolsState(
        val title: StringResource,
        val isExpanded: Boolean,
        val pools: List<StringResource>,
        val onToggle: () -> Unit,
    )

    data class EditedPoolState(
        val name: StringResource,
        val spendable: StringResource,
        val amountLabel: StringResource,
        val amount: NumberTextFieldState,
        val maxChip: SendMaxChipState,
    )

    companion object {
        val preview = preview(isExpanded = false)

        val previewExpanded = preview(isExpanded = true)

        @Suppress("LongParameterList")
        fun create(
            pools: List<ChipPoolState>,
            emptyPools: EmptyPoolsState?,
            editedPool: EditedPoolState?,
            moving: StringResource,
            isDoneEnabled: Boolean,
            onDoneClick: () -> Unit,
            onBack: () -> Unit,
        ) = PqEditAmountState(
            title = stringRes(R.string.pqMigration_editAmount_title),
            subtitle = stringRes(R.string.pqMigration_editAmount_subtitle),
            pools = pools,
            emptyPools = emptyPools,
            editedPool = editedPool,
            moving = moving,
            doneButton =
                ButtonState(
                    text = stringRes(R.string.pqMigration_editAmount_done),
                    style = ButtonStyle.PRIMARY,
                    isEnabled = isDoneEnabled,
                    onClick = onDoneClick
                ),
            onBack = onBack
        )

        private fun preview(isExpanded: Boolean) =
            create(
                pools =
                    listOf(
                        ChipPoolState(ChipButtonState(stringRes("Orchard"), onClick = {}), isSelected = true),
                        ChipPoolState(ChipButtonState(stringRes("Sapling"), onClick = {}), isSelected = false),
                    ),
                emptyPools =
                    EmptyPoolsState(
                        title = stringRes("Pools without funds"),
                        isExpanded = isExpanded,
                        pools = listOf(stringRes("Ironwood  0 ZEC")),
                        onToggle = {}
                    ),
                editedPool =
                    EditedPoolState(
                        name = stringRes("Orchard"),
                        spendable = stringRes("3.100 ZEC spendable"),
                        amountLabel = stringRes("Amount"),
                        amount =
                            NumberTextFieldState(
                                innerState = NumberTextFieldInnerState(),
                                onValueChange = {}
                            ),
                        maxChip = SendMaxChipState(isEnabled = true, onClick = {})
                    ),
                moving = stringRes("Moving 5.913 of 5.913 ZEC"),
                isDoneEnabled = true,
                onDoneClick = {},
                onBack = {}
            )
    }
}
