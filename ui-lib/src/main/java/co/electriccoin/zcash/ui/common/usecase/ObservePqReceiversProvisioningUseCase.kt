package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Provisions the Zodl account's post-quantum receivers ([EnsurePqReceiversProvisionedUseCase]) on every synchronizer,
 * the first time it is synced while PQ is available ([ObserveIsPqAvailableUseCase]), so a wallet provisioned before the
 * SDK registered the key of the receiver at index 0 can spend its PQ coins without the user opening a PQ screen.
 *
 * Only the software account is provisioned. While the move is not available yet it is tried again at the next synced
 * status; after any other failure it is not tried again on that synchronizer. Collects forever and is launched once
 * from the application class.
 */
class ObservePqReceiversProvisioningUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val isPqAvailable: ObserveIsPqAvailableUseCase,
    private val accountDataSource: AccountDataSource,
    private val ensurePqReceiversProvisioned: EnsurePqReceiversProvisionedUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend operator fun invoke() {
        var settledOn: Synchronizer? = null
        combine(
            synchronizerProvider.synchronizer.flatMapLatest { synchronizer ->
                synchronizer?.status?.map { status -> synchronizer to status } ?: flowOf(null)
            },
            isPqAvailable.observe(),
            accountDataSource.zashiAccount.map { it?.sdkAccount }.distinctUntilChanged(),
        ) { current, isAvailable, account ->
            current?.let { (synchronizer, status) ->
                synchronizer to (isAvailable && account != null && status == Synchronizer.Status.SYNCED)
            }
        }.collect { current ->
            if (current == null) {
                settledOn = null
            } else {
                val (synchronizer, isReady) = current
                if (isReady && settledOn !== synchronizer && ensurePqReceiversProvisioned(synchronizer).isSettled()) {
                    settledOn = synchronizer
                }
            }
        }
    }
}

/** Nothing changes by asking the same synchronizer again: it is provisioned, or it failed for good. */
private fun PqProvisioning.isSettled() = this == PqProvisioning.PROVISIONED || this == PqProvisioning.FAILED
