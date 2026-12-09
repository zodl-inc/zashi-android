package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.model.UnifiedSpendingKey
import co.electriccoin.zcash.ui.common.datasource.PqMigrationTransactionProposal
import co.electriccoin.zcash.ui.common.model.SubmitResult
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ZashiProposalRepositoryPqTest {
    private val sdk = FakePqMigrationSdk(confirmationDelayMillis = 0L)

    private val repository =
        ZashiProposalRepositoryImpl(
            accountDataSource = mockk(relaxed = true),
            proposalDataSource = mockk(relaxed = true),
            zashiSpendingKeyDataSource =
                mockk {
                    coEvery { getZashiSpendingKey() } returns mockk<UnifiedSpendingKey>()
                },
            signerCapabilitiesProvider = mockk(relaxed = true),
            pqMigrationSdk = sdk,
        )

    @Test
    fun adoptsAPqMigrationAsTheCurrentTransaction() =
        runBlocking<Unit> {
            val migration = sdk.proposeMigration(sdk.defaultSelection())

            repository.setPqMigrationProposal(migration)

            assertEquals(PqMigrationTransactionProposal(migration), repository.transactionProposal.value)
        }

    @Test
    fun submitsThroughThePqSdkAndReportsTheTransactionId() =
        runBlocking<Unit> {
            repository.setPqMigrationProposal(sdk.proposeMigration(sdk.defaultSelection()))

            val result = repository.submit()

            assertIs<SubmitResult.Success>(result)
            assertEquals(1, result.txIds.size)
            assertIs<SubmitProposalState.Result>(repository.submitState.value)
        }

    @Test
    fun clearDropsTheProposalAndTheSubmitState() =
        runBlocking<Unit> {
            repository.setPqMigrationProposal(sdk.proposeMigration(sdk.defaultSelection()))
            repository.submit()

            repository.clear()

            assertNull(repository.transactionProposal.value)
            assertNull(repository.submitState.value)
        }
}
