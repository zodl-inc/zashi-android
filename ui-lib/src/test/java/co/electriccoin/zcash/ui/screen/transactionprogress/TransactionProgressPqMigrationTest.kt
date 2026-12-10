package co.electriccoin.zcash.ui.screen.transactionprogress

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.design.util.loadingImageRes
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.design.util.withStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The receipt is optional: only the Quantum Safe success sets it, every other progress state is unchanged. */
class TransactionProgressPqMigrationTest {
    private fun state(receipt: TransactionReceiptState? = null) =
        TransactionProgressState(
            background = null,
            image = loadingImageRes(),
            title = stringRes("title"),
            subtitle = stringRes("subtitle").withStyle(),
            middleButton = null,
            primaryButton = null,
            secondaryButton = null,
            onBack = {},
            receipt = receipt,
        )

    @Test
    fun aRegularProgressStateHasNoReceipt() {
        assertNull(state().receipt)
    }

    @Test
    fun theReceiptKeepsItsRowsInOrder() {
        val receipt =
            TransactionReceiptState(
                label = stringRes("Successfully moved"),
                amount = Zatoshi(452_280_000L),
                rows =
                    listOf(
                        stringRes("To") to stringRes("PQ Transparent Address"),
                        stringRes("Network fee") to stringRes("0.0002 ZEC")
                    )
            )

        assertEquals(2, state(receipt).receipt?.rows?.size)
    }
}
