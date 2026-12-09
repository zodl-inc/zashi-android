package co.electriccoin.zcash.ui.screen.connectledger.handshake

import android.app.Application
import cash.z.ecc.android.sdk.exception.LedgerException
import cash.z.ecc.android.sdk.ledger.LedgerAccountPairing
import cash.z.ecc.android.sdk.ledger.LedgerBluetoothDevice
import cash.z.ecc.android.sdk.ledger.LedgerDeviceModel
import cash.z.ecc.android.sdk.model.UnifiedFullViewingKey
import cash.z.ecc.android.sdk.model.Zip32AccountIndex
import co.electriccoin.zcash.ledger.R
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.model.LedgerIssue
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.repository.LedgerSelectedDeviceRepository
import co.electriccoin.zcash.ui.common.usecase.PairLedgerDeviceResult
import co.electriccoin.zcash.ui.common.usecase.PairLedgerDeviceUseCase
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.screen.connecthw.HWWalletEnrollment
import co.electriccoin.zcash.ui.screen.connecthw.neworactive.HWNewOrActiveArgs
import co.electriccoin.zcash.ui.screen.connectledger.connected.LedgerConnectedArgs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The handshake exports the account twice. The first export's viewing key is shown whole, with the
 * first 60 and last 65 characters emphasised, while the second export waits on the device, so the
 * user compares the key with the device's second prompt. Only a second export that matches moves
 * on; a mismatch, a rejection on the second prompt and back during it all leave without adding
 * anything.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LedgerHandshakeVMSecondExportTest {
    private val dispatcher = StandardTestDispatcher()

    private val device =
        LedgerBluetoothDevice(
            model = LedgerDeviceModel.NANO_X,
            name = "Ledger Device",
            identifier = "AA",
            rssi = -40,
        )

    private val account = Zip32AccountIndex.new(3)

    private val first = mockk<LedgerAccountPairing> { every { ufvk } returns UnifiedFullViewingKey(UFVK) }

    private val navigationRouter = mockk<NavigationRouter>(relaxed = true)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun theFirstExportsKeyIsShownWhileTheSecondExportWaitsOnTheDevice() =
        runTest(dispatcher) {
            val pairLedgerDevice = pairLedgerDevice { awaitCancellation() }
            val vm = vm(pairLedgerDevice)
            collect(vm)
            runCurrent()

            coVerify(exactly = 1) { pairLedgerDevice.export(device, account) }
            coVerify(exactly = 1) { pairLedgerDevice.invoke(device, account, first) }
            val state = vm.state.value
            assertEquals(UFVK, assertNotNull(state.ufvk).ufvk)
            assertEquals(R.string.ledger_handshake_ufvk_title, state.title.resourceId())
            assertEquals(R.string.ledger_handshake_ufvk_message, state.message.resourceId())
            assertFalse(state.primaryButton.isEnabled)
            assertTrue(state.primaryButton.isLoading)
            assertFalse(state.isConnecting)
            assertNull(state.errorSheet)
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }
            verify(exactly = 0) { navigationRouter.forward(*anyVararg()) }
        }

    @Test
    fun theFirstSixtyAndLastSixtyFiveCharactersAreEmphasised() =
        runTest(dispatcher) {
            val vm = vm(pairLedgerDevice { awaitCancellation() })
            collect(vm)
            runCurrent()

            val ufvk = assertNotNull(vm.state.value.ufvk)
            assertEquals(listOf(0..59, UFVK.length - 65 until UFVK.length), ufvk.emphasisedRanges)
            assertEquals(UFVK.take(60), ufvk.head)
            assertEquals(UFVK.takeLast(65), ufvk.tail)
            assertEquals(UFVK.drop(60).dropLast(65), ufvk.middle)
        }

    @Test
    fun nothingMovesOnUntilTheSecondExportMatches() =
        runTest(dispatcher) {
            val second = CompletableDeferred<PairLedgerDeviceResult>()
            val vm = vm(pairLedgerDevice { second.await() })
            collect(vm)
            runCurrent()
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }

            second.complete(PairLedgerDeviceResult.Paired)
            runCurrent()

            verify(exactly = 1) { navigationRouter.replace(HWNewOrActiveArgs(HWWalletEnrollment.Ledger)) }
            verify(exactly = 0) { navigationRouter.forward(*anyVararg()) }
        }

    @Test
    fun aMatchingSecondExportForAReboundAccountGoesToConnected() =
        runTest(dispatcher) {
            val vm = vm(pairLedgerDevice { PairLedgerDeviceResult.Rebound(mockk<WalletAccount>()) })
            collect(vm)
            runCurrent()

            verify(exactly = 1) { navigationRouter.replace(LedgerConnectedArgs) }
        }

    @Test
    fun aMismatchShowsItsIssueDropsTheKeyAndGoesNowhere() =
        runTest(dispatcher) {
            val vm = vm(pairLedgerDevice { PairLedgerDeviceResult.Mismatch })
            collect(vm)
            runCurrent()

            val state = vm.state.value
            val sheet = assertNotNull(state.errorSheet)
            assertEquals(LedgerIssue.ufvkMismatch.title, sheet.title)
            assertEquals(LedgerIssue.ufvkMismatch.message, sheet.message)
            assertNull(state.ufvk)
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }
            verify(exactly = 0) { navigationRouter.forward(*anyVararg()) }
        }

    @Test
    fun tryAgainAfterAMismatchStartsOverFromTheFirstExport() =
        runTest(dispatcher) {
            val pairLedgerDevice = pairLedgerDevice { PairLedgerDeviceResult.Mismatch }
            val vm = vm(pairLedgerDevice)
            collect(vm)
            runCurrent()

            assertNotNull(assertNotNull(vm.state.value.errorSheet).primary).onClick()
            runCurrent()

            coVerify(exactly = 2) { pairLedgerDevice.export(device, account) }
            coVerify(exactly = 2) { pairLedgerDevice.invoke(device, account, first) }
        }

    @Test
    fun aRejectionOnTheSecondPromptShowsItsIssueDropsTheKeyAndGoesNowhere() =
        runTest(dispatcher) {
            val vm = vm(pairLedgerDevice { throw mockk<LedgerException.UserRejected>(relaxed = true) })
            collect(vm)
            runCurrent()

            assertNotNull(vm.state.value.errorSheet)
            assertNull(vm.state.value.ufvk)
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }
            verify(exactly = 0) { navigationRouter.forward(*anyVararg()) }
        }

    @Test
    fun backDuringTheSecondExportCancelsItAndGoesNowhereElse() =
        runTest(dispatcher) {
            var isCancelled = false
            val vm =
                vm(
                    pairLedgerDevice {
                        try {
                            awaitCancellation()
                        } finally {
                            isCancelled = true
                        }
                    }
                )
            collect(vm)
            runCurrent()

            vm.state.value.onBack()
            runCurrent()

            assertTrue(isCancelled)
            verify(exactly = 1) { navigationRouter.back() }
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }
        }

    private fun StringResource.resourceId(): Int = (this as StringResource.ByResource).resource

    private fun TestScope.collect(vm: LedgerHandshakeVM) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { } }
    }

    /**
     * The first export answers at once with [first]; [secondExport] answers the second.
     */
    private fun pairLedgerDevice(secondExport: suspend () -> PairLedgerDeviceResult) =
        mockk<PairLedgerDeviceUseCase> {
            coEvery { export(any(), any()) } returns first
            coEvery { this@mockk.invoke(any(), any(), any()) } coAnswers { secondExport() }
        }

    private fun vm(pairLedgerDevice: PairLedgerDeviceUseCase) =
        LedgerHandshakeVM(
            application = mockk<Application>(relaxed = true),
            pairLedgerDevice = pairLedgerDevice,
            selectWalletAccount = mockk(relaxed = true),
            ledgerSelectedDeviceRepository =
                mockk<LedgerSelectedDeviceRepository>(relaxed = true) {
                    every { get() } returns device
                    every { getZip32AccountIndex() } returns account
                },
            navigateToError = mockk(relaxed = true),
            navigationRouter = navigationRouter,
        )
}

/**
 * A key as long as a mainnet UFVK with every receiver, each position distinguishable so a range
 * that is off by one shows in the substrings.
 */
private val UFVK = "uview1" + (0 until 300).joinToString("") { (it % 36).toString(36) }
