package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.model.Zatoshi
import kotlin.test.Test
import kotlin.test.assertEquals

class PqSelectionTest {
    private val balances =
        PqMigrationBalances(
            transparent = Zatoshi(100L),
            orchard = Zatoshi(3_000L),
            sapling = Zatoshi(2_000L),
            ironwood = Zatoshi(0L)
        )

    @Test
    fun defaultMovesOnlyTheWholeTransparentBalance() {
        val selection = PqSelection()

        assertEquals(Zatoshi(100L), selection.total(balances))
        assertEquals(emptyMap(), selection.toSdkSelection(balances).shieldedAmounts)
    }

    @Test
    fun shieldedPoolsDefaultToMaxAndEmptyPoolsAreLeftOut() {
        val selection = PqSelection(includeShielded = true)

        assertEquals(
            mapOf(PqSourcePool.ORCHARD to Zatoshi(3_000L), PqSourcePool.SAPLING to Zatoshi(2_000L)),
            selection.toSdkSelection(balances).shieldedAmounts
        )
        assertEquals(Zatoshi(5_100L), selection.total(balances))
    }

    @Test
    fun customAmountOverridesMaxAndIsCappedAtTheBalance() {
        val selection =
            PqSelection(
                includeShielded = true,
                customAmounts = mapOf(PqSourcePool.ORCHARD to Zatoshi(500L), PqSourcePool.SAPLING to Zatoshi(9_999L))
            )

        assertEquals(Zatoshi(500L), selection.shieldedAmount(PqSourcePool.ORCHARD, balances))
        assertEquals(Zatoshi(2_000L), selection.shieldedAmount(PqSourcePool.SAPLING, balances))
    }

    @Test
    fun uncheckedShieldedIgnoresCustomAmounts() {
        val selection =
            PqSelection(
                includeTransparent = false,
                customAmounts = mapOf(PqSourcePool.ORCHARD to Zatoshi(500L))
            )

        assertEquals(Zatoshi(0L), selection.total(balances))
    }

    @Test
    fun repositorySetsAndClearsCustomAmounts() {
        val repository = PqMigrationSelectionRepositoryImpl()

        repository.setShieldedAmount(PqSourcePool.ORCHARD, Zatoshi(10L))
        assertEquals(Zatoshi(10L), repository.selection.value.customAmounts[PqSourcePool.ORCHARD])

        repository.setShieldedAmount(PqSourcePool.ORCHARD, null)
        assertEquals(emptyMap(), repository.selection.value.customAmounts)

        repository.onShieldedToggled()
        repository.onTransparentToggled()
        repository.clear()
        assertEquals(PqSelection(), repository.selection.value)
    }
}
