package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.model.ZcashNetwork
import cash.z.ecc.android.sdk.model.Zip317
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.pqMinMovable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Before the network is known: [pqMinMovable] of the fees from before ZIP 2009, a PQ coin spend of 265,000 zatoshi
 * (53 logical actions at 5,000) plus a move of 10,000. It equals what the SDK fees give at the first block of Sapling.
 */
private const val UNKNOWN_NETWORK_MIN_MOVABLE_ZATOSHI = 275_000L

/**
 * The smallest balance worth moving to PQ transparent, from the SDK's height-based ZIP 317 fees at the block after the
 * chain tip (see [pqMinMovable]). While no height is known it uses the first block of Sapling, which gives the higher
 * fee from before ZIP 2009, so Review is held disabled rather than enabled and then taken away.
 */
class GetPqMinMovableUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val pqCoinSpendFee: suspend (ZcashNetwork, BlockHeight) -> Zatoshi = Zip317::pqCoinSpendFee,
    private val minimumFee: suspend (ZcashNetwork, BlockHeight) -> Zatoshi = Zip317::minimumFee,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<Zatoshi> =
        synchronizerProvider.synchronizer
            .flatMapLatest { synchronizer ->
                if (synchronizer == null) {
                    flowOf(null)
                } else {
                    synchronizer.networkHeight.map { tip -> minMovableAt(synchronizer.network, tip) }
                }
            }.map { it ?: Zatoshi(UNKNOWN_NETWORK_MIN_MOVABLE_ZATOSHI) }
            .distinctUntilChanged()

    suspend fun get(): Zatoshi = observe().first()

    private suspend fun minMovableAt(
        network: ZcashNetwork,
        tip: BlockHeight?
    ): Zatoshi {
        val target = tip?.let { BlockHeight.new(it.value + 1) } ?: network.saplingActivationHeight
        return pqMinMovable(pqCoinSpendFee(network, target), minimumFee(network, target))
    }
}
