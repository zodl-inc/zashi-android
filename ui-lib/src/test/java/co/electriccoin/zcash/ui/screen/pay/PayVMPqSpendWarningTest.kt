package co.electriccoin.zcash.ui.screen.pay

import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.WalletBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.repository.FakePqTestToolsRepository
import co.electriccoin.zcash.ui.common.repository.PqSpendSimulation
import co.electriccoin.zcash.ui.design.util.stringRes
import io.mockk.coVerify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.math.BigDecimal
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * The PQ spending warning (MOB-2986) of a payment shows over the Pay form when the user taps Review: Cancel keeps the
 * form as it is and requests nothing, Continue Anyway requests the quote.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PayVMPqSpendWarningTest {
    private val mainDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun reviewShowsTheWarningBeforeAnyQuoteIsRequested() =
        runTest {
            val harness = harness(PqSpendSimulation.PQ_ONLY)

            harness.onRequestSwapQuoteClick(AMOUNT, null, ADDRESS)

            val warning = assertNotNull(harness.vm.pqSpendingWarning.value)
            assertEquals(stringRes(R.string.pqSpend_warning_title_payment), warning.title)
            assertEquals(stringRes(R.string.pqSpend_warning_message_payment), warning.message)
            assertQuotesRequested(harness, 0)
        }

    @Test
    fun cancelKeepsTheFormAndRequestsNothing() =
        runTest {
            val harness = harness(PqSpendSimulation.SHIELDED_PLUS_PQ)
            val before = harness.capturedState

            harness.onRequestSwapQuoteClick(AMOUNT, null, ADDRESS)
            val warning = assertNotNull(harness.vm.pqSpendingWarning.value)
            assertEquals(stringRes(R.string.pqSpend_warning_message_payment_part), warning.message)
            assertNotNull(warning.secondaryAction).onClick()
            advanceUntilIdle()

            assertNull(harness.vm.pqSpendingWarning.value)
            assertEquals(before.amount, harness.capturedState.amount)
            assertEquals(before.asset, harness.capturedState.asset)
            assertEquals(false, harness.capturedState.isRequestingQuote)
            assertQuotesRequested(harness, 0)
        }

    @Test
    fun continueAnywayRequestsTheQuoteOnce() =
        runTest {
            val harness = harness(PqSpendSimulation.PQ_ONLY)

            harness.onRequestSwapQuoteClick(AMOUNT, null, ADDRESS)
            assertNotNull(harness.vm.pqSpendingWarning.value).primaryAction.onClick()
            advanceUntilIdle()

            assertNull(harness.vm.pqSpendingWarning.value)
            assertQuotesRequested(harness, 1)
        }

    @Test
    fun withTheSimulationOffAndNoPqFundsTheQuoteIsRequestedRightAway() =
        runTest {
            val harness = harness(PqSpendSimulation.OFF)

            harness.onRequestSwapQuoteClick(AMOUNT, null, ADDRESS)

            assertNull(harness.vm.pqSpendingWarning.value)
            assertQuotesRequested(harness, 1)
        }

    @Test
    fun aCancelledRefundWarningNeverShowsThePqWarning() =
        runTest {
            val harness =
                payVmHarness(
                    refundWarningResult = false,
                    pqTestTools = FakePqTestToolsRepository(PqSpendSimulation.PQ_ONLY)
                )
            harness.collectState(this)

            harness.onRequestSwapQuoteClick(AMOUNT, BigDecimal("100"), ADDRESS)

            assertNull(harness.vm.pqSpendingWarning.value)
        }

    @Test
    fun withTheSimulationOffTheZecEquivalentInZatoshiIsComparedWithTheShieldedFunds() =
        runTest {
            val harness = payVmHarness(account = pqSpendingAccount())
            harness.collectState(this)

            harness.onRequestSwapQuoteClick(WITHIN_SHIELDED_TOKEN_AMOUNT, null, ADDRESS)
            assertNull(harness.vm.pqSpendingWarning.value)
            assertQuotesRequested(harness, 1)

            harness.onRequestSwapQuoteClick(ABOVE_SHIELDED_TOKEN_AMOUNT, null, ADDRESS)
            val warning = assertNotNull(harness.vm.pqSpendingWarning.value)
            assertEquals(stringRes(R.string.pqSpend_warning_message_payment_part), warning.message)
            assertQuotesRequested(harness, 1)
        }

    /**
     * A Zodl account that can spend PQ funds: [SHIELDED_ZATOSHI] in Orchard and [PQ_ZATOSHI] at its PQ address. At the
     * fixture prices (BTC 100,000 USD, ZEC 30 USD) [WITHIN_SHIELDED_TOKEN_AMOUNT] is worth about 0.67 ZEC and
     * [ABOVE_SHIELDED_TOKEN_AMOUNT] about 3.3 ZEC.
     */
    private fun pqSpendingAccount() =
        ZodlAccount(
            sdkAccount = Account.new(AccountUuid.new(ByteArray(ACCOUNT_UUID_SIZE))),
            unifiedAddress = "u",
            transparentAddress = "t",
            saplingAddress = "s",
            orchardBalance = WalletBalance(Zatoshi(SHIELDED_ZATOSHI), Zatoshi(0L), Zatoshi(0L)),
            saplingBalance = WalletBalance(Zatoshi(0L), Zatoshi(0L), Zatoshi(0L)),
            ironwoodBalance = WalletBalance(Zatoshi(0L), Zatoshi(0L), Zatoshi(0L)),
            transparentBalance = Zatoshi(0L),
            isSelected = true,
            pqTransparentBalance = PqTransparentBalance(spendable = Zatoshi(PQ_ZATOSHI), pending = Zatoshi(0L)),
            isPqSpendingEnabled = true,
        )

    private fun TestScope.harness(simulation: PqSpendSimulation): PayVmHarness {
        val harness = payVmHarness(pqTestTools = FakePqTestToolsRepository(simulation))
        harness.collectState(this)
        return harness
    }

    private fun assertQuotesRequested(
        harness: PayVmHarness,
        times: Int
    ) = coVerify(exactly = times) {
        harness.requestSwapQuote.requestExactOutput(any(), any(), any(), any(), any(), any(), any(), any())
    }
}

private val AMOUNT = BigDecimal("1")

private const val ADDRESS = "destination-address"

private val WITHIN_SHIELDED_TOKEN_AMOUNT = BigDecimal("0.0002")

private val ABOVE_SHIELDED_TOKEN_AMOUNT = BigDecimal("0.001")

private const val SHIELDED_ZATOSHI = 100_000_000L

private const val PQ_ZATOSHI = 500_000_000L

private const val ACCOUNT_UUID_SIZE = 16
