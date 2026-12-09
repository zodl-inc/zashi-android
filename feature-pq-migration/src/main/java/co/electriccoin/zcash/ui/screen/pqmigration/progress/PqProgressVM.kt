package co.electriccoin.zcash.ui.screen.pqmigration.progress

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.stateIn
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepository
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqSubmitState
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.util.imageRes
import co.electriccoin.zcash.ui.design.util.loadingImageRes
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.design.util.withStyle
import co.electriccoin.zcash.ui.screen.transactionprogress.TransactionProgressState
import co.electriccoin.zcash.ui.screen.transactionprogress.TransactionProgressState.Background
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import co.electriccoin.zcash.ui.design.R as DesignR

class PqProgressVM(
    private val navigationRouter: NavigationRouter,
    private val pqMigrationRepository: PqMigrationRepository,
    private val selectionRepository: PqMigrationSelectionRepository,
) : ViewModel() {
    val state: StateFlow<TransactionProgressState?> =
        pqMigrationRepository.submitState
            .filterNotNull()
            .map(::createState)
            .stateIn(this)

    private fun createState(submitState: PqSubmitState) =
        when (submitState) {
            PqSubmitState.Submitting -> {
                TransactionProgressState(
                    background = null,
                    image = loadingImageRes(),
                    title = stringRes(DesignR.string.pqMigration_progress_title),
                    subtitle = stringRes(DesignR.string.pqMigration_progress_subtitle).withStyle(),
                    middleButton = null,
                    primaryButton = null,
                    secondaryButton = null,
                    // The migration keeps going in the background; leaving is allowed but does not cancel it.
                    onBack = ::onClose
                )
            }

            is PqSubmitState.Success -> {
                TransactionProgressState(
                    background = Background.SUCCESS,
                    image = imageRes(R.drawable.ic_fist_punch),
                    title = stringRes(DesignR.string.pqMigration_success_title),
                    subtitle = stringRes(DesignR.string.pqMigration_success_subtitle).withStyle(),
                    middleButton = null,
                    primaryButton = doneButton(DesignR.string.pqMigration_progress_done),
                    secondaryButton = null,
                    onBack = ::onClose
                )
            }

            is PqSubmitState.Failure -> {
                TransactionProgressState(
                    background = Background.ERROR,
                    image = imageRes(R.drawable.ic_multi_trx_send_failed),
                    title = stringRes(DesignR.string.pqMigration_failure_title),
                    subtitle = stringRes(DesignR.string.pqMigration_failure_subtitle).withStyle(),
                    middleButton = null,
                    primaryButton = doneButton(DesignR.string.general_close),
                    secondaryButton = null,
                    onBack = ::onClose
                )
            }
        }

    private fun doneButton(text: Int) =
        ButtonState(
            text = stringRes(text),
            style = ButtonStyle.PRIMARY,
            onClick = ::onClose
        )

    private fun onClose() {
        pqMigrationRepository.clear()
        selectionRepository.clear()
        navigationRouter.backToRoot()
    }
}
