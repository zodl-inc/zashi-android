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
 * Whether the PQ migration entry points may show: the build allows it ([PQ_MIGRATION_ENABLED]) and NU8 is active.
 *
 * RUST-PQ(nu8-height): [cash.z.ecc.android.sdk.model.ZcashNetwork.nu8ActivationHeight] is null until ZIP 280 fixes
 * the NU8 height, so on a real network this stays false until the SDK sets it and the chain tip reaches it. While
 * the PQ mock is on ([PQ_MOCK_ENABLED], debug builds) PQ counts as active, so testers see the whole flow.
 */
class ObserveIsPqAvailableUseCase(
    private val synchronizerProvider: SynchronizerProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<Boolean> =
        when {
            !PQ_MIGRATION_ENABLED -> {
                flowOf(false)
            }

            PQ_MOCK_ENABLED -> {
                flowOf(true)
            }

            else -> {
                synchronizerProvider.synchronizer
                    .flatMapLatest { synchronizer ->
                        synchronizer
                            ?.networkHeight
                            ?.map { tip -> isNu8Reached(synchronizer.network.nu8ActivationHeight, tip) }
                            ?: flowOf(false)
                    }.distinctUntilChanged()
            }
        }
}

/** True once the chain tip is at or past the NU8 activation height; false while either is unknown. */
fun isNu8Reached(
    activationHeight: BlockHeight?,
    tip: BlockHeight?
) = activationHeight != null && tip != null && tip.value >= activationHeight.value
