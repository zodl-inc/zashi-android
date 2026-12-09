package co.electriccoin.zcash.ui.screen.connectledger.handshake

import android.app.Application
import cash.z.ecc.android.sdk.ledger.LedgerBluetoothDevice
import cash.z.ecc.android.sdk.ledger.LedgerDeviceModel
import cash.z.ecc.android.sdk.model.Zip32AccountIndex
import co.electriccoin.zcash.ledger.R
import co.electriccoin.zcash.ui.NavigationRouter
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
 * After a fresh pairing, and before the account is imported, the handshake screen shows the
 * paired account's whole viewing key with the first 60 and last 65 characters emphasised: the
 * beginning and end every Ledger model shows when it exports the key. Next moves on to the
 * New/Active question; nothing is shown for an account that was only bound again.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LedgerHandshakeVMUfvkTest {
    private val dispatcher = StandardTestDispatcher()

    private val device =
        LedgerBluetoothDevice(
            model = LedgerDeviceModel.NANO_X,
            name = "Ledger Device",
            identifier = "AA",
            rssi = -40,
        )

    private val account = Zip32AccountIndex.new(3)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun aFreshPairingShowsTheWholeKeyWithTheCopyToCheckIt() =
        runTest(dispatcher) {
            val vm = vm(pairLedgerDevice(PairLedgerDeviceResult.Paired(UFVK)))
            collect(vm)
            runCurrent()

            val state = vm.state.value
            val ufvk = assertNotNull(state.ufvk)
            assertEquals(UFVK, ufvk.ufvk)
            assertEquals(R.string.ledger_handshake_ufvk_title, state.title.resourceId())
            assertEquals(R.string.ledger_handshake_ufvk_message, state.message.resourceId())
            assertEquals(R.string.ledger_handshake_ufvk_cta, state.primaryButton.text.resourceId())
            assertTrue(state.primaryButton.isEnabled)
            assertFalse(state.isConnecting)
            assertNull(state.errorSheet)
        }

    @Test
    fun theFirstSixtyAndLastSixtyFiveCharactersAreEmphasised() =
        runTest(dispatcher) {
            val vm = vm(pairLedgerDevice(PairLedgerDeviceResult.Paired(UFVK)))
            collect(vm)
            runCurrent()

            val ufvk = assertNotNull(vm.state.value.ufvk)
            assertEquals(listOf(0..59, UFVK.length - 65 until UFVK.length), ufvk.emphasisedRanges)
            assertEquals(UFVK.take(60), ufvk.head)
            assertEquals(UFVK.takeLast(65), ufvk.tail)
            assertEquals(UFVK.drop(60).dropLast(65), ufvk.middle)
            assertEquals(UFVK, ufvk.head + ufvk.middle + ufvk.tail)
        }

    @Test
    fun theHandshakeStartsOnItsOwnAndTheKeyIsShownUntilNextReplacesTheScreenWithNewOrActive() =
        runTest(dispatcher) {
            val navigationRouter = mockk<NavigationRouter>(relaxed = true)
            val pairLedgerDevice = pairLedgerDevice(PairLedgerDeviceResult.Paired(UFVK))
            val vm = vm(pairLedgerDevice, navigationRouter)
            collect(vm)
            runCurrent()
            coVerify(exactly = 1) { pairLedgerDevice.invoke(device, account) }
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }

            vm.state.value.primaryButton
                .onClick()
            runCurrent()

            verify(exactly = 1) { navigationRouter.replace(HWNewOrActiveArgs(HWWalletEnrollment.Ledger)) }
            verify(exactly = 0) { navigationRouter.forward(HWNewOrActiveArgs(HWWalletEnrollment.Ledger)) }
        }

    @Test
    fun backFromTheKeyGoesBackWithoutMovingOn() =
        runTest(dispatcher) {
            val navigationRouter = mockk<NavigationRouter>(relaxed = true)
            val vm = vm(pairLedgerDevice(PairLedgerDeviceResult.Paired(UFVK)), navigationRouter)
            collect(vm)
            runCurrent()

            vm.state.value.onBack()
            runCurrent()

            verify(exactly = 1) { navigationRouter.back() }
            verify(exactly = 0) { navigationRouter.replace(*anyVararg()) }
        }

    @Test
    fun aReboundAccountShowsNoKeyAndGoesStraightToConnected() =
        runTest(dispatcher) {
            val navigationRouter = mockk<NavigationRouter>(relaxed = true)
            val vm = vm(pairLedgerDevice(PairLedgerDeviceResult.Rebound(mockk<WalletAccount>())), navigationRouter)
            collect(vm)
            runCurrent()

            assertNull(vm.state.value.ufvk)
            verify(exactly = 1) { navigationRouter.replace(LedgerConnectedArgs) }
        }

    private fun StringResource.resourceId(): Int = (this as StringResource.ByResource).resource

    private fun TestScope.collect(vm: LedgerHandshakeVM) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { } }
    }

    private fun pairLedgerDevice(result: PairLedgerDeviceResult) =
        mockk<PairLedgerDeviceUseCase> {
            coEvery { this@mockk.invoke(any(), any()) } returns result
        }

    private fun vm(
        pairLedgerDevice: PairLedgerDeviceUseCase,
        navigationRouter: NavigationRouter = mockk(relaxed = true),
    ) = LedgerHandshakeVM(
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
