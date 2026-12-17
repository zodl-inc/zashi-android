package co.electriccoin.zcash.ui.common.datasource

import cash.z.ecc.android.bip39.Mnemonics
import cash.z.ecc.android.bip39.toSeed
import cash.z.ecc.android.sdk.model.FirstClassByteArray
import cash.z.ecc.android.sdk.model.UnifiedSpendingKey
import cash.z.ecc.android.sdk.tool.DerivationTool
import co.electriccoin.zcash.ui.common.provider.PersistableWalletProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ZashiSpendingKeyDataSource {
    suspend fun getZashiSpendingKey(): UnifiedSpendingKey

    /**
     * The BIP 39 seed of the wallet's seed phrase, which the Zodl account was derived from. It is secret: never log
     * it, and never call its `toString`, which prints every byte as hex.
     */
    suspend fun getZashiSeed(): FirstClassByteArray
}

class ZashiSpendingKeyDataSourceImpl(
    private val persistableWalletProvider: PersistableWalletProvider,
    private val accountDataSource: AccountDataSource,
) : ZashiSpendingKeyDataSource {
    override suspend fun getZashiSpendingKey(): UnifiedSpendingKey =
        withContext(Dispatchers.IO) {
            val persistableWallet = persistableWalletProvider.requirePersistableWallet()

            val bip39Seed = Mnemonics.MnemonicCode(persistableWallet.seedPhrase.joinToString()).toSeed()
            DerivationTool.getInstance().deriveUnifiedSpendingKey(
                seed = bip39Seed,
                network = persistableWallet.network,
                accountIndex = accountDataSource.getZashiAccount().hdAccountIndex,
            )
        }

    override suspend fun getZashiSeed(): FirstClassByteArray =
        withContext(Dispatchers.IO) {
            val persistableWallet = persistableWalletProvider.requirePersistableWallet()
            FirstClassByteArray(Mnemonics.MnemonicCode(persistableWallet.seedPhrase.joinToString()).toSeed())
        }
}
