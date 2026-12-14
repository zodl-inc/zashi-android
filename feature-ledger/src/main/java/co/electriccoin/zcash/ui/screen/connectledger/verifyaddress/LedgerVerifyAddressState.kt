package co.electriccoin.zcash.ui.screen.connectledger.verifyaddress

import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ButtonStyle
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.connectledger.common.LedgerErrorSheetState

data class LedgerVerifyAddressState(
    val title: StringResource,
    val message: StringResource,
    val addressLabel: StringResource,
    /**
     * The address the user compares with the Ledger's screen, in full: the one derived from the
     * exported viewing key, never the device's reply. Null until it is derived.
     */
    val address: StringResource?,
    val transparentAddressLabel: StringResource,
    /**
     * The transparent address the device shows next to [address], in full, when the app can derive
     * it; null otherwise.
     */
    val transparentAddress: StringResource?,
    /**
     * Whether the device is being asked to show the address; the page then shows the waiting
     * indicator.
     */
    val isWaitingForDevice: Boolean,
    /**
     * Shown once the device approved the address: continue only if the address appeared on the
     * Ledger's own screen.
     */
    val confirmMessage: StringResource?,
    val primaryButton: ButtonState,
    val secondaryButton: ButtonState?,
    val errorSheet: LedgerErrorSheetState?,
    val permissionRequestNonce: Int,
    val enableBluetoothRequestNonce: Int,
    val onBack: () -> Unit,
) {
    companion object {
        private const val PREVIEW_ADDRESS =
            "u1l9f0l4348negsncgr9pxd9d3qaxagmqv3lnexcplmufpq7muffvfaue6ksevfvd7wrz7xrvn95rc5zjtn7ugkm" +
                "gh5rnxswmcj30y0pw52pn0zjvy38rn2esfgve64rj5pcmazxgpyuj"

        val previewWaiting =
            LedgerVerifyAddressState(
                title = stringRes("Check the Address on Your Ledger"),
                message =
                    stringRes(
                        "Your Ledger is showing the addresses below. Check every character, then approve " +
                            "them on your Ledger."
                    ),
                addressLabel = stringRes("Shielded address"),
                address = stringRes(PREVIEW_ADDRESS),
                transparentAddressLabel = stringRes("Transparent address"),
                transparentAddress = stringRes("t1XVXWCvpMgBvUaed4XDqWtgQgJSu1Ghz7F"),
                isWaitingForDevice = true,
                confirmMessage = null,
                primaryButton = ButtonState(stringRes("The Addresses Match"), isEnabled = false),
                secondaryButton = ButtonState(stringRes("They Don’t Match"), style = ButtonStyle.SECONDARY),
                errorSheet = null,
                permissionRequestNonce = 0,
                enableBluetoothRequestNonce = 0,
                onBack = {},
            )

        val previewApproved =
            previewWaiting.copy(
                isWaitingForDevice = false,
                confirmMessage =
                    stringRes(
                        "Continue only if these exact addresses appeared on your Ledger’s screen. If your " +
                            "Ledger showed nothing, or something different, tap They Don’t Match."
                    ),
                primaryButton = ButtonState(stringRes("The Addresses Match")),
            )

        val previewError =
            previewWaiting.copy(
                isWaitingForDevice = false,
                primaryButton = ButtonState(stringRes("Try Again")),
                secondaryButton = null,
                errorSheet = LedgerErrorSheetState.preview,
            )
    }
}
