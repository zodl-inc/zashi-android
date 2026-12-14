package co.electriccoin.zcash.ui.screen.send.model

import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.type.AddressType
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.PqRecipientRefusal
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.isBelowPqTransparentMinimum
import co.electriccoin.zcash.ui.common.model.pqRecipientRefusal
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes

/**
 * The error shown under the address field for this recipient when sending from [account], or null when
 * the address is empty or can be sent to.
 *
 * An invalid address is always an error. A TEX address is an error only for a Ledger or Keystone
 * account, which cannot sign the ephemeral transparent hop a TEX payment needs; other accounts can
 * send to it. A PQ-only address is an error on mainnet ([isMainnet]) and for a Ledger or Keystone account
 * (see [pqRefusal]).
 */
internal fun RecipientAddressState.error(
    account: WalletAccount,
    isMainnet: Boolean
): StringResource? =
    when {
        address.isEmpty() -> {
            null
        }

        type is AddressType.Invalid -> {
            stringRes(R.string.send_error_invalidAddress)
        }

        type == AddressType.Tex && account is LedgerAccount -> {
            stringRes(R.string.send_error_ledgerTexAddress)
        }

        type == AddressType.Tex && account is KeystoneAccount -> {
            stringRes(R.string.send_error_keystoneTexAddress)
        }

        else -> {
            pqRefusal(account, isMainnet)?.let {
                when (it) {
                    PqRecipientRefusal.MAINNET -> stringRes(R.string.send_error_pqAddressMainnet)
                    PqRecipientRefusal.LEDGER -> stringRes(R.string.send_error_ledgerPqAddress)
                    PqRecipientRefusal.KEYSTONE -> stringRes(R.string.send_error_keystonePqAddress)
                }
            }
        }
    }

/**
 * Why this recipient cannot be paid from [account], when it is a PQ-only address that cannot be ([pqRecipientRefusal]);
 * null for any other recipient. Review stays off while it is non-null.
 */
internal fun RecipientAddressState.pqRefusal(
    account: WalletAccount,
    isMainnet: Boolean
): PqRecipientRefusal? = if (isPqTransparent) pqRecipientRefusal(account, isMainnet) else null

/**
 * Whether the post-quantum rules let this recipient be sent [amount] from [account]: a PQ-only recipient must not be
 * refused ([pqRefusal]) and must be sent at least [co.electriccoin.zcash.ui.common.model.PQ_TRANSPARENT_MIN_ZATOSHI].
 * Always true for any other recipient.
 */
internal fun RecipientAddressState.allowsPqSend(
    account: WalletAccount,
    isMainnet: Boolean,
    amount: Zatoshi
): Boolean = pqRefusal(account, isMainnet) == null && !isBelowPqTransparentMinimum(isPqTransparent, amount)
