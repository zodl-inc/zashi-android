package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.PqMigrationException
import cash.z.ecc.android.sdk.PqMigrationFailure
import cash.z.ecc.android.sdk.PqMigrationProposal
import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.repository.BiometricRepository
import co.electriccoin.zcash.ui.common.repository.BiometricRequest
import co.electriccoin.zcash.ui.common.repository.BiometricsCancelledException
import co.electriccoin.zcash.ui.common.repository.BiometricsFailureException
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepository
import co.electriccoin.zcash.ui.common.repository.PqSubmitState
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.pqmigration.progress.PqProgressArgs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Authenticates, opens the progress screen and submits the proposal in a scope that outlives the screens, so closing
 * Review or Progress never cancels a migration that is already going out.
 */
class SubmitPqMigrationUseCase(
    private val pqMigrationSdk: PqMigrationSdk,
    private val pqMigrationRepository: PqMigrationRepository,
    private val spendingKeyDataSource: ZashiSpendingKeyDataSource,
    private val biometricRepository: BiometricRepository,
    private val navigationRouter: NavigationRouter,
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    suspend operator fun invoke() {
        val proposal = pqMigrationRepository.proposal.value
        if (proposal != null && authenticate()) {
            pqMigrationRepository.setSubmitState(PqSubmitState.Submitting)
            navigationRouter.replace(PqProgressArgs)
            scope.launch { submit(proposal) }
        }
    }

    /** False when the user cancelled the prompt or it failed. */
    private suspend fun authenticate(): Boolean =
        try {
            biometricRepository.requestBiometrics(
                BiometricRequest(
                    message =
                        stringRes(
                            R.string.authentication_system_ui_subtitle,
                            stringRes(R.string.authentication_use_case_send_funds)
                        )
                )
            )
            true
        } catch (_: BiometricsFailureException) {
            false
        } catch (_: BiometricsCancelledException) {
            false
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun submit(proposal: PqMigrationProposal) {
        val usk = spendingKeyDataSource.getZashiSpendingKey()
        val result =
            try {
                PqSubmitState.Success(pqMigrationSdk.submitMigration(proposal, usk))
            } catch (e: PqMigrationFailure) {
                PqSubmitState.Failure(e.reason)
            } catch (e: Exception) {
                PqSubmitState.Failure(PqMigrationException.Failed(e.message.orEmpty()))
            }
        pqMigrationRepository.setSubmitState(result)
    }
}
