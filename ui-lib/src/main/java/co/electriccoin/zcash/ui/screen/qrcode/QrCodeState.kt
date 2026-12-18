package co.electriccoin.zcash.ui.screen.qrcode

import androidx.annotation.DrawableRes
import cash.z.ecc.android.sdk.model.WalletAddress
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.QrState
import co.electriccoin.zcash.ui.design.util.ImageResource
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
        /** The privacy badge under the QR: maximum privacy for shielded addresses, low privacy for transparent ones. */
        val badgeText: StringResource,
        /**
         * Drawn in the privacy badge in the badge's text colour in place of the address type's own icon: the outlined
         * alert of the PQ Transparent address. Null keeps the address type's icon.
         */
        val badgeIcon: ImageResource.ByDrawable? = null,
        /** Above [copyButton]. For the PQ Transparent address it is a text button and Copy is the primary one. */
        val shareButton: ButtonState,
        val copyButton: ButtonState,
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
