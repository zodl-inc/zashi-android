package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.exception.TransactionEncoderException
import cash.z.ecc.android.sdk.model.WalletAddress
import cash.z.ecc.android.sdk.model.Zatoshi
import cash.z.ecc.android.sdk.type.AddressType
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.stringRes

/**
 * The smallest amount a payment to a PQ-only recipient (one paid through a post-quantum ZIP 333 output, see
 * [cash.z.ecc.android.sdk.Synchronizer.isPqTransparentAddress]) can carry: the post-quantum dust threshold of ZIP 273.
 * The SDK refuses a smaller one with `ProposalInvalidAmountException`.
 */
const val PQ_TRANSPARENT_MIN_ZATOSHI = 57L

/**
 * The error telling the user to send a PQ-only recipient at least [PQ_TRANSPARENT_MIN_ZATOSHI].
 */
fun pqMinimumAmountMessage(): StringResource =
    stringRes(R.string.send_error_pqMinimumAmount, stringRes(Zatoshi(PQ_TRANSPARENT_MIN_ZATOSHI)))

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
 * The error shown for this refusal.
 */
fun PqRecipientRefusal.errorMessage(): StringResource =
    when (this) {
        PqRecipientRefusal.MAINNET -> stringRes(R.string.send_error_pqAddressMainnet)
        PqRecipientRefusal.LEDGER -> stringRes(R.string.send_error_ledgerPqAddress)
        PqRecipientRefusal.KEYSTONE -> stringRes(R.string.send_error_keystonePqAddress)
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

/**
 * The typed [WalletAddress] of [address], whose type is [type], or null for an invalid one. A unified address that is
 * PQ-only ([Synchronizer.isPqTransparentAddress]) becomes a [WalletAddress.PqTransparent], so it is refused and
 * reviewed as the transparent-like recipient it is.
 */
suspend fun Synchronizer.walletAddressOf(address: String, type: AddressType): WalletAddress? =
    when (type) {
        AddressType.Shielded -> WalletAddress.Sapling.new(address)
        AddressType.Tex -> WalletAddress.Tex.new(address)
        AddressType.Transparent -> WalletAddress.Transparent.new(address)
        AddressType.Unified -> unifiedOrPqTransparent(address)
        is AddressType.Invalid -> null
    }

/**
 * The typed [WalletAddress] of [address] after validating it, or null for an invalid one.
 */
suspend fun Synchronizer.walletAddressOf(address: String): WalletAddress? =
    walletAddressOf(address, validateAddress(address))

private suspend fun Synchronizer.unifiedOrPqTransparent(address: String): WalletAddress =
    if (isPqTransparentAddress(address)) {
        WalletAddress.PqTransparent.new(address)
    } else {
        WalletAddress.Unified.new(address)
    }

/**
 * The error to show for a proposal refused because of its recipient, or null for any other failure. It looks at this
 * exception and its whole chain of causes: a [PqRecipientRefusedException] gets the copy of its refusal, and the SDK's
 * [TransactionEncoderException.ProposalInvalidAmountException] gets the PQ minimum amount when [isPqRecipient], else
 * the general invalid-amount copy (a zero payment to a transparent-only recipient). A chain that loops back on itself
 * ends the walk.
 */
fun Throwable.recipientRefusalMessage(isPqRecipient: Boolean): StringResource? {
    val chain = causeChain().toList()
    val refusal = chain.firstNotNullOfOrNull { (it as? PqRecipientRefusedException)?.refusal }
    return when {
        refusal != null -> refusal.errorMessage()
        chain.none { it is TransactionEncoderException.ProposalInvalidAmountException } -> null
        isPqRecipient -> pqMinimumAmountMessage()
        else -> stringRes(R.string.send_error_invalidAmount)
    }
}
