package co.electriccoin.zcash.ui.common.model

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ZodlAccountPqBalanceTest {
    @Test
    fun theTotalsWaitForThePqBalanceInsteadOfCountingItAsZero() {
        val loaded = zodlAccount(shielded = 10L, transparent = 5L, isPqSpendingEnabled = true)
        val loading = loaded.copy(pqTransparentBalance = null)

        assertNotNull(loaded.totalBalance)
        assertNull(loading.pqTransparentTotal)
        assertNull(loading.totalBalance)
        assertNull(loading.isAllShielded)
        assertNull(loading.spendableShieldedBalance)
    }
}
