package co.electriccoin.zcash.ui.screen.send.model

import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.type.AddressType
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.PQ_TRANSPARENT_MIN_ZATOSHI
import co.electriccoin.zcash.ui.common.model.PqRecipientRefusal
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.design.util.StringResource
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A hardware wallet cannot send to a TEX address, so the address field says so; software accounts can, and
 * an invalid address keeps its own error for every account. A PQ-only address is refused on mainnet for every
 * account and for a hardware wallet on testnet; a software account can send to it on testnet.
 */
class RecipientAddressErrorTest {
    private val ledger = mockk<LedgerAccount>()
    private val keystone = mockk<KeystoneAccount>()
    private val software = mockk<ZodlAccount>()

    @Test
    fun aLedgerAccountIsToldItCannotSendToTex() {
        assertEquals(R.string.send_error_ledgerTexAddress, tex().error(ledger, TESTNET).resourceId())
    }

    @Test
    fun aKeystoneAccountIsToldItCannotSendToTex() {
        assertEquals(R.string.send_error_keystoneTexAddress, tex().error(keystone, TESTNET).resourceId())
    }

    @Test
    fun aSoftwareAccountCanSendToTex() {
        assertNull(tex().error(software, TESTNET))
    }

    @Test
    fun aLedgerAccountHasNoErrorForOtherValidAddresses() {
        listOf(AddressType.Transparent, AddressType.Unified, AddressType.Shielded).forEach { type ->
            assertNull(RecipientAddressState.new(ADDRESS, type).error(ledger, TESTNET), type.toString())
        }
    }

    @Test
    fun anInvalidAddressKeepsItsErrorForEveryAccount() {
        listOf(ledger, keystone, software).forEach { account ->
            assertEquals(
                R.string.send_error_invalidAddress,
                RecipientAddressState.new(ADDRESS, AddressType.Invalid("bad")).error(account, TESTNET).resourceId()
            )
        }
    }

    @Test
    fun anEmptyOrUncheckedAddressHasNoError() {
        assertNull(RecipientAddressState.new("", AddressType.Invalid("empty")).error(ledger, TESTNET))
        assertNull(RecipientAddressState.new("", AddressType.Tex).error(ledger, TESTNET))
        assertNull(RecipientAddressState.new(ADDRESS, null).error(ledger, TESTNET))
    }

    @Test
    fun aSoftwareAccountCanSendToAPqOnlyAddressOnTestnet() {
        assertNull(pq().error(software, TESTNET))
        assertNull(pq().pqRefusal(software, TESTNET))
    }

    @Test
    fun aLedgerAccountIsToldItCannotSendToAPqOnlyAddress() {
        assertEquals(R.string.send_error_ledgerPqAddress, pq().error(ledger, TESTNET).resourceId())
        assertEquals(PqRecipientRefusal.LEDGER, pq().pqRefusal(ledger, TESTNET))
    }

    @Test
    fun aKeystoneAccountIsToldItCannotSendToAPqOnlyAddress() {
        assertEquals(R.string.send_error_keystonePqAddress, pq().error(keystone, TESTNET).resourceId())
        assertEquals(PqRecipientRefusal.KEYSTONE, pq().pqRefusal(keystone, TESTNET))
    }

    @Test
    fun aPqOnlyAddressIsRefusedOnMainnetForEveryAccount() {
        listOf(ledger, keystone, software).forEach { account ->
            assertEquals(R.string.send_error_pqAddressMainnet, pq().error(account, MAINNET).resourceId())
            assertEquals(PqRecipientRefusal.MAINNET, pq().pqRefusal(account, MAINNET))
        }
    }

    @Test
    fun anOrdinaryUnifiedAddressIsUnaffectedOnMainnet() {
        val unified = RecipientAddressState.new(ADDRESS, AddressType.Unified)
        listOf(ledger, keystone, software).forEach { account ->
            assertNull(unified.error(account, MAINNET))
            assertNull(unified.pqRefusal(account, MAINNET))
            assertTrue(unified.allowsPqSend(account, MAINNET, Zatoshi(0L)))
        }
    }

    @Test
    fun aPqOnlyAddressNeedsAtLeastTheMinimumAmount() {
        assertFalse(pq().allowsPqSend(software, TESTNET, Zatoshi(0L)))
        assertFalse(pq().allowsPqSend(software, TESTNET, Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI - 1)))
        assertTrue(pq().allowsPqSend(software, TESTNET, Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI)))
    }

    @Test
    fun aRefusedPqOnlyAddressIsNotSendableWhateverTheAmount() {
        assertFalse(pq().allowsPqSend(ledger, TESTNET, Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI)))
        assertFalse(pq().allowsPqSend(software, MAINNET, Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI)))
    }

    private fun tex() = RecipientAddressState.new(ADDRESS, AddressType.Tex)

    private fun pq() = RecipientAddressState.new(ADDRESS, AddressType.Unified, isPqTransparent = true)

    private fun StringResource?.resourceId(): Int = (this as StringResource.ByResource).resource

    private companion object {
        const val ADDRESS = "address"
        const val MAINNET = true
        const val TESTNET = false
    }
}
