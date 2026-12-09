package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.PqMigrationException
import cash.z.ecc.android.sdk.PqMigrationProposal
import cash.z.ecc.android.sdk.model.TransactionId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Outcome of the migration transaction, shown by the progress screen. */
sealed interface PqSubmitState {
    data object Submitting : PqSubmitState

    data class Success(
        val txId: TransactionId
    ) : PqSubmitState

    data class Failure(
        val reason: PqMigrationException?
    ) : PqSubmitState
}

/** The built migration proposal and the state of its submission, shared by Review and Progress. */
interface PqMigrationRepository {
    val proposal: StateFlow<PqMigrationProposal?>
    val submitState: StateFlow<PqSubmitState?>

    fun setProposal(proposal: PqMigrationProposal)

    fun setSubmitState(state: PqSubmitState)

    fun clear()
}

class PqMigrationRepositoryImpl : PqMigrationRepository {
    override val proposal = MutableStateFlow<PqMigrationProposal?>(null)
    override val submitState = MutableStateFlow<PqSubmitState?>(null)

    override fun setProposal(proposal: PqMigrationProposal) = this.proposal.update { proposal }

    override fun setSubmitState(state: PqSubmitState) = submitState.update { state }

    override fun clear() {
        proposal.update { null }
        submitState.update { null }
    }
}
