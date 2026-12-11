package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.Proposal
import cash.z.ecc.android.sdk.model.UnifiedSpendingKey
import co.electriccoin.zcash.ui.common.datasource.PqMigrationTransactionProposal
import co.electriccoin.zcash.ui.common.datasource.ProposalDataSource
import co.electriccoin.zcash.ui.common.model.SubmitResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ZashiProposalRepositoryPqTest {
    private val usk = mockk<UnifiedSpendingKey>()
    private val proposal = mockk<Proposal>()
    private val result = SubmitResult.Success(listOf("abc"))

    private val proposalDataSource =
        mockk<ProposalDataSource>(relaxed = true) {
            coEvery { submitTransaction(any(), any(), any()) } returns result
        }

    private val pqEntry = mockk<co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry>(relaxed = true)

    private val repository =
        ZashiProposalRepositoryImpl(
            accountDataSource = mockk(relaxed = true),
            proposalDataSource = proposalDataSource,
            zashiSpendingKeyDataSource =
                mockk {
                    coEvery { getZashiSpendingKey() } returns usk
                },
            signerCapabilitiesProvider = mockk(relaxed = true),
            pqMigrationEntry = pqEntry,
        )

    @Test
    fun adoptsAPqMigrationAsTheCurrentTransaction() {
        repository.setPqMigrationProposal(proposal)

        assertEquals(PqMigrationTransactionProposal(proposal), repository.transactionProposal.value)
    }

    @Test
    fun submitsThroughTheRegularPipelineAndReportsTheTransactionId() =
        runBlocking<Unit> {
            repository.setPqMigrationProposal(proposal)

            val submitted = repository.submit()

            assertIs<SubmitResult.Success>(submitted)
            assertEquals(listOf("abc"), submitted.txIds)
            coVerify(exactly = 1) { proposalDataSource.submitTransaction(proposal, usk, any()) }
            assertIs<SubmitProposalState.Result>(repository.submitState.value)
        }

    @Test
    fun clearDropsTheProposalAndTheSubmitState() =
        runBlocking<Unit> {
            repository.setPqMigrationProposal(proposal)
            repository.submit()

            repository.clear()

            assertNull(repository.transactionProposal.value)
            assertNull(repository.submitState.value)
        }

    @Test
    fun aCompletedPqMoveDismissesTheHomePromptForGood() =
        runBlocking<Unit> {
            repository.setPqMigrationProposal(proposal)

            repository.submit()

            io.mockk.verify(exactly = 1) { pqEntry.onMoveCompleted() }
        }

    @Test
    fun closingTheScreenWhileSubmittingClearsTheFlowOnlyWhenTheSubmitEnds() =
        runBlocking<Unit> {
            val gate = CompletableDeferred<Unit>()
            coEvery { proposalDataSource.submitTransaction(any(), any(), any()) } coAnswers {
                gate.await()
                result
            }
            repository.setPqMigrationProposal(proposal)
            val submit = async(Dispatchers.IO) { repository.submit() }
            while (repository.submitState.value != SubmitProposalState.Submitting) yield()

            repository.abandonSubmit()
            assertIs<PqMigrationTransactionProposal>(repository.transactionProposal.value)

            gate.complete(Unit)
            submit.await()
            assertNull(repository.transactionProposal.value)
            assertNull(repository.submitState.value)
        }

    @Test
    fun abandoningWithoutASubmitInFlightClearsRightAway() {
        repository.setPqMigrationProposal(proposal)

        repository.abandonSubmit()

        assertNull(repository.transactionProposal.value)
    }
}
