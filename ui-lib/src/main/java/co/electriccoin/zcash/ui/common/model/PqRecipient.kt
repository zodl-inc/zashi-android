package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.model.WalletAddress
import cash.z.ecc.android.sdk.model.Zatoshi

/**
 * The smallest amount a payment to a PQ-only recipient (one paid through a post-quantum ZIP 333 output, see
 * [cash.z.ecc.android.sdk.Synchronizer.isPqTransparentAddress]) can carry: the post-quantum dust threshold of ZIP 273.
 * The SDK refuses a smaller one with `ProposalInvalidAmountException`.
 */
const val PQ_TRANSPARENT_MIN_ZATOSHI = 57L

/**
 * Whether [amount] is too small to be paid to a PQ-only recipient. Always false for any other recipient.
 */
fun isBelowPqTransparentMinimum(isPqTransparent: Boolean, amount: Zatoshi): Boolean =
    isPqTransparent && amount.value < PQ_TRANSPARENT_MIN_ZATOSHI

/**
 * Why a PQ-only recipient cannot be paid from an account.
 */
enum class PqRecipientRefusal {
    /**
     * Refused on mainnet for now: the post-quantum receivers of ZIP 333 are provisional, and the recipient's wallet
     * cannot see or spend the funds until upstream post-quantum wallet support lands.
     */
    MAINNET,

    /** A Ledger account cannot pay a post-quantum output yet (zcash/librustzcash#3540). */
    LEDGER,

    /** A Keystone account cannot pay a post-quantum output yet (zcash/librustzcash#3540). */
    KEYSTONE
}

/**
 * Why [account] cannot pay a PQ-only recipient, or null when it can. Mainnet wins over the account kind, as no account
 * can pay one there.
 */
fun pqRecipientRefusal(account: WalletAccount, isMainnet: Boolean): PqRecipientRefusal? =
    when {
        isMainnet -> PqRecipientRefusal.MAINNET
        account is LedgerAccount -> PqRecipientRefusal.LEDGER
        account is KeystoneAccount -> PqRecipientRefusal.KEYSTONE
        else -> null
    }

/**
 * A proposal paying a PQ-only recipient was refused before the SDK was asked, for [refusal].
 */
class PqRecipientRefusedException(
    val refusal: PqRecipientRefusal
) : IllegalArgumentException("A PQ-only recipient cannot be paid: $refusal")

/**
 * Whether a payment to this address goes to a transparent-like output, which carries no memo: a transparent address
 * or a PQ-only one.
 */
fun WalletAddress.isTransparentLike(): Boolean =
    this is WalletAddress.Transparent || this is WalletAddress.PqTransparent
