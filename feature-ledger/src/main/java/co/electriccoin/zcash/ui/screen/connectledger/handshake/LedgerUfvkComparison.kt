package co.electriccoin.zcash.ui.screen.connectledger.handshake

/**
 * The paired account's unified full viewing key, shown whole after pairing with the beginning and
 * end the user compares against the Ledger emphasised.
 *
 * Why the key and not an address: the Zcash app always shows the UFVK when it exports a key, and
 * an address derived here would not match the device's receive screen once the account has
 * history. The app (v3.11.2, `ui_display_fvk`) shortens the key to start + " ... " + end:
 * Flex/Stax show 63 and 69 characters, Apex P 60 and 65, Nano S+/X 72 and 72 across rows. The
 * emphasised [head] and [tail] are the smallest of those, the part every model shows.
 */
data class LedgerUfvkComparison(
    val ufvk: String,
) {
    /**
     * A key too short to have a part between [head] and [tail] is emphasised whole, as [head].
     */
    private val hasMiddle: Boolean = ufvk.length > HEAD_LENGTH + TAIL_LENGTH

    /** Where the emphasised beginning ends (exclusive). */
    private val headEnd: Int = if (hasMiddle) HEAD_LENGTH else ufvk.length

    /** Where the emphasised end starts; [ufvk]'s length, an empty tail, when [head] holds it all. */
    private val tailStart: Int = if (hasMiddle) ufvk.length - TAIL_LENGTH else ufvk.length

    /** The emphasised beginning: what the device shows on every model. */
    val head: String get() = ufvk.substring(0, headEnd)

    /** The part between [head] and [tail], which some devices leave out. */
    val middle: String get() = ufvk.substring(headEnd, tailStart)

    /** The emphasised end: what the device shows on every model. */
    val tail: String get() = ufvk.substring(tailStart)

    /**
     * The character ranges of [ufvk] drawn emphasised: [head], then [tail] when there is one.
     */
    val emphasisedRanges: List<IntRange>
        get() =
            listOf(0 until headEnd, tailStart until ufvk.length)
                .filterNot { it.isEmpty() }

    companion object {
        /** The fewest leading characters any supported Ledger model shows (Apex P). */
        const val HEAD_LENGTH = 60

        /** The fewest trailing characters any supported Ledger model shows (Apex P). */
        const val TAIL_LENGTH = 65
    }
}
