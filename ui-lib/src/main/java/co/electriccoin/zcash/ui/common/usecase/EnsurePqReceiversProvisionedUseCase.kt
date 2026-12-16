package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import co.electriccoin.zcash.spackle.Twig
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What [EnsurePqReceiversProvisionedUseCase] did. */
enum class PqProvisioning {
    /** The Zodl account's receivers and the key of the one at index 0 are stored on the synchronizer. */
    PROVISIONED,

    /** The move is not available for the account yet (NU8, a scanned wallet, the network); worth asking again. */
    NOT_ACTIVE,

    /** The wallet has no Zodl account: Keystone, Ledger and view-only accounts have no seed. */
    NO_SOFTWARE_ACCOUNT,

    /** The SDK refused for another reason, such as a seed the account was not derived from. */
    FAILED,
}

/**
 * Provisions the Zodl account's post-quantum receivers ([Synchronizer.provisionPqReceivers]) with the wallet's seed:
 * the receivers the move pays and the spending key of the one at index 0, which a wallet provisioned before the SDK
 * registered it still lacks; without it, proposals never select its PQ coins. Calls are serialized, and once a
 * synchronizer is provisioned later calls for it return [PqProvisioning.PROVISIONED] without asking the SDK.
 *
 * Only the software account is provisioned: hardware-wallet and view-only accounts have no seed and never spend PQ
 * funds. A single instance serves the whole app.
 */
class EnsurePqReceiversProvisionedUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val accountDataSource: AccountDataSource,
    private val zashiSpendingKeyDataSource: ZashiSpendingKeyDataSource,
) {
    private val mutex = Mutex()

    private val provisionedOn = MutableStateFlow<Synchronizer?>(null)

    /** Whether the current synchronizer is provisioned, so a screen that got no PQ address can ask again. */
    val provisioned: Flow<Boolean> =
        combine(synchronizerProvider.synchronizer, provisionedOn) { current, provisioned ->
            current != null && current === provisioned
        }.distinctUntilChanged()

    /** Provisions [synchronizer], the current one when null. */
    suspend operator fun invoke(synchronizer: Synchronizer? = null): PqProvisioning =
        mutex.withLock {
            val target = synchronizer ?: synchronizerProvider.getSynchronizer()
            val account = accountDataSource.getAllAccounts().filterIsInstance<ZodlAccount>().firstOrNull()
            when {
                provisionedOn.value === target -> PqProvisioning.PROVISIONED
                account == null -> PqProvisioning.NO_SOFTWARE_ACCOUNT
                else -> provision(target, account)
            }
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun provision(synchronizer: Synchronizer, account: ZodlAccount): PqProvisioning =
        try {
            zashiSpendingKeyDataSource.useZashiSeed { seed ->
                synchronizer.provisionPqReceivers(account.sdkAccount, seed)
            }
            provisionedOn.value = synchronizer
            PqProvisioning.PROVISIONED
        } catch (e: CancellationException) {
            throw e
        } catch (_: TransactionEncoderException.PqMigrationNotActiveException) {
            Twig.info { "PQ receivers not provisioned: the move is not available for the account" }
            PqProvisioning.NOT_ACTIVE
        } catch (e: Exception) {
            Twig.warn { "PQ receivers not provisioned: ${e::class.simpleName}" }
            PqProvisioning.FAILED
        }
}
