package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.BlockHeight
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MIGRATION_ENABLED
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MOCK_ENABLED
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Whether the PQ migration entry points may show: the build allows it ([PQ_MIGRATION_ENABLED]), the network is not
 * mainnet and NU8 is active.
 *
 * Mainnet never has PQ (iOS parity, "No NU8 on mainnet"), whatever activation height the linked librustzcash reports
 * for it, because the SDK refuses the move there. Elsewhere PQ waits for the chain tip to reach
 * [cash.z.ecc.android.sdk.model.ZcashNetwork.nu8ActivationHeight] (4,726,000 on testnet). While the PQ mock is on
 * ([PQ_MOCK_ENABLED], off unless turned on for debug tooling) PQ counts as active off mainnet without waiting for NU8,
 * so testers see the whole flow. The network is the synchronizer's, so this stays false until it exists.
 */
class ObserveIsPqAvailableUseCase(
    private val synchronizerProvider: SynchronizerProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<Boolean> =
        if (PQ_MIGRATION_ENABLED) {
            synchronizerProvider.synchronizer
                .flatMapLatest { synchronizer ->
                    when {
                        synchronizer == null || synchronizer.network.isMainnet() -> {
                            flowOf(false)
                        }

                        PQ_MOCK_ENABLED -> {
                            flowOf(true)
                        }

                        else -> {
                            synchronizer.networkHeight.map { tip ->
                                isNu8Reached(synchronizer.network.nu8ActivationHeight, tip)
                            }
                        }
                    }
                }.distinctUntilChanged()
        } else {
            flowOf(false)
        }
}

/** True once the chain tip is at or past the NU8 activation height; false while either is unknown. */
fun isNu8Reached(
    activationHeight: BlockHeight?,
    tip: BlockHeight?
) = activationHeight != null && tip != null && tip.value >= activationHeight.value
