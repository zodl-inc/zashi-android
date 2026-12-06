package co.electriccoin.zcash.ui.screen.send.model

import cash.z.ecc.android.sdk.type.AddressType
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.design.util.StringResource
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A hardware wallet cannot send to a TEX address, so the address field says so; software accounts can, and
 * an invalid address keeps its own error for every account.
 */
class RecipientAddressErrorTest {
    private val ledger = mockk<LedgerAccount>()
    private val keystone = mockk<KeystoneAccount>()
    private val software = mockk<ZodlAccount>()

    @Test
    fun aLedgerAccountIsToldItCannotSendToTex() {
        assertEquals(R.string.send_error_ledgerTexAddress, tex().error(ledger).resourceId())
    }

    @Test
    fun aKeystoneAccountIsToldItCannotSendToTex() {
        assertEquals(R.string.send_error_keystoneTexAddress, tex().error(keystone).resourceId())
    }

    @Test
    fun aSoftwareAccountCanSendToTex() {
        assertNull(tex().error(software))
    }

    @Test
    fun aLedgerAccountHasNoErrorForOtherValidAddresses() {
        listOf(AddressType.Transparent, AddressType.Unified, AddressType.Shielded).forEach { type ->
            assertNull(RecipientAddressState.new(ADDRESS, type).error(ledger), type.toString())
        }
    }

    @Test
    fun anInvalidAddressKeepsItsErrorForEveryAccount() {
        listOf(ledger, keystone, software).forEach { account ->
            assertEquals(
                R.string.send_error_invalidAddress,
                RecipientAddressState.new(ADDRESS, AddressType.Invalid("bad")).error(account).resourceId()
            )
        }
    }

    @Test
    fun anEmptyOrUncheckedAddressHasNoError() {
        assertNull(RecipientAddressState.new("", AddressType.Invalid("empty")).error(ledger))
        assertNull(RecipientAddressState.new("", AddressType.Tex).error(ledger))
        assertNull(RecipientAddressState.new(ADDRESS, null).error(ledger))
    }

    private fun tex() = RecipientAddressState.new(ADDRESS, AddressType.Tex)

    private fun StringResource?.resourceId(): Int = (this as StringResource.ByResource).resource

    private companion object {
        const val ADDRESS = "address"
    }
}
