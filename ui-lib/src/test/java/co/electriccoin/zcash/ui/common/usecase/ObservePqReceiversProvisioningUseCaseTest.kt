package co.electriccoin.zcash.ui.common.usecase

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.Account
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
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
    private val account = mockk<Account>()
    private val status = MutableStateFlow(Synchronizer.Status.SYNCING)
    private val synchronizer = synchronizerWith(status)
    private val synchronizerFlow = MutableStateFlow<Synchronizer?>(synchronizer)
    private val pqAvailable = MutableStateFlow(true)
    private val zodlAccount =
        MutableStateFlow<ZodlAccount?>(
            mockk { every { sdkAccount } returns this@ObservePqReceiversProvisioningUseCaseTest.account }
        )
    private val ensure =
        mockk<EnsurePqReceiversProvisionedUseCase> { coEvery { this@mockk(any()) } returns PqProvisioning.PROVISIONED }

    private fun synchronizerWith(status: MutableStateFlow<Synchronizer.Status>) =
        mockk<Synchronizer> { every { this@mockk.status } returns status }

    private fun TestScope.start() {
        val useCase =
            ObservePqReceiversProvisioningUseCase(
                synchronizerProvider =
                    mockk<SynchronizerProvider> { every { this@mockk.synchronizer } returns synchronizerFlow },
                isPqAvailable = mockk { every { observe() } returns pqAvailable },
                accountDataSource = mockk<AccountDataSource> { every { zashiAccount } returns zodlAccount },
                ensurePqReceiversProvisioned = ensure,
            )
        backgroundScope.launch { useCase() }
        runCurrent()
    }

    private fun TestScope.syncAgain() {
        status.value = Synchronizer.Status.SYNCING
        runCurrent()
        status.value = Synchronizer.Status.SYNCED
        runCurrent()
    }

    @Test
    fun provisionsOnceTheSynchronizerIsSynced() =
        runTest {
            start()
            coVerify(exactly = 0) { ensure(any()) }

            status.value = Synchronizer.Status.SYNCED
            runCurrent()

            coVerify(exactly = 1) { ensure(synchronizer) }
        }

    @Test
    fun provisionsOncePerSynchronizer() =
        runTest {
            status.value = Synchronizer.Status.SYNCED
            start()

            syncAgain()

            coVerify(exactly = 1) { ensure(any()) }
        }

    @Test
    fun aMoveThatIsNotAvailableYetIsTriedAgainAtTheNextSync() =
        runTest {
            coEvery { ensure(any()) } returns PqProvisioning.NOT_ACTIVE andThen PqProvisioning.PROVISIONED
            status.value = Synchronizer.Status.SYNCED
            start()

            syncAgain()
            syncAgain()

            coVerify(exactly = 2) { ensure(any()) }
        }

    @Test
    fun aPermanentFailureIsNotTriedAgainOnTheSameSynchronizer() =
        runTest {
            coEvery { ensure(any()) } returns PqProvisioning.FAILED
            status.value = Synchronizer.Status.SYNCED
            start()

            syncAgain()

            coVerify(exactly = 1) { ensure(any()) }
        }

    @Test
    fun aNewSynchronizerAfterNoneIsProvisionedAgain() =
        runTest {
            status.value = Synchronizer.Status.SYNCED
            start()

            synchronizerFlow.value = null
            runCurrent()
            val next = synchronizerWith(MutableStateFlow(Synchronizer.Status.SYNCED))
            synchronizerFlow.value = next
            runCurrent()

            coVerify(exactly = 1) { ensure(synchronizer) }
            coVerify(exactly = 1) { ensure(next) }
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

            coVerify(exactly = 0) { ensure(any()) }
        }
}
