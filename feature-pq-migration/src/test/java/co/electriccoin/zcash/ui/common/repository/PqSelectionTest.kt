package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.PqDraw
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.testPools
import kotlin.test.Test
import kotlin.test.assertEquals

class PqSelectionTest {
    private val balances =
        testPools(transparent = 100L, orchard = 3_000L, sapling = 2_000L, ironwood = 0L)

    @Test
    fun defaultMovesOnlyTheWholeTransparentBalance() {
        val selection = PqSelection()

        assertEquals(Zatoshi(100L), selection.total(balances))
        assertEquals(mapOf(TransactionPool.TRANSPARENT to PqDraw.All), selection.toSources(balances))
    }

    @Test
    fun shieldedPoolsDefaultToMaxAndEmptyPoolsAreLeftOut() {
        val selection = PqSelection(includeShielded = true)

        assertEquals(
            mapOf(
                TransactionPool.TRANSPARENT to PqDraw.All,
                TransactionPool.ORCHARD to PqDraw.All,
                TransactionPool.SAPLING to PqDraw.All
            ),
            selection.toSources(balances)
        )
        assertEquals(Zatoshi(5_100L), selection.total(balances))
    }

    @Test
    fun customAmountOverridesMaxAndIsCappedAtTheBalance() {
        val selection =
            PqSelection(
                includeShielded = true,
                customAmounts =
                    mapOf(TransactionPool.ORCHARD to Zatoshi(500L), TransactionPool.SAPLING to Zatoshi(9_999L))
            )

        assertEquals(Zatoshi(500L), selection.shieldedAmount(TransactionPool.ORCHARD, balances))
        assertEquals(Zatoshi(2_000L), selection.shieldedAmount(TransactionPool.SAPLING, balances))
    }

    @Test
    fun aTypedAmountBecomesAnAmountDrawAndAFullOneStaysAll() {
        val selection =
            PqSelection(
                includeTransparent = false,
                includeShielded = true,
                customAmounts =
                    mapOf(TransactionPool.ORCHARD to Zatoshi(500L), TransactionPool.SAPLING to Zatoshi(2_000L))
            )

        assertEquals(
            mapOf(TransactionPool.ORCHARD to PqDraw.Amount(Zatoshi(500L)), TransactionPool.SAPLING to PqDraw.All),
            selection.toSources(balances)
        )
    }

    @Test
    fun uncheckedShieldedIgnoresCustomAmounts() {
        val selection =
            PqSelection(
                includeTransparent = false,
                customAmounts = mapOf(TransactionPool.ORCHARD to Zatoshi(500L))
            )

        assertEquals(Zatoshi(0L), selection.total(balances))
    }

    @Test
    fun repositorySetsAndClearsCustomAmounts() {
        val repository = PqMigrationSelectionRepositoryImpl()

        repository.setShieldedAmount(TransactionPool.ORCHARD, Zatoshi(10L))
        assertEquals(Zatoshi(10L), repository.selection.value.customAmounts[TransactionPool.ORCHARD])

        repository.setShieldedAmount(TransactionPool.ORCHARD, null)
        assertEquals(emptyMap(), repository.selection.value.customAmounts)

        repository.onShieldedToggled()
        repository.onTransparentToggled()
        repository.clear()
        assertEquals(PqSelection(), repository.selection.value)
    }
}
