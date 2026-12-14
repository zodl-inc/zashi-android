package co.electriccoin.zcash.ui.screen.send

import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.Memo
import cash.z.ecc.android.sdk.model.WalletAddress
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.model.ZecSend
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.datasource.TransactionProposalNotCreatedException
import co.electriccoin.zcash.ui.common.model.PQ_TRANSPARENT_MIN_ZATOSHI
import co.electriccoin.zcash.ui.common.model.PqRecipientRefusal
import co.electriccoin.zcash.ui.common.model.PqRecipientRefusedException
import co.electriccoin.zcash.ui.common.usecase.CreateProposalUseCase
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.screen.send.model.AmountState
import co.electriccoin.zcash.ui.screen.send.model.SendStage
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * A proposal refused because of its recipient lands on the failure stage with user copy instead of the raw developer
 * text: a refused PQ-only recipient by its refusal, and an amount the SDK finds invalid with the PQ minimum for a
 * PQ-only recipient (a fiat amount floored to 0 ZEC included) and the general invalid-amount copy otherwise. Runs
 * under Robolectric because a failure is logged via `Twig`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SendViewModelRecipientRefusalTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun aRefusedPqOnlyRecipientShowsTheCopyOfItsRefusal() =
        runTest {
            val expected =
                mapOf(
                    PqRecipientRefusal.MAINNET to R.string.send_error_pqAddressMainnet,
                    PqRecipientRefusal.LEDGER to R.string.send_error_ledgerPqAddress,
                    PqRecipientRefusal.KEYSTONE to R.string.send_error_keystonePqAddress,
                )

            expected.forEach { (refusal, copy) ->
                val failure =
                    failureOf(
                        TransactionProposalNotCreatedException(PqRecipientRefusedException(refusal)),
                        pqSend()
                    )

                assertEquals(copy, failure.reason.byResource().resource)
            }
        }

    @Test
    fun anInvalidAmountToAPqOnlyRecipientShowsTheMinimumAmount() =
        runTest {
            val failure = failureOf(TransactionProposalNotCreatedException(invalidAmount()), pqSend())

            val reason = failure.reason.byResource()
            assertEquals(R.string.send_error_pqMinimumAmount, reason.resource)
            assertEquals(
                Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI),
                assertIs<StringResource.ByZatoshi>(reason.args.single()).zatoshi
            )
        }

    @Test
    fun anInvalidAmountToAnyOtherRecipientShowsTheGeneralInvalidAmountCopy() =
        runTest {
            val send = ZecSend(WalletAddress.Transparent.new(ADDRESS), Zatoshi(0L), Memo(""), null)

            val failure = failureOf(TransactionProposalNotCreatedException(invalidAmount()), send)

            assertEquals(R.string.send_error_invalidAmount, failure.reason.byResource().resource)
        }

    @Test
    fun anyOtherFailureKeepsTheRawTextWithoutCopy() =
        runTest {
            val failure = failureOf(IllegalStateException("boom"), pqSend())

            assertEquals("boom", failure.error)
            assertNull(failure.reason)
        }

    private fun invalidAmount() = TransactionEncoderException.ProposalInvalidAmountException(RuntimeException("raw"))

    private suspend fun pqSend() = ZecSend(WalletAddress.PqTransparent.new(ADDRESS), Zatoshi(0L), Memo(""), null)

    private fun StringResource?.byResource(): StringResource.ByResource = assertIs<StringResource.ByResource>(this)

    private fun TestScope.failureOf(error: Exception, send: ZecSend): SendStage.SendFailure {
        val stages = mutableListOf<SendStage>()
        val vm =
            SendViewModel(
                exchangeRateRepository = mockk(relaxed = true),
                observeContactByAddress = mockk(relaxed = true),
                observeContactPicked = mockk(relaxed = true),
                createProposal =
                    mockk<CreateProposalUseCase> {
                        coEvery { this@mockk.invoke(any(), any()) } throws error
                    },
                observeWalletAccounts = mockk(relaxed = true),
                getSelectedWalletAccount = mockk(relaxed = true),
                getMaxSendAmount = mockk(relaxed = true),
                navigateToSelectRecipient = mockk(relaxed = true),
                navigationRouter = mockk<NavigationRouter>(relaxed = true),
                signerCapabilitiesProvider = mockk(relaxed = true),
            )

        vm.onCreateZecSendClick(send, mockk<AmountState>(relaxed = true)) { stages += it }
        runCurrent()
        return assertIs<SendStage.SendFailure>(stages.single())
    }
}

private const val ADDRESS = "address"
