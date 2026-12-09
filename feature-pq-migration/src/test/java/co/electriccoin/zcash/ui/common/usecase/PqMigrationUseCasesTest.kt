package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.model.UnifiedSpendingKey
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.repository.BiometricRepository
import co.electriccoin.zcash.ui.common.repository.BiometricsCancelledException
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.PqSubmitState
import co.electriccoin.zcash.ui.screen.error.ErrorArgs
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.progress.PqProgressArgs
import co.electriccoin.zcash.ui.screen.pqmigration.review.PqReviewArgs
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PqMigrationUseCasesTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val navigateToError = mockk<NavigateToErrorUseCase>(relaxed = true)
    private val repository = PqMigrationRepositoryImpl()
    private val selection = PqMigrationSelectionRepositoryImpl()
    private val sdk = FakePqMigrationSdk(confirmationDelayMillis = 0L)

    private val create = CreatePqMigrationProposalUseCase(sdk, selection, repository, router, navigateToError)

    @Test
    fun createStoresTheProposalAndOpensReview() =
        runBlocking<Unit> {
            create()

            assertNotNull(repository.proposal.value)
            verify(exactly = 1) { router.forward(PqReviewArgs) }
        }

    @Test
    fun createShowsTheGenericErrorWhenNothingIsSelected() =
        runBlocking<Unit> {
            selection.onTransparentToggled()

            create()

            assertNull(repository.proposal.value)
            verify(exactly = 1) { navigateToError(ofType<ErrorArgs.General>(), any()) }
            verify(exactly = 0) { router.forward(PqReviewArgs) }
        }

    @Test
    fun createFailsOnAnEmptyWalletWithoutOpeningReview() =
        runBlocking<Unit> {
            val empty = Zatoshi(0L)
            val emptyCreate =
                CreatePqMigrationProposalUseCase(
                    FakePqMigrationSdk(PqMigrationBalances(empty, empty, empty, empty)),
                    selection,
                    repository,
                    router,
                    navigateToError
                )

            emptyCreate()

            verify(exactly = 0) { router.forward(PqReviewArgs) }
        }

    private fun submitUseCase(biometrics: BiometricRepository) =
        SubmitPqMigrationUseCase(
            pqMigrationSdk = sdk,
            pqMigrationRepository = repository,
            spendingKeyDataSource =
                mockk<ZashiSpendingKeyDataSource> {
                    coEvery { getZashiSpendingKey() } returns mockk<UnifiedSpendingKey>()
                },
            biometricRepository = biometrics,
            navigationRouter = router
        )

    @Test
    fun submitOpensProgressAndEndsInSuccess() =
        runBlocking<Unit> {
            create()

            submitUseCase(mockk(relaxed = true))()

            verify(exactly = 1) { router.replace(PqProgressArgs) }
            val result = withTimeout(5_000) { repository.submitState.first { it is PqSubmitState.Success } }
            assertIs<PqSubmitState.Success>(result)
        }

    @Test
    fun cancelledBiometricsSubmitNothing() =
        runBlocking<Unit> {
            create()
            val biometrics =
                mockk<BiometricRepository> {
                    coEvery { requestBiometrics(any()) } throws BiometricsCancelledException()
                }

            submitUseCase(biometrics)()

            verify(exactly = 0) { router.replace(PqProgressArgs) }
            assertNull(repository.submitState.value)
        }
}
