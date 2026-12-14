package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.BlockHeight
import cash.z.ecc.android.sdk.model.ZcashNetwork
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
 * Whether the PQ migration entry points may show: the build allows it ([PQ_MIGRATION_ENABLED]) and NU8 is active.
 *
 * The SDK reads [cash.z.ecc.android.sdk.model.ZcashNetwork.nu8ActivationHeight] from the linked librustzcash: testnet
 * has NU8 at 4,726,000, mainnet has no height yet, so there this stays false until NU8 is scheduled and the chain tip
 * reaches it. While the PQ mock is on ([PQ_MOCK_ENABLED], debug builds) PQ counts as active without waiting for NU8,
 * so testers see the whole flow, but only off mainnet ([isPqMockAvailable]): mainnet has no NU8, so a mainnet debug
 * build shows no PQ entry point either. The network is the synchronizer's, so this stays false until it exists.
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

                        PQ_MOCK_ENABLED -> {
                            flowOf(isPqMockAvailable(synchronizer.network))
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

/**
 * Whether the PQ mock may count PQ as active on [network]: everywhere but mainnet, which has no NU8 (iOS parity, "No
 * NU8 on mainnet").
 */
fun isPqMockAvailable(network: ZcashNetwork) = !network.isMainnet()
