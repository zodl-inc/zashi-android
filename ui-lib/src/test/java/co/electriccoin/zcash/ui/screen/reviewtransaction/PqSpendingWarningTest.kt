package co.electriccoin.zcash.ui.screen.reviewtransaction

import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.Memo
import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.Proposal
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.WalletAddress
import cash.z.ecc.android.sdk.model.WalletBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.datasource.ExactInputSwapTransactionProposal
import co.electriccoin.zcash.ui.common.datasource.ExactOutputSwapTransactionProposal
import co.electriccoin.zcash.ui.common.datasource.RegularTransactionProposal
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.repository.PqSpendSimulation
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.util.stringRes
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PqSpendingWarningTest {
    private fun proposal(
        pq: Long,
        orchard: Long = 0L,
        sapling: Long = 0L,
        ironwood: Long = 0L
    ) = mockk<Proposal> {
        every { usesPqTransparentInputs() } returns (pq > 0L)
        every { amountDrawnFrom(TransactionPool.PQ_TRANSPARENT) } returns Zatoshi(pq)
        every { amountDrawnFrom(TransactionPool.ORCHARD) } returns Zatoshi(orchard)
        every { amountDrawnFrom(TransactionPool.SAPLING) } returns Zatoshi(sapling)
        every { amountDrawnFrom(TransactionPool.IRONWOOD) } returns Zatoshi(ironwood)
    }

    @Test
    fun aProposalWithoutPqInputsShowsNoWarning() {
        val use = proposal(pq = 0L, orchard = 1_000L).pqSpendUse()

        assertNull(use)
        assertNull(pqSpendingWarningSheetState(PqSpendFlow.SEND, use, onContinue = {}, onCancel = {}))
    }

    @Test
    fun pqFundsAloneAreNotPartOfAShieldedSpend() {
        assertEquals(PqSpendUse(usesShieldedFunds = false), proposal(pq = 5_000L).pqSpendUse())
    }

    @Test
    fun shieldedAndPqFundsTogetherAreThePartOfVariant() {
        assertEquals(PqSpendUse(usesShieldedFunds = true), proposal(pq = 5_000L, ironwood = 1_000L).pqSpendUse())
        assertEquals(PqSpendUse(usesShieldedFunds = true), proposal(pq = 5_000L, orchard = 1_000L).pqSpendUse())
        assertEquals(PqSpendUse(usesShieldedFunds = true), proposal(pq = 5_000L, sapling = 1_000L).pqSpendUse())
    }

    @Test
    fun theCopyUsesTheNounOfTheFlow() {
        val only = PqSpendUse(usesShieldedFunds = false)
        val titles =
            PqSpendFlow.entries.associateWith {
                assertNotNull(pqSpendingWarningSheetState(it, only, onContinue = {}, onCancel = {})).title
            }

        assertEquals(stringRes(R.string.pqSpend_warning_title_send), titles[PqSpendFlow.SEND])
        assertEquals(stringRes(R.string.pqSpend_warning_title_payment), titles[PqSpendFlow.PAYMENT])
        assertEquals(stringRes(R.string.pqSpend_warning_title_swap), titles[PqSpendFlow.SWAP])
    }

    @Test
    fun partOfAppearsInTheBodyOnlyWhenShieldedFundsAreUsedToo() {
        fun message(
            flow: PqSpendFlow,
            shielded: Boolean
        ) = assertNotNull(
            pqSpendingWarningSheetState(flow, PqSpendUse(shielded), onContinue = {}, onCancel = {})
        ).message

        assertEquals(stringRes(R.string.pqSpend_warning_message_send), message(PqSpendFlow.SEND, false))
        assertEquals(stringRes(R.string.pqSpend_warning_message_send_part), message(PqSpendFlow.SEND, true))
        assertEquals(stringRes(R.string.pqSpend_warning_message_payment), message(PqSpendFlow.PAYMENT, false))
        assertEquals(stringRes(R.string.pqSpend_warning_message_payment_part), message(PqSpendFlow.PAYMENT, true))
        assertEquals(stringRes(R.string.pqSpend_warning_message_swap), message(PqSpendFlow.SWAP, false))
        assertEquals(stringRes(R.string.pqSpend_warning_message_swap_part), message(PqSpendFlow.SWAP, true))
    }

    @Test
    fun buttonsKeepTheOrchardWarningStylesAndCallTheirOwnCallback() {
        var continued = 0
        var cancelled = 0
        val sheet =
            assertNotNull(
                pqSpendingWarningSheetState(
                    PqSpendFlow.SEND,
                    PqSpendUse(false),
                    onContinue = { continued++ },
                    onCancel = { cancelled++ }
                )
            )

        assertEquals(stringRes(R.string.pqSpend_warning_continue), sheet.primaryAction.text)
        assertEquals(ButtonStyle.DESTRUCTIVE1, sheet.primaryAction.style)
        assertEquals(stringRes(R.string.pqSpend_warning_cancel), sheet.secondaryAction?.text)
        assertEquals(ButtonStyle.PRIMARY, sheet.secondaryAction?.style)

        sheet.primaryAction.onClick()
        assertEquals(1 to 0, continued to cancelled)
        sheet.secondaryAction?.onClick()
        sheet.onBack()
        assertEquals(1 to 2, continued to cancelled)
    }

    @Test
    fun the_pq_only_simulation_shows_the_warning_without_part_of() {
        val use = proposal(pq = 0L, orchard = 1_000L).pqSpendUse(PqSpendSimulation.PQ_ONLY)

        assertEquals(PqSpendUse(usesShieldedFunds = false), use)
    }

    @Test
    fun the_shielded_plus_pq_simulation_shows_the_part_of_variant() {
        val use = proposal(pq = 0L).pqSpendUse(PqSpendSimulation.SHIELDED_PLUS_PQ)

        assertEquals(PqSpendUse(usesShieldedFunds = true), use)
    }

    @Test
    fun with_the_simulation_off_the_real_detection_still_decides() {
        assertNull(proposal(pq = 0L).pqSpendUse(PqSpendSimulation.OFF))
        assertEquals(PqSpendUse(usesShieldedFunds = false), proposal(pq = 5_000L).pqSpendUse(PqSpendSimulation.OFF))
    }

    @Test
    fun aPayOrSwapProposalNeverWarnsOnTheReviewScreen() =
        runTest {
            val pq = proposal(pq = 5_000L)
            val destination = WalletAddress.Unified.new(RECIPIENT)
            val swaps =
                listOf(
                    ExactInputSwapTransactionProposal(destination, Zatoshi(1L), Memo(""), pq, mockk(relaxed = true)),
                    ExactOutputSwapTransactionProposal(destination, Zatoshi(1L), Memo(""), pq, mockk(relaxed = true)),
                )

            PqSpendSimulation.entries.forEach { simulation ->
                swaps.forEach { assertNull(it.sendPqSpendUse(simulation)) }
            }
        }

    @Test
    fun aPlainSendStillWarnsOnTheReviewScreen() =
        runTest {
            val send =
                RegularTransactionProposal(
                    destination = WalletAddress.Unified.new(RECIPIENT),
                    amount = Zatoshi(1L),
                    memo = Memo(""),
                    proposal = proposal(pq = 5_000L),
                )

            assertEquals(PqSpendUse(usesShieldedFunds = false), send.sendPqSpendUse(PqSpendSimulation.OFF))
            assertEquals(PqSpendUse(usesShieldedFunds = true), send.sendPqSpendUse(PqSpendSimulation.SHIELDED_PLUS_PQ))
        }

    @Test
    fun theSimulationDrivesTheInputScreenWarningForAnyAccountAndAmount() {
        assertEquals(PqSpendUse(false), pqSpendUseAtInput(PqSpendSimulation.PQ_ONLY, account = null, amount = null))
        assertEquals(
            PqSpendUse(true),
            pqSpendUseAtInput(PqSpendSimulation.SHIELDED_PLUS_PQ, zodl(pq = 0L), Zatoshi(1L))
        )
    }

    @Test
    fun theInputScreenWarningStaysOffWhileCoreCannotSpendPqFunds() {
        val account = zodl(pq = 200_000L, isPqSpendingEnabled = false)

        assertNull(pqSpendUseAtInput(PqSpendSimulation.OFF, account, Zatoshi(10_000_000L)))
    }

    @Test
    fun onceCoreSpendsPqFundsTheInputScreenComparesTheAmountWithTheShieldedFunds() {
        val account = zodl(pq = 200_000L, isPqSpendingEnabled = true)

        assertNull(pqSpendUseAtInput(PqSpendSimulation.OFF, account, Zatoshi(SHIELDED)))
        assertEquals(PqSpendUse(true), pqSpendUseAtInput(PqSpendSimulation.OFF, account, Zatoshi(SHIELDED + 1L)))
        assertNull(pqSpendUseAtInput(PqSpendSimulation.OFF, account, amount = null))
    }

    @Test
    fun withoutShieldedFundsThePqFundsAlonePay() {
        val account = zodl(pq = 200_000L, shielded = 0L, isPqSpendingEnabled = true)

        assertEquals(PqSpendUse(false), pqSpendUseAtInput(PqSpendSimulation.OFF, account, Zatoshi(100_000L)))
    }

    @Test
    fun withoutPqFundsOrForAnotherAccountTypeTheInputScreenDoesNotWarn() {
        assertNull(
            pqSpendUseAtInput(PqSpendSimulation.OFF, zodl(pq = 0L, isPqSpendingEnabled = true), Zatoshi(SHIELDED * 2))
        )
        assertNull(pqSpendUseAtInput(PqSpendSimulation.OFF, mockk<WalletAccount>(), Zatoshi(SHIELDED * 2)))
    }

    private fun zodl(
        pq: Long,
        shielded: Long = SHIELDED,
        isPqSpendingEnabled: Boolean = false
    ) = ZodlAccount(
        sdkAccount = Account.new(AccountUuid.new(ByteArray(ACCOUNT_UUID_SIZE))),
        unifiedAddress = "u",
        transparentAddress = "t",
        saplingAddress = "s",
        orchardBalance = WalletBalance(Zatoshi(shielded), Zatoshi(0), Zatoshi(0)),
        saplingBalance = WalletBalance(Zatoshi(0), Zatoshi(0), Zatoshi(0)),
        ironwoodBalance = WalletBalance(Zatoshi(0), Zatoshi(0), Zatoshi(0)),
        transparentBalance = Zatoshi(0L),
        isSelected = true,
        pqTransparentBalance = PqTransparentBalance(spendable = Zatoshi(pq), pending = Zatoshi(0L)),
        isPqSpendingEnabled = isPqSpendingEnabled,
    )
}

private const val RECIPIENT = "recipient"

private const val SHIELDED = 500_000L

private const val ACCOUNT_UUID_SIZE = 16
