package co.electriccoin.zcash.ui.screen.pqmigration.help

import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.ModalBottomSheetState
import co.electriccoin.zcash.ui.design.util.ImageResource
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.pqmigration.common.PqInfoPointState
import co.electriccoin.zcash.pqmigration.R as PqR

/** "Moving Funds to a Post Quantum Transparent Address": what the Select Funds help button opens. */
data class PqHelpState(
    val title: StringResource,
    val body: StringResource,
    val points: List<PqInfoPointState>,
    val gotItButton: ButtonState,
    override val onBack: () -> Unit,
) : ModalBottomSheetState {
    companion object {
        val preview = create(onBack = {})

        fun create(onBack: () -> Unit) =
            PqHelpState(
                title = stringRes(R.string.pqMigration_help_title),
                body = stringRes(R.string.pqMigration_help_body),
                points =
                    listOf(
                        PqInfoPointState(
                            ImageResource.ByDrawable(PqR.drawable.ic_pq_check_circle),
                            stringRes(R.string.pqMigration_help_point1_title),
                            stringRes(R.string.pqMigration_help_point1_text)
                        ),
                        PqInfoPointState(
                            ImageResource.ByDrawable(PqR.drawable.ic_pq_eye),
                            stringRes(R.string.pqMigration_help_point2_title),
                            stringRes(R.string.pqMigration_help_point2_text)
                        ),
                        PqInfoPointState(
                            ImageResource.ByDrawable(PqR.drawable.ic_pq_switch),
                            stringRes(R.string.pqMigration_help_point3_title),
                            stringRes(R.string.pqMigration_help_point3_text)
                        ),
                        PqInfoPointState(
                            ImageResource.ByDrawable(PqR.drawable.ic_pq_info_circle),
                            stringRes(R.string.pqMigration_help_point4_title),
                            stringRes(R.string.pqMigration_help_point4_text)
                        ),
                    ),
                gotItButton =
                    ButtonState(
                        text = stringRes(R.string.pqMigration_help_gotIt),
                        style = ButtonStyle.PRIMARY,
                        onClick = onBack
                    ),
                onBack = onBack
            )
    }
}
