package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.ZcashNetwork
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MIGRATION_ENABLED
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MOCK_ENABLED
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveIsPqAvailableUseCaseTest {
    private val activation = BlockHeight.new(3_600_000L)

    @Test
    fun nu8IsNotReachedWhileTheActivationHeightIsNotScheduled() {
        assertEquals(false, isNu8Reached(activationHeight = null, tip = BlockHeight.new(9_999_999L)))
    }

    @Test
    fun nu8IsNotReachedWhileTheChainTipIsUnknown() {
        assertEquals(false, isNu8Reached(activationHeight = activation, tip = null))
    }

    @Test
    fun nu8IsReachedFromTheActivationHeightOn() {
        assertEquals(false, isNu8Reached(activation, BlockHeight.new(3_599_999L)))
        assertEquals(true, isNu8Reached(activation, activation))
        assertEquals(true, isNu8Reached(activation, BlockHeight.new(3_600_001L)))
    }

    @Test
    fun aMainnetSynchronizerNeverHasPq() =
        runTest {
            assertEquals(false, useCaseOn(ZcashNetwork.Mainnet).observe().first())
        }

    @Test
    fun aMainnetSynchronizerHasNoPqWithoutReadingTheChainTip() =
        runTest {
            assumeTrue(PQ_MIGRATION_ENABLED)
            val synchronizer = mockk<Synchronizer> { every { network } returns ZcashNetwork.Mainnet }
            val provider =
                mockk<SynchronizerProvider> { every { this@mockk.synchronizer } returns MutableStateFlow(synchronizer) }

            assertEquals(false, ObserveIsPqAvailableUseCase(provider).observe().first())
            verify(exactly = 0) { synchronizer.networkHeight }
        }

    @Test
    fun aTestnetSynchronizerWithoutAChainTipHasPqOnlyWhileTheMockIsOn() =
        runTest {
            assumeTrue(PQ_MIGRATION_ENABLED)
            assertEquals(PQ_MOCK_ENABLED, useCaseOn(ZcashNetwork.Testnet).observe().first())
        }

    @Test
    fun noSynchronizerMeansNoPq() =
        runTest {
            assertEquals(false, useCaseOn(null).observe().first())
        }

    /** A use case whose synchronizer runs on [network]; null means no synchronizer exists yet. */
    private fun useCaseOn(network: ZcashNetwork?): ObserveIsPqAvailableUseCase {
        val synchronizer =
            network?.let {
                mockk<Synchronizer> {
                    every { this@mockk.network } returns it
                    every { networkHeight } returns MutableStateFlow(null)
                }
            }
        val provider =
            mockk<SynchronizerProvider> { every { this@mockk.synchronizer } returns MutableStateFlow(synchronizer) }
        return ObserveIsPqAvailableUseCase(provider)
    }
}
