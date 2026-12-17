package co.electriccoin.zcash.ui.common.viewmodel

import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.zodlAccount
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
        flow: PqSpendFlow = PqSpendFlow.SWAP,
        warnings: PqSpendWarningRepository = PqSpendWarningRepositoryImpl(),
    ) = PqSpendWarningGate(flow = flow, warnings = warnings)

    /** An account whose PQ funds alone pay for any amount up to [PQ_ZATOSHI]. */
    private val pqOnly: WalletAccount = pqAccount(shielded = 0L)

    /** An account with [SHIELDED_ZATOSHI] shielded, so a bigger amount takes PQ funds too. */
    private val shieldedPlusPq: WalletAccount = pqAccount(shielded = SHIELDED_ZATOSHI)

    private val amount = Zatoshi(SHIELDED_ZATOSHI + 1L)

    private fun pqAccount(shielded: Long) =
        zodlAccount(
            shielded = shielded,
            pq = PqTransparentBalance(spendable = Zatoshi(PQ_ZATOSHI), pending = Zatoshi(0L)),
            isPqSpendingEnabled = true,
        )

    @Test
    fun withoutPqFundsTheTapGoesOnAndNoSheetShows() =
        runTest {
            val gate = gate()

            assertTrue(gate.confirm(account = null, amount = Zatoshi(1L)))
            assertNull(gate.sheet.value)
        }

    @Test
    fun continueAnywayHidesTheSheetAndLetsTheTapGoOn() =
        runTest {
            val gate = gate(PqSpendFlow.PAYMENT)
            val answer = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }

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
            val gate = gate()

            val cancelled = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(shieldedPlusPq, amount) }
            val sheet = assertNotNull(gate.sheet.value)
            assertEquals(stringRes(R.string.pqSpend_warning_message_swap_part), sheet.message)
            assertNotNull(sheet.secondaryAction).onClick()
            assertFalse(cancelled.await())
            assertNull(gate.sheet.value)

            val backed = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(shieldedPlusPq, amount) }
            assertNotNull(gate.sheet.value).onBack()
            assertFalse(backed.await())
            assertNull(gate.sheet.value)
        }

    @Test
    fun aNewTapAnswersTheWaitingOneWithNoAndKeepsTheSheet() =
        runTest {
            val gate = gate()

            val first = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }
            val second = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }

            assertFalse(first.await())
            val sheet = assertNotNull(gate.sheet.value)
            sheet.primaryAction.onClick()
            advanceUntilIdle()
            assertTrue(second.await())
        }

    @Test
    fun aTapWhileContinueAnywayWaitsForTheSheetToHideIsIgnored() =
        runTest {
            val gate = gate()
            val first = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }
            assertNotNull(gate.sheet.value).primaryAction.onClick()

            assertFalse(gate.confirm(pqOnly, amount))
            assertNull(gate.sheet.value)
            advanceUntilIdle()
            assertTrue(first.await())

            val next = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }
            assertNotNull(gate.sheet.value).secondaryAction?.onClick()
            assertFalse(next.await())
        }

    @Test
    fun eachTapRecordsWhetherTheUserContinuedPastTheWarning() =
        runTest {
            val warnings = PqSpendWarningRepositoryImpl()
            val gate = PqSpendWarningGate(flow = PqSpendFlow.SWAP, warnings = warnings)

            val continued = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }
            assertNotNull(gate.sheet.value).primaryAction.onClick()
            advanceUntilIdle()
            assertTrue(continued.await())
            assertTrue(warnings.isWarned.value)

            val cancelled = async(UnconfinedTestDispatcher(testScheduler)) { gate.confirm(pqOnly, amount) }
            assertFalse(warnings.isWarned.value)
            assertNotNull(gate.sheet.value).onBack()
            assertFalse(cancelled.await())
            assertFalse(warnings.isWarned.value)

            warnings.setWarned(true)
            assertTrue(gate.confirm(account = null, amount = Zatoshi(1L)))
            assertFalse(warnings.isWarned.value)
        }

    private companion object {
        const val SHIELDED_ZATOSHI = 50_000_000L
        const val PQ_ZATOSHI = 500_000_000L
    }
}
