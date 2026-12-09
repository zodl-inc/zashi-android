package co.electriccoin.zcash.ui.common.usecase

import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.provider.PersistableWalletProvider
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.provider.rawWalletBalances
import co.electriccoin.zcash.ui.common.provider.retainWhileWalletExists
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Observes what the selected account can spend right now, per pool. Unlike [GetBalancePoolsUseCase] (the displayed
 * totals, which include pending and locked value) this only counts `available` value, so a move can never ask for
 * funds that are not spendable yet. The transparent amount is the account's unshielded balance.
 */
class GetSpendableBalancePoolsUseCase(
    private val synchronizerProvider: SynchronizerProvider,
    private val accountDataSource: AccountDataSource,
    private val persistableWalletProvider: PersistableWalletProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<BalancePools?> =
        accountDataSource.selectedAccount
            .flatMapLatest { account ->
                if (account == null) {
                    flowOf(null)
                } else {
                    synchronizerProvider
                        .rawWalletBalances()
                        .map { balances ->
                            balances?.get(account.sdkAccount.accountUuid)?.let { balance ->
                                val orchard = balance.orchard.available
                                val sapling = balance.sapling.available
                                val ironwood = balance.ironwood.available
                                val transparent = balance.unshielded
                                BalancePools(
                                    total = orchard + sapling + transparent + ironwood,
                                    orchard = orchard,
                                    sapling = sapling,
                                    transparent = transparent,
                                    ironwood = ironwood,
                                )
                            }
                        }.retainWhileWalletExists(persistableWalletProvider)
                }
            }
}
