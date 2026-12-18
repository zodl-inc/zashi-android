package co.electriccoin.zcash.ui.screen.transactionprogress

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.MaxTooManyNotesSheetState
import co.electriccoin.zcash.ui.design.component.QuantumSafeMedallionStyle
import co.electriccoin.zcash.ui.design.util.ImageResource
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.StyledStringResource

data class TransactionProgressState(
    val background: Background?,
    val image: ImageResource,
    val title: StringResource,
    val subtitle: StyledStringResource,
    val middleButton: ButtonState?,
    val primaryButton: ButtonState?,
    val secondaryButton: ButtonState?,
    val onBack: () -> Unit,
    val transactionIds: List<StringResource>? = null,
    val showAppBar: Boolean = false,
    val sheet: MaxTooManyNotesSheetState? = null,
    /**
     * Only the PQ migration success sets this: the small label, big amount and card of detail rows that replace the
     * title and subtitle. Every other progress screen keeps its title and subtitle.
     */
    val receipt: TransactionReceiptState? = null,
    /**
     * Only the PQ migration's Moving screen sets this: its content is centered in the screen like the design, instead
     * of starting at the 45% line the other progress screens use.
     */
    val isContentCentered: Boolean = false,
    /**
     * Only the PQ migration's Moving and Moved screens set this: the Quantum Safe animation shown instead of [image].
     */
    val medallion: QuantumSafeMedallionStyle? = null,
) {
    enum class Background { SUCCESS, PENDING, ERROR }
}

/** A finished transaction as a receipt: [label] over a big [amount] and a card of [rows] (label to value). */
data class TransactionReceiptState(
    val label: StringResource,
    val amount: Zatoshi,
    val rows: List<Pair<StringResource, StringResource>>,
)
