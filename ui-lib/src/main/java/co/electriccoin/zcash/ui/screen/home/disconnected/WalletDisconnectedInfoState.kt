package co.electriccoin.zcash.ui.screen.home.disconnected

import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ModalBottomSheetState
import co.electriccoin.zcash.ui.design.util.StringResource

data class WalletDisconnectedInfoState(
    val title: StringResource,
    val message: StringResource,
    /** Shown only for a server that doesn't answer while Tor is on. */
    val torMessage: StringResource?,
    val primaryButton: ButtonState,
    val secondaryButton: ButtonState?,
    override val onBack: () -> Unit,
) : ModalBottomSheetState
