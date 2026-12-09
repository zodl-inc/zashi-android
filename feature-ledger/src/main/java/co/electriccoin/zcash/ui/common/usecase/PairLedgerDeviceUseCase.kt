package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.ledger.LedgerAccountPairing
import cash.z.ecc.android.sdk.ledger.LedgerBluetoothDevice
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.Zip32AccountIndex
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.LedgerDeviceDataSource
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.provider.LedgerAccountBindingProvider
import co.electriccoin.zcash.ui.common.repository.LedgerPairingRepository
import co.electriccoin.zcash.ui.common.repository.LedgerRepairTargetRepository

/**
 * Pairs the ZIP 32 account the user chose on the device in two exports, and stashes the result for
 * the birthday screens that follow.
 *
 * The Ledger shows the viewing key on its "Share" prompt, and the app only receives the key once the
 * user approves, so a key the app shows after one export can no longer be compared with the device.
 * [export] therefore only asks the device for the key, with no side effect; the app shows that key,
 * and [invoke] asks the device for it a second time, while the user compares the two screens. Only a
 * second export with the same viewing key, byte for byte, the same device identity and the same
 * account goes on; any other answer is [PairLedgerDeviceResult.Mismatch], and nothing is stashed or
 * stored. A failure of the second export propagates, again with nothing stashed or stored.
 *
 * Once the two exports agree, the pairing is stashed, unless the wallet already holds an account
 * for that viewing key: that account is returned instead, and the caller then shows the "Account
 * Already Added" sheet rather than importing a duplicate. An account the wallet holds without a
 * Ledger binding gets the new pairing's binding stored instead, so it can be signed for again.
 *
 * When the flow pairs an account again ([LedgerRepairTargetRepository] holds its UUID), the pairing
 * is stored with that account whatever binding it had, since the one it had may be unusable, and a
 * Ledger that exports any other viewing key is the wrong Ledger. The wallet holds one Ledger account
 * at most, so a viewing key no Ledger account has while another one exists is the wrong Ledger too;
 * nothing is stashed for import either way.
 */
class PairLedgerDeviceUseCase(
    private val ledgerDeviceDataSource: LedgerDeviceDataSource,
    private val ledgerPairingRepository: LedgerPairingRepository,
    private val ledgerRepairTargetRepository: LedgerRepairTargetRepository,
    private val accountDataSource: AccountDataSource,
    private val ledgerAccountBindingProvider: LedgerAccountBindingProvider,
) {
    /**
     * The first export: the device shows the key and the user approves sharing it. Nothing is
     * stashed or stored; the caller holds the result in memory and shows its key.
     */
    suspend fun export(
        device: LedgerBluetoothDevice,
        zip32AccountIndex: Zip32AccountIndex,
    ): LedgerAccountPairing = ledgerDeviceDataSource.pair(device, zip32AccountIndex)

    /**
     * The second export, for the same device and account as [first], which [export] returned.
     */
    suspend operator fun invoke(
        device: LedgerBluetoothDevice,
        zip32AccountIndex: Zip32AccountIndex,
        first: LedgerAccountPairing,
    ): PairLedgerDeviceResult {
        val pairing = ledgerDeviceDataSource.pair(device, zip32AccountIndex)
        if (!pairing.isSameExportAs(first)) {
            return PairLedgerDeviceResult.Mismatch
        }
        val ledgerAccounts = accountDataSource.getAllAccounts().filterIsInstance<LedgerAccount>()
        val existing = ledgerAccounts.firstOrNull { account -> account.sdkAccount.ufvk == pairing.ufvk.encoding }
        val target = ledgerRepairTargetRepository.get()
        return when {
            target != null -> {
                repair(target, existing, pairing)
            }

            existing == null && ledgerAccounts.isNotEmpty() -> {
                ledgerPairingRepository.clear()
                PairLedgerDeviceResult.WrongLedger
            }

            existing == null -> {
                ledgerPairingRepository.set(pairing)
                PairLedgerDeviceResult.Paired
            }

            existing.isBound -> {
                ledgerPairingRepository.clear()
                PairLedgerDeviceResult.AlreadyAdded(existing)
            }

            else -> {
                rebind(existing, pairing)
            }
        }
    }

    private suspend fun repair(
        target: AccountUuid,
        existing: LedgerAccount?,
        pairing: LedgerAccountPairing,
    ): PairLedgerDeviceResult =
        if (existing != null && existing.sdkAccount.accountUuid == target) {
            ledgerRepairTargetRepository.clear()
            rebind(existing, pairing)
        } else {
            ledgerPairingRepository.clear()
            PairLedgerDeviceResult.WrongLedger
        }

    private suspend fun rebind(
        existing: LedgerAccount,
        pairing: LedgerAccountPairing,
    ): PairLedgerDeviceResult {
        ledgerPairingRepository.clear()
        ledgerAccountBindingProvider.save(
            accountUuid = existing.sdkAccount.accountUuid,
            deviceIdentityEncoding = pairing.binding.deviceIdentity.encoding,
            zip32AccountIndex = pairing.binding.zip32AccountIndex.index,
        )
        return PairLedgerDeviceResult.Rebound(existing)
    }
}

/**
 * The same viewing key, byte for byte, from the same device identity for the same account.
 */
private fun LedgerAccountPairing.isSameExportAs(other: LedgerAccountPairing): Boolean =
    ufvk.encoding == other.ufvk.encoding &&
        binding.deviceIdentity.encoding == other.binding.deviceIdentity.encoding &&
        binding.zip32AccountIndex == other.binding.zip32AccountIndex

sealed interface PairLedgerDeviceResult {
    /**
     * The two exports agreed and the pairing is stashed for import.
     */
    data object Paired : PairLedgerDeviceResult

    data class AlreadyAdded(
        val account: WalletAccount
    ) : PairLedgerDeviceResult

    /**
     * The pairing's binding is now stored with an account the wallet already held: one without a
     * Ledger binding, or the account being paired again.
     */
    data class Rebound(
        val account: WalletAccount
    ) : PairLedgerDeviceResult

    /**
     * The Ledger exported a viewing key other than the account being paired again, or a second
     * Ledger's while the wallet already holds one. Nothing was stored or stashed.
     */
    data object WrongLedger : PairLedgerDeviceResult

    /**
     * The second export answered with another viewing key, device identity or account than the
     * first. Nothing was stashed or stored.
     */
    data object Mismatch : PairLedgerDeviceResult
}
