package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.PqDraw
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.TEST_MIN_MOVABLE
import co.electriccoin.zcash.ui.common.testPools
import kotlin.test.Test
import kotlin.test.assertEquals

class PqSelectionTest {
    private val balances =
        testPools(transparent = 100_000L, orchard = 3_000_000L, sapling = 2_000_000L, ironwood = 0L)

    @Test
    fun defaultMovesOnlyTheWholeTransparentBalance() {
        val selection = PqSelection()

        assertEquals(Zatoshi(100_000L), selection.total(balances, TEST_MIN_MOVABLE))
        assertEquals(mapOf(TransactionPool.TRANSPARENT to PqDraw.All), selection.toSources(balances, TEST_MIN_MOVABLE))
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
            selection.toSources(balances, TEST_MIN_MOVABLE)
        )
        assertEquals(Zatoshi(5_100_000L), selection.total(balances, TEST_MIN_MOVABLE))
    }

    @Test
    fun customAmountOverridesMaxAndIsCappedAtTheBalance() {
        val selection =
            PqSelection(
                includeShielded = true,
                customAmounts =
                    mapOf(TransactionPool.ORCHARD to Zatoshi(500_000L), TransactionPool.SAPLING to Zatoshi(9_999_000L))
            )

        assertEquals(Zatoshi(500_000L), selection.shieldedAmount(TransactionPool.ORCHARD, balances))
        assertEquals(Zatoshi(2_000_000L), selection.shieldedAmount(TransactionPool.SAPLING, balances))
    }

    @Test
    fun aTypedAmountBecomesAnAmountDrawAndAFullOneStaysAll() {
        val selection =
            PqSelection(
                includeTransparent = false,
                includeShielded = true,
                customAmounts =
                    mapOf(TransactionPool.ORCHARD to Zatoshi(500_000L), TransactionPool.SAPLING to Zatoshi(2_000_000L))
            )

        assertEquals(
            mapOf(TransactionPool.ORCHARD to PqDraw.Amount(Zatoshi(500_000L)), TransactionPool.SAPLING to PqDraw.All),
            selection.toSources(balances, TEST_MIN_MOVABLE)
        )
    }

    @Test
    fun uncheckedShieldedIgnoresCustomAmounts() {
        val selection =
            PqSelection(
                includeTransparent = false,
                customAmounts = mapOf(TransactionPool.ORCHARD to Zatoshi(500_000L))
            )

        assertEquals(Zatoshi(0L), selection.total(balances, TEST_MIN_MOVABLE))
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

    @Test
    fun aRowBelowTheThresholdIsNotShownSoItMovesNothing() {
        val dustTransparent =
            testPools(transparent = TEST_MIN_MOVABLE.value - 1, orchard = 3_000_000L, sapling = 0L, ironwood = 0L)
        val selection = PqSelection(includeShielded = true)

        assertEquals(false, selection.movesTransparent(dustTransparent, TEST_MIN_MOVABLE))
        assertEquals(Zatoshi(3_000_000L), selection.total(dustTransparent, TEST_MIN_MOVABLE))
        assertEquals(
            mapOf(TransactionPool.ORCHARD to PqDraw.All),
            selection.toSources(dustTransparent, TEST_MIN_MOVABLE)
        )
    }

    @Test
    fun aShieldedRowCountsSaplingOrchardAndIronwoodTogether() {
        val part = TEST_MIN_MOVABLE.value / 3 + 1
        val spread = testPools(transparent = 0L, orchard = part, sapling = part, ironwood = part)
        val selection = PqSelection(includeTransparent = false, includeShielded = true)

        assertEquals(true, selection.movesShielded(spread, TEST_MIN_MOVABLE))
        assertEquals(Zatoshi(3 * part), selection.total(spread, TEST_MIN_MOVABLE))
    }

    @Test
    fun aShieldedRowJustBelowTheThresholdMovesNothing() {
        val dust = testPools(transparent = 0L, orchard = TEST_MIN_MOVABLE.value - 1, sapling = 0L, ironwood = 0L)
        val selection = PqSelection(includeTransparent = false, includeShielded = true)

        assertEquals(false, selection.movesShielded(dust, TEST_MIN_MOVABLE))
        assertEquals(emptyMap(), selection.toSources(dust, TEST_MIN_MOVABLE))
    }

    @Test
    fun aPoolWithoutFundsMovesNothing() {
        val noTransparent = testPools(transparent = 0L, orchard = 3_000_000L, sapling = 0L, ironwood = 0L)

        assertEquals(false, PqSelection().movesTransparent(noTransparent, TEST_MIN_MOVABLE))
        assertEquals(Zatoshi(0L), PqSelection().total(noTransparent, TEST_MIN_MOVABLE))
    }

    @Test
    fun tickingShieldedSelectsAllOfItIronwoodIncluded() {
        val repository = PqMigrationSelectionRepositoryImpl()
        val withIronwood = testPools(transparent = 0L, orchard = 3_000_000L, sapling = 0L, ironwood = 2_000_000L)
        repository.setShieldedAmount(TransactionPool.IRONWOOD, Zatoshi(0L))

        repository.onShieldedToggled()

        val selection = repository.selection.value
        assertEquals(emptyMap(), selection.customAmounts)
        assertEquals(
            mapOf(TransactionPool.ORCHARD to PqDraw.All, TransactionPool.IRONWOOD to PqDraw.All),
            selection.toSources(withIronwood, TEST_MIN_MOVABLE)
        )
    }

    @Test
    fun untickingShieldedKeepsTheTypedAmounts() {
        val repository = PqMigrationSelectionRepositoryImpl()
        repository.onShieldedToggled()
        repository.setShieldedAmount(TransactionPool.ORCHARD, Zatoshi(10L))

        repository.onShieldedToggled()

        assertEquals(false, repository.selection.value.includeShielded)
        assertEquals(Zatoshi(10L), repository.selection.value.customAmounts[TransactionPool.ORCHARD])
    }

    @Test
    fun repositorySetsTheTicksAtOnce() {
        val repository = PqMigrationSelectionRepositoryImpl()

        repository.setTicks(includeTransparent = false, includeShielded = true)

        assertEquals(PqSelection(includeTransparent = false, includeShielded = true), repository.selection.value)
    }
}
