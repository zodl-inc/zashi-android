package co.electriccoin.zcash.ui.screen.qrcode.ext

import cash.z.ecc.android.sdk.model.WalletAddress
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.usecase.AccountPqAddress
import co.electriccoin.zcash.ui.screen.receive.ReceiveAddressType

/** [pqAddress] is used only for [ReceiveAddressType.PqTransparent], and only when it belongs to this account. */
internal suspend fun WalletAccount.fromReceiveAddressType(
    receiveAddressType: ReceiveAddressType,
    pqAddress: AccountPqAddress?
): WalletAddress? =
    when (receiveAddressType) {
        ReceiveAddressType.Unified -> WalletAddress.Unified.new(unifiedAddress)
        ReceiveAddressType.Sapling -> saplingAddress?.let { WalletAddress.Sapling.new(it) }
        ReceiveAddressType.Transparent -> WalletAddress.Transparent.new(transparentAddress)
        ReceiveAddressType.PqTransparent -> pqAddress?.addressOf(this)?.let { WalletAddress.PqTransparent.new(it) }
    }
