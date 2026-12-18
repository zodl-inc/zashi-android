package co.electriccoin.zcash.ui.screen.transactionprogress

import co.electriccoin.zcash.ui.common.datasource.TPQMigrationTransactionProposal
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.component.QuantumSafeMedallionStyle
import co.electriccoin.zcash.ui.design.util.asPrivacySensitive
import co.electriccoin.zcash.ui.design.util.loadingImageRes
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.design.util.stringResByDateTime
import co.electriccoin.zcash.ui.design.util.withStyle
import java.time.ZonedDateTime
import co.electriccoin.zcash.ui.design.R as DesignR

/**
 * The Quantum Safe migration's success: a receipt with the amount, the fee and the [time], and View Balances. Built
 * apart from [TransactionProgressVM] so the shared screen only differs by type in its state, not in its logic.
 */
internal fun createTPQMigrationSuccessState(
    proposal: TPQMigrationTransactionProposal,
    time: ZonedDateTime,
    onClose: () -> Unit,
    onViewBalances: () -> Unit,
) = TransactionProgressState(
    onBack = onClose,
    background = null,
    image = loadingImageRes(),
    medallion = QuantumSafeMedallionStyle.MOVED,
    title = stringRes(""),
    subtitle = stringRes("").withStyle(),
    middleButton = null,
    secondaryButton =
        ButtonState(
            text = stringRes(DesignR.string.pqMigration_success_viewBalances),
            style = ButtonStyle.SECONDARY,
            onClick = onViewBalances
        ),
    primaryButton =
        ButtonState(
            text = stringRes(DesignR.string.pqMigration_progress_done),
            style = ButtonStyle.PRIMARY,
            onClick = onClose
        ),
    receipt =
        TransactionReceiptState(
            label = stringRes(DesignR.string.pqMigration_success_title),
            amount = proposal.amountReceived,
            rows =
                listOf(
                    stringRes(DesignR.string.pqMigration_success_to) to
                        stringRes(DesignR.string.pqMigration_selectFunds_quantumSafeAddress),
                    stringRes(DesignR.string.pqMigration_review_fee) to stringRes(proposal.fee).asPrivacySensitive(),
                    stringRes(DesignR.string.pqMigration_success_time) to
                        stringResByDateTime(time, useFullFormat = true)
                )
        )
)
