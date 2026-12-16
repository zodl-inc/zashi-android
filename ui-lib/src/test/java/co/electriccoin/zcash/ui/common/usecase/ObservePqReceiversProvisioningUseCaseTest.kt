package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.FirstClassByteArray
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ObservePqReceiversProvisioningUseCaseTest {
    private val seed = FirstClassByteArray(byteArrayOf(1, 2, 3))
    private val account = mockk<Account>()
    private val status = MutableStateFlow(Synchronizer.Status.SYNCING)
    private val synchronizer =
        mockk<Synchronizer>(relaxed = true) {
            every { this@mockk.status } returns this@ObservePqReceiversProvisioningUseCaseTest.status
        }
    private val synchronizerFlow = MutableStateFlow<Synchronizer?>(synchronizer)
    private val pqAvailable = MutableStateFlow(true)
    private val zodlAccount =
        MutableStateFlow<ZodlAccount?>(
            mockk { every { sdkAccount } returns this@ObservePqReceiversProvisioningUseCaseTest.account }
        )

    private fun TestScope.start() {
        val useCase =
            ObservePqReceiversProvisioningUseCase(
                synchronizerProvider =
                    mockk<SynchronizerProvider> { every { this@mockk.synchronizer } returns synchronizerFlow },
                isPqAvailable = mockk { every { observe() } returns pqAvailable },
                accountDataSource = mockk<AccountDataSource> { every { zashiAccount } returns zodlAccount },
                zashiSpendingKeyDataSource =
                    mockk<ZashiSpendingKeyDataSource> { coEvery { getZashiSeed() } returns seed },
            )
        backgroundScope.launch { useCase() }
        runCurrent()
    }

    @Test
    fun provisionsTheZodlAccountWithTheSeedOnceTheSynchronizerIsSynced() =
        runTest {
            start()
            coVerify(exactly = 0) { synchronizer.provisionPqReceivers(any(), any()) }

            status.value = Synchronizer.Status.SYNCED
            runCurrent()

            coVerify(exactly = 1) { synchronizer.provisionPqReceivers(account, seed) }
        }

    @Test
    fun provisionsOncePerSynchronizer() =
        runTest {
            status.value = Synchronizer.Status.SYNCED
            start()

            status.value = Synchronizer.Status.SYNCING
            runCurrent()
            status.value = Synchronizer.Status.SYNCED
            runCurrent()

            coVerify(exactly = 1) { synchronizer.provisionPqReceivers(any(), any()) }
        }

    @Test
    fun aFailedProvisioningIsRetriedAtTheNextSync() =
        runTest {
            coEvery {
                synchronizer.provisionPqReceivers(any(), any())
            } throws TransactionEncoderException.PqMigrationNotActiveException andThen Unit
            status.value = Synchronizer.Status.SYNCED
            start()

            status.value = Synchronizer.Status.SYNCING
            runCurrent()
            status.value = Synchronizer.Status.SYNCED
            runCurrent()

            coVerify(exactly = 2) { synchronizer.provisionPqReceivers(any(), any()) }
        }

    @Test
    fun nothingIsProvisionedWhilePqIsUnavailableOrThereIsNoZodlAccount() =
        runTest {
            pqAvailable.value = false
            status.value = Synchronizer.Status.SYNCED
            start()

            zodlAccount.value = null
            pqAvailable.value = true
            runCurrent()

            coVerify(exactly = 0) { synchronizer.provisionPqReceivers(any(), any()) }
        }
}
