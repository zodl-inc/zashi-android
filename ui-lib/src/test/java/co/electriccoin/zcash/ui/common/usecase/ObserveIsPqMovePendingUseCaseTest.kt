package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.TransactionId
import cash.z.ecc.android.sdk.model.TransactionOverview
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.repository.MetadataRepository
import co.electriccoin.zcash.ui.common.repository.SendTransaction
import co.electriccoin.zcash.ui.common.repository.Transaction
import co.electriccoin.zcash.ui.common.repository.TransactionMetadata
import co.electriccoin.zcash.ui.common.repository.TransactionRepository
import co.electriccoin.zcash.ui.common.repository.TransactionSwapMetadata
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveIsPqMovePendingUseCaseTest {
    @Test
    fun aPendingSendToThePqAddressIsAPendingMove() =
        runTest {
            assertEquals(true, observe(listOf(pending(pqReceived = Zatoshi(5L)))))
        }

    @Test
    fun aPendingSwapToThePqAddressIsNoMove() =
        runTest {
            assertEquals(false, observe(listOf(pending(pqReceived = Zatoshi(5L))), swap = mockk()))
        }

    @Test
    fun aConfirmedMoveOrAPendingSendElsewhereIsNoPendingMoveAndNeedsNoMetadata() =
        runTest {
            val metadata = metadataRepository(swap = null)
            val transactions = listOf(confirmed(pqReceived = Zatoshi(5L)), pending(pqReceived = null))

            assertEquals(false, useCase(transactions, metadata).observe().first())
            verify(exactly = 0) { metadata.observeTransactionMetadata(any()) }
        }

    @Test
    fun noTransactionsYetMeansNoPendingMove() =
        runTest {
            assertEquals(false, observe(null))
        }

    private suspend fun observe(
        transactions: List<Transaction>?,
        swap: TransactionSwapMetadata? = null
    ) = useCase(transactions, metadataRepository(swap)).observe().first()

    private fun useCase(
        transactions: List<Transaction>?,
        metadata: MetadataRepository
    ) = ObserveIsPqMovePendingUseCase(
        transactionRepository =
            mockk<TransactionRepository> { every { this@mockk.transactions } returns flowOf(transactions) },
        metadataRepository = metadata,
    )

    private fun metadataRepository(swap: TransactionSwapMetadata?) =
        mockk<MetadataRepository> {
            every { observeTransactionMetadata(any()) } returns flowOf(TransactionMetadata(false, false, null, swap))
        }

    private fun overview(pqReceived: Zatoshi?) =
        mockk<TransactionOverview> { every { pqTransparentReceived } returns pqReceived }

    private fun pending(pqReceived: Zatoshi?) =
        SendTransaction.Pending(ID, Zatoshi(10L), null, 0, null, emptyList(), overview(pqReceived), null)

    private fun confirmed(pqReceived: Zatoshi?) =
        SendTransaction.Success(ID, Zatoshi(10L), null, 0, null, emptyList(), overview(pqReceived), null)
}

private const val TRANSACTION_ID_SIZE = 32

private val ID: TransactionId = TransactionId.new(ByteArray(TRANSACTION_ID_SIZE) { 1 })
