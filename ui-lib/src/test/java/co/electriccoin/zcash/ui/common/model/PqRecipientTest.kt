package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.WalletAddress
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.type.AddressType
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.datasource.TransactionProposalNotCreatedException
import co.electriccoin.zcash.ui.common.wallet.ExchangeRateState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.screen.send.model.AmountState
import co.electriccoin.zcash.ui.screen.send.model.RecipientAddressState
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The rules for a PQ-only recipient (a unified address paid through a post-quantum ZIP 333 output): it is
 * transparent-like (no memo, no zero amount), needs at least the post-quantum dust threshold, and is refused on
 * mainnet and from hardware-wallet accounts.
 */
class PqRecipientTest {
    @Test
    fun noAccountCanPayAPqOnlyRecipientOnMainnet() {
        listOf(mockk<ZodlAccount>(), mockk<LedgerAccount>(), mockk<KeystoneAccount>()).forEach {
            assertEquals(PqRecipientRefusal.MAINNET, pqRecipientRefusal(it, isMainnet = true))
        }
    }

    @Test
    fun onTestnetOnlyHardwareWalletAccountsAreRefused() {
        assertNull(pqRecipientRefusal(mockk<ZodlAccount>(), isMainnet = false))
        assertEquals(PqRecipientRefusal.LEDGER, pqRecipientRefusal(mockk<LedgerAccount>(), isMainnet = false))
        assertEquals(PqRecipientRefusal.KEYSTONE, pqRecipientRefusal(mockk<KeystoneAccount>(), isMainnet = false))
    }

    @Test
    fun theMinimumAppliesOnlyToAPqOnlyRecipient() {
        assertTrue(isBelowPqTransparentMinimum(isPqTransparent = true, Zatoshi(0L)))
        assertTrue(isBelowPqTransparentMinimum(isPqTransparent = true, Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI - 1)))
        assertFalse(isBelowPqTransparentMinimum(isPqTransparent = true, Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI)))
        assertFalse(isBelowPqTransparentMinimum(isPqTransparent = false, Zatoshi(1L)))
    }

    @Test
    fun aPqOnlyRecipientIsTransparentLikeButAnOrdinaryUnifiedOneIsNot() {
        assertTrue(RecipientAddressState.new(ADDRESS, AddressType.Unified, isPqTransparent = true).isTransparentLike)
        assertFalse(RecipientAddressState.new(ADDRESS, AddressType.Unified).isTransparentLike)
    }

    @Test
    fun aZeroAmountToAPqOnlyRecipientIsInvalidButAnOrdinaryUnifiedOneAllowsIt() {
        val pq = RecipientAddressState.new(ADDRESS, AddressType.Unified, isPqTransparent = true)
        val unified = RecipientAddressState.new(ADDRESS, AddressType.Unified)

        assertIs<AmountState.Invalid>(zeroAmountFor(pq))
        assertIs<AmountState.Valid>(zeroAmountFor(unified))
    }

    @Test
    fun aPqTransparentDestinationIsTransparentLike() =
        runTest {
            assertTrue(WalletAddress.PqTransparent.new(ADDRESS).isTransparentLike())
            assertTrue(WalletAddress.Transparent.new(ADDRESS).isTransparentLike())
            assertFalse(WalletAddress.Unified.new(ADDRESS).isTransparentLike())
            assertFalse(WalletAddress.Tex.new(ADDRESS).isTransparentLike())
        }

    @Test
    fun aPqOnlyUnifiedAddressResolvesToAPqTransparentDestination() =
        runTest {
            val synchronizer =
                mockk<Synchronizer> {
                    coEvery { isPqTransparentAddress(ADDRESS) } returns true
                    coEvery { isPqTransparentAddress(OTHER) } returns false
                }

            assertIs<WalletAddress.PqTransparent>(synchronizer.walletAddressOf(ADDRESS, AddressType.Unified))
            assertIs<WalletAddress.Unified>(synchronizer.walletAddressOf(OTHER, AddressType.Unified))
            assertIs<WalletAddress.Sapling>(synchronizer.walletAddressOf(ADDRESS, AddressType.Shielded))
            assertIs<WalletAddress.Transparent>(synchronizer.walletAddressOf(ADDRESS, AddressType.Transparent))
            assertIs<WalletAddress.Tex>(synchronizer.walletAddressOf(ADDRESS, AddressType.Tex))
            assertNull(synchronizer.walletAddressOf(ADDRESS, AddressType.Invalid("bad")))
        }

    @Test
    fun eachRefusalHasItsOwnCopy() {
        assertEquals(R.string.send_error_pqAddressMainnet, PqRecipientRefusal.MAINNET.errorMessage().resourceId())
        assertEquals(R.string.send_error_ledgerPqAddress, PqRecipientRefusal.LEDGER.errorMessage().resourceId())
        assertEquals(R.string.send_error_keystonePqAddress, PqRecipientRefusal.KEYSTONE.errorMessage().resourceId())
    }

    @Test
    fun aRefusalGetsItsCopyHoweverDeeplyItIsWrapped() {
        PqRecipientRefusal.entries.forEach { refusal ->
            val expected = refusal.errorMessage().resourceId()
            val refused = PqRecipientRefusedException(refusal)

            assertEquals(expected, refused.recipientRefusalMessage(isPqRecipient = false).resourceId())
            assertEquals(
                expected,
                TransactionProposalNotCreatedException(IllegalStateException(refused))
                    .recipientRefusalMessage(isPqRecipient = true)
                    .resourceId()
            )
        }
    }

    @Test
    fun anInvalidAmountToAPqOnlyRecipientGetsTheMinimumAmount() {
        val message = assertIs<StringResource.ByResource>(invalidAmount().recipientRefusalMessage(isPqRecipient = true))

        assertEquals(R.string.send_error_pqMinimumAmount, message.resource)
        assertEquals(
            Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI),
            assertIs<StringResource.ByZatoshi>(message.args.single()).zatoshi
        )
    }

    @Test
    fun anInvalidAmountToAnyOtherRecipientGetsTheGeneralInvalidAmountCopy() {
        assertEquals(
            R.string.send_error_invalidAmount,
            invalidAmount().recipientRefusalMessage(isPqRecipient = false).resourceId()
        )
    }

    @Test
    fun anUnrelatedFailureGetsNoRecipientCopy() {
        assertNull(IllegalStateException("boom").recipientRefusalMessage(isPqRecipient = true))
    }

    private fun invalidAmount() =
        TransactionProposalNotCreatedException(
            TransactionEncoderException.ProposalInvalidAmountException(RuntimeException("raw"))
        )

    private fun StringResource?.resourceId(): Int = assertIs<StringResource.ByResource>(this).resource

    private fun zeroAmountFor(recipient: RecipientAddressState) =
        AmountState.newFromZec(
            value = "0",
            fiatValue = "",
            isTransparentOrTextRecipient = recipient.isTransparentLike,
            exchangeRateState = ExchangeRateState.OptedOut
        )
}

private const val ADDRESS = "address"

private const val OTHER = "other"
