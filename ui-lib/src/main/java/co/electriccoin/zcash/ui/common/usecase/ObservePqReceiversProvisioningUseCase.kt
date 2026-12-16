package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.Account
import co.electriccoin.zcash.spackle.Twig
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Provisions the Zodl account's post-quantum receivers ([Synchronizer.provisionPqReceivers]) once per synchronizer,
 * the first time it is synced while PQ is available ([ObserveIsPqAvailableUseCase]). That stores the receivers the
 * move pays and registers the spending key of the one at index 0, which a wallet provisioned before the SDK did so
 * still lacks: without it, proposals never select its PQ coins. The call derives nothing when both are there.
 *
 * Only the software account is provisioned: Keystone, Ledger and view-only accounts have no seed and never spend PQ
 * funds. A failure is logged and retried at the next synced status. Collects forever and is launched once from the
 * application class.
 */
class ObservePqReceiversProvisioningUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val isPqAvailable: ObserveIsPqAvailableUseCase,
    private val accountDataSource: AccountDataSource,
    private val zashiSpendingKeyDataSource: ZashiSpendingKeyDataSource,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend operator fun invoke() {
        var provisionedOn: Synchronizer? = null
        combine(
            synchronizerProvider.synchronizer.flatMapLatest { synchronizer ->
                synchronizer?.status?.map { status -> synchronizer to status } ?: emptyFlow()
            },
            isPqAvailable.observe(),
            accountDataSource.zashiAccount.map { it?.sdkAccount }.distinctUntilChanged(),
        ) { (synchronizer, status), isAvailable, account ->
            synchronizer to account?.takeIf { isAvailable && status == Synchronizer.Status.SYNCED }
        }.collect { (synchronizer, account) ->
            if (account != null && provisionedOn !== synchronizer && provision(synchronizer, account)) {
                provisionedOn = synchronizer
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun provision(synchronizer: Synchronizer, account: Account): Boolean =
        try {
            synchronizer.provisionPqReceivers(account, zashiSpendingKeyDataSource.getZashiSeed())
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: TransactionEncoderException.PqMigrationNotActiveException) {
            Twig.info { "PQ receivers not provisioned: the move is not available for the account" }
            false
        } catch (e: Exception) {
            Twig.warn { "PQ receivers not provisioned: ${e::class.simpleName}" }
            false
        }
}
