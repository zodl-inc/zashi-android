package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.ledger.LedgerAppVersion
import io.mockk.every
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The suggestion to update the Zcash app appears exactly when the connected app is known to predate
 * the one that shows the whole recipient address, and never for a version that could not be read.
 *
 * [LedgerAppVersion] has an internal constructor in the SDK, so the tests stub instances.
 */
class LedgerAppUpdateTest {
    @Test
    fun anAppThatDoesNotShowTheWholeAddressSuggestsAnUpdate() {
        assertTrue(version(supportsUserAddressExtension = false).isAppUpdateSuggested)
    }

    @Test
    fun anAppThatShowsTheWholeAddressSuggestsNothing() {
        assertFalse(version(supportsUserAddressExtension = true).isAppUpdateSuggested)
    }

    @Test
    fun anUnknownVersionSuggestsNothing() {
        assertFalse((null as LedgerAppVersion?).isAppUpdateSuggested)
    }

    private fun version(supportsUserAddressExtension: Boolean) =
        mockk<LedgerAppVersion> {
            every { this@mockk.supportsUserAddressExtension } returns supportsUserAddressExtension
        }
}
