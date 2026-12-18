package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.model.AccountUuid
import co.electriccoin.zcash.spackle.Twig
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlin.time.Duration.Companion.seconds

/**
 * The PQ transparent address of the selected account, asked once per account rather than on every balance update.
 * Every answer names the account it was asked for, so a screen never shows one account's address for another. A
 * failure to issue the address counts as no address; cancellation is passed on.
 */
class ObservePqAddressUseCase(
    private val observeSelectedWalletAccount: ObserveSelectedWalletAccountUseCase,
    private val isPqAvailable: ObserveIsPqAvailableUseCase,
    private val pqMigrationEntry: PqMigrationEntry,
) {
    /** One request per selected account. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<AccountPqAddress> =
        selectedAccounts().mapLatest { AccountPqAddress(it.sdkAccount.accountUuid, request(it)) }

    /**
     * For the Receive row: asked only while PQ is available ([ObserveIsPqAvailableUseCase]) and only for a Zodl account,
     * the one kind that can hold PQ funds. Right after the app starts the wallet may not be able to issue the address
     * yet (the first answer is null or a failure), and the row must not wait for the user to reopen the screen. So the
     * address is asked again with a growing delay until it arrives, at most [PQ_ADDRESS_MAX_ATTEMPTS] times. Until then
     * the first emission is null, so the other rows show at once.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWithRetries(): Flow<AccountPqAddress> =
        combine(isPqAvailable.observe(), selectedAccounts(), ::Pair)
            .flatMapLatest { (isAvailable, account) ->
                if (isAvailable && account is ZodlAccount) {
                    withRetries(account)
                } else {
                    flowOf(AccountPqAddress(account.sdkAccount.accountUuid, null))
                }
            }

    private fun selectedAccounts(): Flow<WalletAccount> =
        observeSelectedWalletAccount.require().distinctUntilChangedBy { it.sdkAccount.accountUuid }

    private fun withRetries(account: WalletAccount): Flow<AccountPqAddress> =
        flow {
            val accountUuid = account.sdkAccount.accountUuid
            var retryDelaySeconds = PQ_ADDRESS_FIRST_RETRY_DELAY_SECONDS
            for (attempt in 1..PQ_ADDRESS_MAX_ATTEMPTS) {
                val address = request(account)
                if (address != null) {
                    emit(AccountPqAddress(accountUuid, address))
                    return@flow
                }
                if (attempt == 1) emit(AccountPqAddress(accountUuid, null))
                if (attempt < PQ_ADDRESS_MAX_ATTEMPTS) {
                    delay(retryDelaySeconds.seconds)
                    retryDelaySeconds = (retryDelaySeconds * 2).coerceAtMost(PQ_ADDRESS_MAX_RETRY_DELAY_SECONDS)
                }
            }
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun request(account: WalletAccount): String? =
        try {
            pqMigrationEntry.getPqAddress(account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Twig.debug { "PQ address not available yet: ${e::class.simpleName}" }
            null
        }
}

/** The PQ address of the account [accountUuid], or null while it has none. */
data class AccountPqAddress(
    val accountUuid: AccountUuid,
    val address: String?,
) {
    /** [address] when it belongs to [account], else null. */
    fun addressOf(account: WalletAccount): String? = address.takeIf { accountUuid == account.sdkAccount.accountUuid }
}

private const val PQ_ADDRESS_MAX_ATTEMPTS = 8
private const val PQ_ADDRESS_FIRST_RETRY_DELAY_SECONDS = 1L
private const val PQ_ADDRESS_MAX_RETRY_DELAY_SECONDS = 15L
