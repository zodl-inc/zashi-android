package co.electriccoin.zcash.ui.screen.connectledger.handshake

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The split of a viewing key into the beginning and end every Ledger model shows (60 and 65
 * characters, Apex P's) and the part between them, at the lengths where it changes.
 */
class LedgerUfvkComparisonTest {
    @Test
    fun aKeyLongerThanHeadAndTailHasAMiddleBetweenThem() {
        val ufvk = "h".repeat(60) + "m" + "t".repeat(65)

        val comparison = LedgerUfvkComparison(ufvk)

        assertEquals("h".repeat(60), comparison.head)
        assertEquals("m", comparison.middle)
        assertEquals("t".repeat(65), comparison.tail)
        assertEquals(listOf(0..59, 61..125), comparison.emphasisedRanges)
    }

    @Test
    fun aKeyNoLongerThanHeadAndTailIsEmphasisedWhole() {
        listOf(0, 1, 60, 125).forEach { length ->
            val ufvk = "k".repeat(length)

            val comparison = LedgerUfvkComparison(ufvk)

            assertEquals(ufvk, comparison.head, "length $length")
            assertEquals("", comparison.middle, "length $length")
            assertEquals("", comparison.tail, "length $length")
            assertEquals(
                if (length == 0) emptyList() else listOf(0 until length),
                comparison.emphasisedRanges,
                "length $length",
            )
        }
    }

    @Test
    fun theThreePartsAlwaysJoinBackIntoTheKey() {
        listOf(0, 59, 125, 126, 127, 320).forEach { length ->
            val ufvk = (0 until length).joinToString("") { (it % 36).toString(36) }

            val comparison = LedgerUfvkComparison(ufvk)

            assertEquals(ufvk, comparison.head + comparison.middle + comparison.tail, "length $length")
        }
    }
}
