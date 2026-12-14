package co.electriccoin.zcash.ui.common.viewmodel

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.repository.FakePqTestToolsRepository
import co.electriccoin.zcash.ui.common.repository.PqSpendSimulation
import co.electriccoin.zcash.ui.common.repository.PqSpendWarningRepository
import co.electriccoin.zcash.ui.common.repository.PqSpendWarningRepositoryImpl
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.reviewtransaction.PqSpendFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PqSpendWarningGateTest {
    private fun gate(
        simulation: PqSpendSimulation,
        flow: PqSpendFlow = PqSpendFlow.SWAP,
        warnings: PqSpendWarningRepository = PqSpendWarningRepositoryImpl(),
    ) = PqSpendWarningGate(flow = flow, pqTestTools = FakePqTestToolsRepository(simulation), warnings = warnings)

    @Test
    fun withoutPqFundsTheTapGoesOnAndNoSheetShows() =
        runTest {
            val gate = gate(PqSpendSimulation.OFF)

            assertTrue(gate.confirm(account = null, amount = Zatoshi(1L)))
            assertNull(gate.sheet.value)
        }

    @Test
    fun continueAnywayHidesTheSheetAndLetsTheTapGoOn() =
        runTest {
            val gate = gate(PqSpendSimulation.PQ_ONLY, PqSpendFlow.PAYMENT)
            val answer = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, Zatoshi(1L)) }

            val sheet = assertNotNull(gate.sheet.value)
            assertEquals(stringRes(R.string.pqSpend_warning_title_payment), sheet.title)
            assertEquals(stringRes(R.string.pqSpend_warning_message_payment), sheet.message)

            sheet.primaryAction.onClick()
            assertNull(gate.sheet.value)
            advanceUntilIdle()

            assertTrue(answer.await())
        }

    @Test
    fun cancelAndBackHideTheSheetAndStopTheTap() =
        runTest {
            val gate = gate(PqSpendSimulation.SHIELDED_PLUS_PQ)

            val cancelled = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            val sheet = assertNotNull(gate.sheet.value)
            assertEquals(stringRes(R.string.pqSpend_warning_message_swap_part), sheet.message)
            assertNotNull(sheet.secondaryAction).onClick()
            assertFalse(cancelled.await())
            assertNull(gate.sheet.value)

            val backed = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            assertNotNull(gate.sheet.value).onBack()
            assertFalse(backed.await())
            assertNull(gate.sheet.value)
        }

    @Test
    fun aNewTapAnswersTheWaitingOneWithNoAndKeepsTheSheet() =
        runTest {
            val gate = gate(PqSpendSimulation.PQ_ONLY)

            val first = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            val second = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }

            assertFalse(first.await())
            val sheet = assertNotNull(gate.sheet.value)
            sheet.primaryAction.onClick()
            advanceUntilIdle()
            assertTrue(second.await())
        }

    @Test
    fun aTapWhileContinueAnywayWaitsForTheSheetToHideIsIgnored() =
        runTest {
            val gate = gate(PqSpendSimulation.PQ_ONLY)
            val first = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            assertNotNull(gate.sheet.value).primaryAction.onClick()

            assertFalse(gate.confirm(null, null))
            assertNull(gate.sheet.value)
            advanceUntilIdle()
            assertTrue(first.await())

            val next = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            assertNotNull(gate.sheet.value).secondaryAction?.onClick()
            assertFalse(next.await())
        }

    @Test
    fun eachTapRecordsWhetherTheUserContinuedPastTheWarning() =
        runTest {
            val warnings = PqSpendWarningRepositoryImpl()
            val simulation = FakePqTestToolsRepository(PqSpendSimulation.PQ_ONLY)
            val gate = PqSpendWarningGate(flow = PqSpendFlow.SWAP, pqTestTools = simulation, warnings = warnings)

            val continued = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            assertNotNull(gate.sheet.value).primaryAction.onClick()
            advanceUntilIdle()
            assertTrue(continued.await())
            assertTrue(warnings.isWarned.value)

            val cancelled = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(null, null) }
            assertFalse(warnings.isWarned.value)
            assertNotNull(gate.sheet.value).onBack()
            assertFalse(cancelled.await())
            assertFalse(warnings.isWarned.value)

            warnings.setWarned(true)
            simulation.spendSimulation.value = PqSpendSimulation.OFF
            assertTrue(gate.confirm(null, Zatoshi(1L)))
            assertFalse(warnings.isWarned.value)
        }
}
