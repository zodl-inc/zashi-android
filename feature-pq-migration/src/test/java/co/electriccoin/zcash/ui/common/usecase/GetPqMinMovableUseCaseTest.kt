package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.model.ZcashNetwork
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetPqMinMovableUseCaseTest {
    private val network = ZcashNetwork.Testnet

    private fun synchronizerOf(tip: BlockHeight?) =
        mockk<Synchronizer> {
            every { network } returns this@GetPqMinMovableUseCaseTest.network
            every { networkHeight } returns MutableStateFlow(tip)
        }

    private fun useCase(
        synchronizer: Synchronizer?,
        heights: MutableList<BlockHeight> = mutableListOf()
    ) = GetPqMinMovableUseCase(
        synchronizerProvider =
            mockk<SynchronizerProvider> { every { this@mockk.synchronizer } returns MutableStateFlow(synchronizer) },
        pqCoinSpendFee = { _, height ->
            heights += height
            Zatoshi(PQ_SPEND_ACTIONS * marginalFeeAt(height))
        },
        minimumFee = { _, height -> Zatoshi(GRACE_ACTIONS * marginalFeeAt(height)) },
    )

    /** The height-based marginal fee: 1,000 per action from the reduction height on, else 5,000. */
    private fun marginalFeeAt(height: BlockHeight) = if (height.value >= REDUCTION_HEIGHT) 1_000L else 5_000L

    @Test
    fun theThresholdIsThePqSpendFeePlusTheMoveFeeAtTheNextBlock() =
        runTest {
            val heights = mutableListOf<BlockHeight>()

            val min = useCase(synchronizerOf(BlockHeight.new(REDUCTION_HEIGHT + 10)), heights).get()

            assertEquals(Zatoshi(55_000L), min)
            assertEquals(BlockHeight.new(REDUCTION_HEIGHT + 11), heights.first())
        }

    @Test
    fun beforeTheFeeReductionTheThresholdIsFiveTimesHigher() =
        runTest {
            val min = useCase(synchronizerOf(BlockHeight.new(REDUCTION_HEIGHT - 100))).get()

            assertEquals(Zatoshi(275_000L), min)
        }

    @Test
    fun withoutAHeightItUsesTheFirstBlockOfSapling() =
        runTest {
            val heights = mutableListOf<BlockHeight>()

            useCase(synchronizerOf(tip = null), heights).observe().first()

            assertEquals(network.saplingActivationHeight, heights.first())
        }

    @Test
    fun withoutASynchronizerItUsesThePreZip2009Fees() =
        runTest {
            assertEquals(Zatoshi(275_000L), useCase(synchronizer = null).observe().first())
        }
}

private const val REDUCTION_HEIGHT = 4_465_026L

/** The logical actions the SDK charges for spending one PQ coin, as `Zip317.pqCoinSpendFee` reports them. */
private const val PQ_SPEND_ACTIONS = 53L

private const val GRACE_ACTIONS = 2L
