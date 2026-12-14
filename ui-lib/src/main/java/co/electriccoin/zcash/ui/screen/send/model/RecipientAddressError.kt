package co.electriccoin.zcash.ui.screen.send.model

import cash.z.ecc.android.sdk.type.AddressType
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes

/**
 * The error shown under the address field for this recipient when sending from [account], or null when
 * the address is empty or can be sent to.
 *
 * An invalid address is always an error. A TEX address is an error only for a Ledger or Keystone
 * account, which cannot sign the ephemeral transparent hop a TEX payment needs; other accounts can
 * send to it.
 */
internal fun RecipientAddressState.error(account: WalletAccount): StringResource? =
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
            null
        }
    }
