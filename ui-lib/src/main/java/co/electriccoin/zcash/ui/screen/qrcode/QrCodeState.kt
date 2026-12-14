package co.electriccoin.zcash.ui.screen.qrcode

import androidx.annotation.DrawableRes
import cash.z.ecc.android.sdk.model.WalletAddress
import co.electriccoin.zcash.ui.design.component.QrState
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.StyledStringResource

sealed class QrCodeState {
    data object Loading : QrCodeState()

    data class Prepared(
        val title: StringResource,
        val formatterAddress: StyledStringResource,
        val walletAddress: WalletAddress,
        /** A red line under the address, such as the limited-support warning of the PQ Transparent address. */
        val warning: StringResource? = null,
        val onAddressCopy: (String) -> Unit,
        val onQrCodeShare: (String) -> Unit,
        val onBack: () -> Unit,
    ) : QrCodeState() {
        fun toQrState(
            contentDescription: StringResource? = null,
            @DrawableRes centerImageResId: Int? = null
        ) = QrState(
            qrData = walletAddress.address,
            contentDescription = contentDescription,
            centerImage = centerImageResId
        )
    }
}
