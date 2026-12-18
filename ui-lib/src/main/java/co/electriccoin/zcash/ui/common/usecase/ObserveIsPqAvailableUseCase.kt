package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.BlockHeight
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MIGRATION_ENABLED
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Whether the PQ migration entry points may show: the build allows it ([PQ_MIGRATION_ENABLED]) and NU8 is active.
 *
 * On every network PQ waits for the chain to reach [cash.z.ecc.android.sdk.model.ZcashNetwork.nu8ActivationHeight]
 * (3,685,000 on mainnet, 4,726,000 on testnet); the SDK no longer gates mainnet (SDK #234). The height used is the
 * higher of the wallet's own fully scanned height, which the SDK reads from the wallet database when it starts, and
 * the network tip the server reports. So the entry points do not vanish while the server is unreachable (offline, a
 * server or Tor switch) once the wallet has scanned past NU8. This stays false until the synchronizer exists, and while
 * neither height is known.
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
                        synchronizer == null -> {
                            flowOf(false)
                        }

                        else -> {
                            combine(synchronizer.fullyScannedHeight, synchronizer.networkHeight) { scanned, network ->
                                isNu8Reached(
                                    synchronizer.network.nu8ActivationHeight,
                                    listOfNotNull(scanned, network).maxByOrNull { it.value }
                                )
                            }
                        }
                    }
                }.distinctUntilChanged()
        } else {
            flowOf(false)
        }
}

/** True once [tip] is at or past the NU8 activation height; false while either is unknown. */
fun isNu8Reached(
    activationHeight: BlockHeight?,
    tip: BlockHeight?
) = activationHeight != null && tip != null && tip.value >= activationHeight.value
