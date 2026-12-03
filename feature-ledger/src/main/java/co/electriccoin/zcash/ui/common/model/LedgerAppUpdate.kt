package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.ledger.LedgerAppVersion

/**
 * Whether to suggest updating the Zcash app: its version is known and predates the one that shows
 * the whole unified address the user entered (Zcash app 3.11.0, see
 * [LedgerAppVersion.supportsUserAddressExtension]). An unknown version suggests nothing.
 *
 * The suggestion never blocks signing: an older app still signs, and shows only the receiver paid.
 */
internal val LedgerAppVersion?.isAppUpdateSuggested: Boolean
    get() = this != null && !supportsUserAddressExtension
