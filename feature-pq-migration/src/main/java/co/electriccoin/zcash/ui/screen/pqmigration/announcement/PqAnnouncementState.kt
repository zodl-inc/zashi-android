package co.electriccoin.zcash.ui.screen.pqmigration.announcement

import androidx.annotation.DrawableRes
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.ModalBottomSheetState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.pqmigration.R as PqR

/** "Say Hello to Quantum Safe": the sheet the Home prompt's View button opens. */
data class PqAnnouncementState(
    val title: StringResource,
    val body: StringResource,
    val points: List<Point>,
    val notNowButton: ButtonState,
    val moveFundsButton: ButtonState,
    override val onBack: () -> Unit,
) : ModalBottomSheetState {
    data class Point(
        @param:DrawableRes val icon: Int,
        val title: StringResource,
        val text: StringResource,
    )

    companion object {
        val preview = create(onNotNow = {}, onMoveFunds = {}, onBack = {})

        fun create(
            onNotNow: () -> Unit,
            onMoveFunds: () -> Unit,
            onBack: () -> Unit,
        ) = PqAnnouncementState(
            title = stringRes(R.string.pqMigration_announcement_title),
            body = stringRes(R.string.pqMigration_announcement_body),
            points =
                listOf(
                    Point(
                        PqR.drawable.ic_pq_atom,
                        stringRes(R.string.pqMigration_announcement_point1_title),
                        stringRes(R.string.pqMigration_announcement_point1_text)
                    ),
                    Point(
                        PqR.drawable.ic_pq_check_circle,
                        stringRes(R.string.pqMigration_announcement_point2_title),
                        stringRes(R.string.pqMigration_announcement_point2_text)
                    ),
                    Point(
                        PqR.drawable.ic_pq_switch,
                        stringRes(R.string.pqMigration_announcement_point3_title),
                        stringRes(R.string.pqMigration_announcement_point3_text)
                    ),
                    Point(
                        PqR.drawable.ic_pq_wallet,
                        stringRes(R.string.pqMigration_announcement_point4_title),
                        stringRes(R.string.pqMigration_announcement_point4_text)
                    ),
                ),
            notNowButton =
                ButtonState(
                    text = stringRes(R.string.pqMigration_announcement_notNow),
                    style = ButtonStyle.SECONDARY,
                    onClick = onNotNow
                ),
            moveFundsButton =
                ButtonState(
                    text = stringRes(R.string.pqMigration_announcement_moveFunds),
                    style = ButtonStyle.PRIMARY,
                    onClick = onMoveFunds
                ),
            onBack = onBack
        )
    }
}
