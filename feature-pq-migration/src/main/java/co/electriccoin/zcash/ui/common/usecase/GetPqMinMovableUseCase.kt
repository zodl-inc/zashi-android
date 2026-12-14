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

/** The threshold last computed from a known chain tip, and the network it belongs to. */
private data class KnownMinMovable(
    val network: ZcashNetwork,
    val amount: Zatoshi
)

/**
 * The smallest balance worth moving to PQ transparent, from the SDK's height-based ZIP 317 fees at the block after the
 * chain tip (see [pqMinMovable]). While no height is known (a cold start, or a synchronizer rebuild such as a server
 * switch) it keeps the threshold last computed from a tip of the same network, so rows and minimums do not jump to the
 * fallback and back. Only when no tip was ever seen it uses the first block of Sapling, which gives the higher fee from
 * before ZIP 2009, so Review is held disabled rather than enabled and then taken away.
 */
class GetPqMinMovableUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val pqCoinSpendFee: suspend (ZcashNetwork, BlockHeight) -> Zatoshi = Zip317::pqCoinSpendFee,
    private val minimumFee: suspend (ZcashNetwork, BlockHeight) -> Zatoshi = Zip317::minimumFee,
) {
    @Volatile
    private var lastKnown: KnownMinMovable? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<Zatoshi> =
        synchronizerProvider.synchronizer
            .flatMapLatest { synchronizer ->
                if (synchronizer == null) {
                    flowOf(lastKnown?.amount ?: Zatoshi(UNKNOWN_NETWORK_MIN_MOVABLE_ZATOSHI))
                } else {
                    synchronizer.networkHeight.map { tip -> minMovableAt(synchronizer.network, tip) }
                }
            }.distinctUntilChanged()

    suspend fun get(): Zatoshi = observe().first()

    private suspend fun minMovableAt(
        network: ZcashNetwork,
        tip: BlockHeight?
    ): Zatoshi =
        if (tip == null) {
            lastKnown?.takeIf { it.network == network }?.amount
                ?: feesAt(network, network.saplingActivationHeight)
        } else {
            feesAt(network, BlockHeight.new(tip.value + 1)).also { lastKnown = KnownMinMovable(network, it) }
        }

    private suspend fun feesAt(
        network: ZcashNetwork,
        target: BlockHeight
    ) = pqMinMovable(pqCoinSpendFee(network, target), minimumFee(network, target))
}
