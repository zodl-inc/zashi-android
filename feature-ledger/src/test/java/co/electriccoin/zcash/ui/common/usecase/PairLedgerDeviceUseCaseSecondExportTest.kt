package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.exception.LedgerException
import cash.z.ecc.android.sdk.ledger.LedgerAccountBinding
import cash.z.ecc.android.sdk.ledger.LedgerAccountPairing
import cash.z.ecc.android.sdk.ledger.LedgerBluetoothDevice
import cash.z.ecc.android.sdk.ledger.LedgerDeviceIdentity
import cash.z.ecc.android.sdk.ledger.LedgerDeviceModel
import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.UnifiedFullViewingKey
import cash.z.ecc.android.sdk.model.Zip32AccountIndex
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.LedgerDeviceDataSource
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.provider.LedgerAccountBindingProvider
import co.electriccoin.zcash.ui.common.repository.LedgerPairingRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.LedgerRepairTargetRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Pairing exports the account twice: the app shows the first export's viewing key while the device
 * shows it on its second prompt. Only a second export with the same key, byte for byte, the same
 * device identity and the same account stashes the pairing for import or stores a binding. The
 * first export alone, a second export that differs and a second export that fails leave nothing
 * stashed or stored.
 */
class PairLedgerDeviceUseCaseSecondExportTest {
    private val bindingProvider = mockk<LedgerAccountBindingProvider>(relaxed = true)

    private val repository = LedgerPairingRepositoryImpl()

    private val account = Zip32AccountIndex.new(0)

    private val device =
        LedgerBluetoothDevice(
            model = LedgerDeviceModel.NANO_X,
            name = "Ledger Device",
            identifier = "AA:BB",
            rssi = -40,
        )

    @Test
    fun theFirstExportAloneStashesAndStoresNothing() =
        runTest {
            val first = pairing(UFVK)
            val unbound = ledgerAccount(UFVK)

            val exported = useCase(listOf(first), existing = listOf(unbound)).export(device, account)

            assertSame(first, exported)
            assertNull(repository.get())
            coVerify(exactly = 0) { bindingProvider.save(any(), any(), any()) }
        }

    @Test
    fun aMatchingSecondExportStashesThePairingForImport() =
        runTest {
            val first = pairing(UFVK)
            val second = pairing(UFVK)
            val dataSource = dataSource(listOf(first, second))
            val useCase = useCase(dataSource)

            val result = useCase(device, account, useCase.export(device, account))

            assertEquals(PairLedgerDeviceResult.Paired, result)
            assertSame(second, repository.get())
            coVerify(exactly = 2) { dataSource.pair(device, account) }
        }

    @Test
    fun aMatchingSecondExportRebindsAnAccountWithoutABinding() =
        runTest {
            val unbound = ledgerAccount(UFVK)
            val useCase = useCase(listOf(pairing(UFVK), pairing(UFVK)), existing = listOf(unbound))

            val result = useCase(device, account, useCase.export(device, account))

            assertEquals(PairLedgerDeviceResult.Rebound(unbound), result)
            val accountUuid = unbound.sdkAccount.accountUuid
            coVerify(exactly = 1) { bindingProvider.save(accountUuid, IDENTITY, 0L) }
        }

    @Test
    fun anotherViewingKeyTheSecondTimeIsAMismatchAndAddsNothing() =
        runTest {
            listOf(
                UFVK.dropLast(1) + "x",
                UFVK + "x",
                UFVK.dropLast(1),
                UFVK.uppercase(),
            ).forEach { other ->
                val unbound = ledgerAccount(other)
                val useCase = useCase(listOf(pairing(UFVK), pairing(other)), existing = listOf(unbound))

                val result = useCase(device, account, useCase.export(device, account))

                assertEquals(PairLedgerDeviceResult.Mismatch, result, other)
                assertNull(repository.get(), other)
            }
            coVerify(exactly = 0) { bindingProvider.save(any(), any(), any()) }
        }

    @Test
    fun anotherDeviceIdentityTheSecondTimeIsAMismatchAndAddsNothing() =
        runTest {
            val useCase = useCase(listOf(pairing(UFVK), pairing(UFVK, identity = "tpk0-other")))

            val result = useCase(device, account, useCase.export(device, account))

            assertEquals(PairLedgerDeviceResult.Mismatch, result)
            assertNull(repository.get())
            coVerify(exactly = 0) { bindingProvider.save(any(), any(), any()) }
        }

    @Test
    fun anotherAccountTheSecondTimeIsAMismatchAndAddsNothing() =
        runTest {
            val useCase = useCase(listOf(pairing(UFVK), pairing(UFVK, zip32AccountIndex = 1L)))

            val result = useCase(device, account, useCase.export(device, account))

            assertEquals(PairLedgerDeviceResult.Mismatch, result)
            assertNull(repository.get())
        }

    @Test
    fun aRejectedSecondExportPropagatesAndAddsNothing() =
        runTest {
            assertSecondExportFailureAddsNothing(mockk<LedgerException.UserRejected>(relaxed = true))
        }

    @Test
    fun aDisconnectDuringTheSecondExportPropagatesAndAddsNothing() =
        runTest {
            assertSecondExportFailureAddsNothing(mockk<LedgerException.Disconnected>(relaxed = true))
        }

    private suspend fun assertSecondExportFailureAddsNothing(failure: LedgerException) {
        val first = pairing(UFVK)
        val dataSource =
            mockk<LedgerDeviceDataSource> {
                coEvery { pair(any(), any()) } returns first andThenThrows failure
            }
        val useCase = useCase(dataSource, existing = listOf(ledgerAccount(UFVK)))
        val exported = useCase.export(device, account)

        val thrown = assertFailsWith<LedgerException> { useCase(device, account, exported) }

        assertSame(failure, thrown)
        assertNull(repository.get())
        coVerify(exactly = 0) { bindingProvider.save(any(), any(), any()) }
    }

    private fun useCase(
        exports: List<LedgerAccountPairing>,
        existing: List<WalletAccount> = emptyList(),
    ) = useCase(dataSource(exports), existing)

    private fun useCase(
        dataSource: LedgerDeviceDataSource,
        existing: List<WalletAccount> = emptyList(),
    ) = PairLedgerDeviceUseCase(
        ledgerDeviceDataSource = dataSource,
        ledgerPairingRepository = repository,
        ledgerRepairTargetRepository = LedgerRepairTargetRepositoryImpl(),
        accountDataSource =
            mockk<AccountDataSource> {
                coEvery { getAllAccounts() } returns existing
            },
        ledgerAccountBindingProvider = bindingProvider,
    )

    private fun dataSource(exports: List<LedgerAccountPairing>) =
        mockk<LedgerDeviceDataSource> {
            coEvery { pair(any(), any()) } returnsMany exports
        }

    /**
     * A fresh instance per export, as the SDK returns one, so equality is by content.
     */
    private fun pairing(
        ufvk: String,
        identity: String = IDENTITY,
        zip32AccountIndex: Long = 0L,
    ) = mockk<LedgerAccountPairing> {
        every { this@mockk.ufvk } returns UnifiedFullViewingKey(ufvk)
        every { binding } returns
            LedgerAccountBinding(
                deviceIdentity = mockk<LedgerDeviceIdentity> { every { encoding } returns identity },
                zip32AccountIndex = Zip32AccountIndex.new(zip32AccountIndex),
            )
    }

    private fun ledgerAccount(ufvk: String) =
        LedgerAccount(
            sdkAccount =
                mockk<Account> {
                    every { accountUuid } returns AccountUuid.new(ByteArray(16) { (it + ufvk.hashCode()).toByte() })
                    every { this@mockk.ufvk } returns ufvk
                },
            unifiedAddress = "u",
            transparentAddress = "t",
            orchardBalance = null,
            ironwoodBalance = null,
            transparentBalance = null,
            isSelected = false,
            deviceIdentity = null,
            zip32AccountIndex = Zip32AccountIndex.new(0L),
        )
}

private const val IDENTITY = "tpk0-identity"

private val UFVK = "uview1" + (0 until 300).joinToString("") { (it % 36).toString(36) }
