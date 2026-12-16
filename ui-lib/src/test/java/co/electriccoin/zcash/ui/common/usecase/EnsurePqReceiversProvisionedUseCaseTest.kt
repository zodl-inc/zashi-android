package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.FirstClassByteArray
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class EnsurePqReceiversProvisionedUseCaseTest {
    private val seed = FirstClassByteArray(byteArrayOf(1, 2, 3))
    private val account = mockk<Account>()
    private val zodl =
        mockk<ZodlAccount> { every { sdkAccount } returns this@EnsurePqReceiversProvisionedUseCaseTest.account }
    private val synchronizer = mockk<Synchronizer>(relaxed = true)
    private val synchronizerFlow = MutableStateFlow<Synchronizer?>(synchronizer)

    private fun useCase(accounts: List<WalletAccount> = listOf(zodl)) =
        EnsurePqReceiversProvisionedUseCase(
            synchronizerProvider =
                mockk<SynchronizerProvider> {
                    every { this@mockk.synchronizer } returns synchronizerFlow
                    coEvery { getSynchronizer() } returns this@EnsurePqReceiversProvisionedUseCaseTest.synchronizer
                },
            accountDataSource = mockk<AccountDataSource> { coEvery { getAllAccounts() } returns accounts },
            zashiSpendingKeyDataSource =
                mockk<ZashiSpendingKeyDataSource> {
                    coEvery { useZashiSeed<Unit>(any()) } coAnswers {
                        firstArg<suspend (FirstClassByteArray) -> Unit>().invoke(seed)
                    }
                },
        )

    @Test
    fun provisionsTheZodlAccountWithTheSeedOnce() =
        runBlocking {
            val useCase = useCase()

            assertEquals(PqProvisioning.PROVISIONED, useCase())
            assertEquals(PqProvisioning.PROVISIONED, useCase(synchronizer))

            coVerify(exactly = 1) { synchronizer.provisionPqReceivers(account, seed) }
            assertEquals(true, useCase.provisioned.first())
        }

    @Test
    fun concurrentCallsProvisionOnce() =
        runBlocking {
            val useCase = useCase()

            val results = List(CONCURRENT_CALLS) { async { useCase() } }.map { it.await() }

            assertEquals(List(CONCURRENT_CALLS) { PqProvisioning.PROVISIONED }, results)
            coVerify(exactly = 1) { synchronizer.provisionPqReceivers(any(), any()) }
        }

    @Test
    fun aMoveThatIsNotAvailableYetIsReportedAndAskedAgainLater() =
        runBlocking {
            coEvery {
                synchronizer.provisionPqReceivers(any(), any())
            } throws TransactionEncoderException.PqMigrationNotActiveException andThen Unit
            val useCase = useCase()

            assertEquals(PqProvisioning.NOT_ACTIVE, useCase())
            assertEquals(false, useCase.provisioned.first())
            assertEquals(PqProvisioning.PROVISIONED, useCase())
            assertEquals(true, useCase.provisioned.first())
        }

    @Test
    fun anyOtherFailureIsReportedAsFailed() =
        runBlocking {
            coEvery { synchronizer.provisionPqReceivers(any(), any()) } throws IllegalStateException("wallet")

            assertEquals(PqProvisioning.FAILED, useCase()())
        }

    @Test
    fun aWalletWithoutAZodlAccountIsNeverProvisioned() =
        runBlocking {
            assertEquals(PqProvisioning.NO_SOFTWARE_ACCOUNT, useCase(listOf(mockk<KeystoneAccount>()))())

            coVerify(exactly = 0) { synchronizer.provisionPqReceivers(any(), any()) }
        }

    @Test
    fun aNewSynchronizerIsNotProvisionedYet() =
        runBlocking {
            val useCase = useCase()
            useCase()

            synchronizerFlow.value = mockk()

            assertEquals(false, useCase.provisioned.first())
        }
}

private const val CONCURRENT_CALLS = 5
