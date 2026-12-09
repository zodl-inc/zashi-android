package co.electriccoin.zcash.ui.screen.connectledger.scan

import android.app.Application
import cash.z.ecc.android.sdk.ledger.LedgerBluetoothDevice
import cash.z.ecc.android.sdk.ledger.LedgerDeviceModel
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.Zip32AccountIndex
import co.electriccoin.zcash.ledger.R
import co.electriccoin.zcash.ui.common.repository.LedgerRepairTargetRepository
import co.electriccoin.zcash.ui.common.repository.LedgerRepairTargetRepositoryImpl
import co.electriccoin.zcash.ui.common.usecase.ConnectLedgerDeviceUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveLedgerDevicesUseCase
import co.electriccoin.zcash.ui.design.util.StringResource
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * The note under the account index: the Ledger counts accounts from 1, so ZIP 32 index N is
 * "Account #N+1" on the device. The note is display only: the index handed on to pairing is the
 * one typed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LedgerDeviceScanVMDeviceAccountNoteTest {
    private val dispatcher = StandardTestDispatcher()

    private val devices = MutableStateFlow<List<LedgerBluetoothDevice>>(emptyList())

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun theFirstAccountIsAccountOneOnTheLedger() =
        runTest(dispatcher) {
            val vm = vm()
            collect(vm)
            vm.onPermissionsGranted()
            listAndSelect(vm)

            assertNote(vm, expected = 1L)
        }

    @Test
    fun indexNIsAccountNPlusOneOnTheLedger() =
        runTest(dispatcher) {
            val vm = vm()
            collect(vm)
            vm.onPermissionsGranted()
            listAndSelect(vm)

            listOf("0" to 1L, "1" to 2L, "3" to 4L, "007" to 8L, "42" to 43L, "99" to 100L, "100" to 101L)
                .forEach { (input, expected) ->
                    type(vm, input)

                    assertNote(vm, expected, input)
                }
        }

    @Test
    fun anInvalidIndexHasNoNote() =
        runTest(dispatcher) {
            val vm = vm()
            collect(vm)
            vm.onPermissionsGranted()
            listAndSelect(vm)

            listOf("101", "", "-1", "1a", " 5").forEach { input ->
                type(vm, input)

                assertNull(assertNotNull(vm.state.value.advancedOptions).deviceAccountNote, input)
            }
        }

    @Test
    fun pairingAnAccountAgainNotesItsStoredIndexPlusOne() =
        runTest(dispatcher) {
            val vm = vm(ledgerRepairTargetRepository = repairTarget(Zip32AccountIndex.new(4)))
            collect(vm)
            vm.onPermissionsGranted()
            listAndSelect(vm)

            assertNote(vm, expected = 5L)
        }

    @Test
    fun theIndexHandedOnIsTheOneTypedNotTheDeviceNumber() =
        runTest(dispatcher) {
            val connectLedgerDevice =
                mockk<ConnectLedgerDeviceUseCase> {
                    coEvery { this@mockk.invoke(any(), any()) } returns false
                }
            val vm = vm(connectLedgerDevice = connectLedgerDevice)
            collect(vm)
            vm.onPermissionsGranted()
            listAndSelect(vm)
            type(vm, "3")
            assertNote(vm, expected = 4L)

            vm.state.value.primaryButton
                .onClick()
            runCurrent()

            coVerify(exactly = 1) { connectLedgerDevice.invoke(device(), Zip32AccountIndex.new(3)) }
        }

    private fun assertNote(
        vm: LedgerDeviceScanVM,
        expected: Long,
        input: String? = null,
    ) {
        val note = assertNotNull(assertNotNull(vm.state.value.advancedOptions).deviceAccountNote, input)
        assertEquals(
            StringResource.ByResource(R.string.ledger_scan_accountIndex_deviceNote, listOf(expected)),
            note,
            input,
        )
    }

    private fun repairTarget(zip32AccountIndex: Zip32AccountIndex?) =
        LedgerRepairTargetRepositoryImpl().apply {
            set(AccountUuid.new(ByteArray(16) { it.toByte() }), zip32AccountIndex)
        }

    private fun TestScope.listAndSelect(vm: LedgerDeviceScanVM) {
        devices.value = listOf(device())
        runCurrent()
        vm.state.value.devices
            .single()
            .onClick()
        runCurrent()
    }

    private fun TestScope.type(
        vm: LedgerDeviceScanVM,
        input: String
    ) {
        assertNotNull(vm.state.value.advancedOptions)
            .accountIndex
            .onValueChange(input)
        runCurrent()
    }

    private fun TestScope.collect(vm: LedgerDeviceScanVM) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { } }
    }

    private fun device() =
        LedgerBluetoothDevice(
            model = LedgerDeviceModel.NANO_X,
            name = "Ledger Device",
            identifier = "AA",
            rssi = -40,
        )

    private fun CoroutineScope.vm(
        connectLedgerDevice: ConnectLedgerDeviceUseCase = mockk(relaxed = true),
        ledgerRepairTargetRepository: LedgerRepairTargetRepository = LedgerRepairTargetRepositoryImpl(),
    ) = LedgerDeviceScanVM(
        application = mockk<Application>(relaxed = true),
        observeLedgerDevices =
            mockk<ObserveLedgerDevicesUseCase>(relaxed = true) {
                every { this@mockk.invoke() } returns devices
            },
        connectLedgerDevice = connectLedgerDevice,
        ledgerPairingRepository = mockk(relaxed = true),
        ledgerSelectedDeviceRepository = mockk(relaxed = true),
        ledgerRepairTargetRepository = ledgerRepairTargetRepository,
        navigateToError = mockk(relaxed = true),
        navigationRouter = mockk(relaxed = true),
    )
}
