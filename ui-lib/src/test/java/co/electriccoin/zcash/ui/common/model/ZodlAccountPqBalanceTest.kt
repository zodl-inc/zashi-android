package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * PQ transparent funds count in the total and, their spendable part while payments may spend them, in the spendable
 * balance, each once; they never count as transparent funds to shield. While the PQ balance is unknown, the totals are
 * unknown too.
 */
class ZodlAccountPqBalanceTest {
    private fun account(
        pq: PqTransparentBalance,
        isPqSpendingEnabled: Boolean = false,
        shielded: Long = SHIELDED,
        shieldedPending: Long = 0L,
        transparent: Long = 0L,
    ) = zodlAccount(
        shielded = shielded,
        shieldedPending = shieldedPending,
        transparent = transparent,
        pq = pq,
        isPqSpendingEnabled = isPqSpendingEnabled,
    )

    @Test
    fun theTotalIncludesTheQuantumSafeFundsWithTheirPendingPartOnce() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(PQ_PENDING)))

        assertEquals(Zatoshi(SHIELDED + PQ + PQ_PENDING), account.totalBalance)
    }

    @Test
    fun theTotalCountsLegacyTransparentAndPqFundsOnceEach() {
        val account = account(PqTransparentBalance(Zatoshi(PQ), Zatoshi(0L)), transparent = LEGACY_TRANSPARENT)

        assertEquals(Zatoshi(SHIELDED + LEGACY_TRANSPARENT + PQ), account.totalBalance)
        assertEquals(Zatoshi(LEGACY_TRANSPARENT), account.totalTransparentBalance)
    }

    @Test
    fun theSpendableValueLeavesPqFundsOutWhileCoreCannotSpendThem() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(0L)))

        assertEquals(Zatoshi(SHIELDED), account.spendableShieldedBalance)
    }

    @Test
    fun theSpendableValueIncludesTheSpendablePqFundsExactlyOnce() {
        val account =
            account(
                PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(PQ_PENDING)),
                isPqSpendingEnabled = true
            )

        assertEquals(Zatoshi(SHIELDED + PQ), account.spendableShieldedBalance)
        assertEquals(Zatoshi(SHIELDED + PQ), account.loadedBalances?.spendableShieldedBalance)
        assertEquals(Zatoshi(SHIELDED), account.loadedBalances?.spendableShieldedOnlyBalance)
    }

    @Test
    fun canSpendAcceptsAnAmountAboveTheShieldedFundsThatPqFundsCover() {
        val account = account(PqTransparentBalance(Zatoshi(PQ), Zatoshi(0L)), isPqSpendingEnabled = true)

        assertEquals(true, account.canSpend(Zatoshi(SHIELDED + PQ)))
        assertEquals(true, account.canSpend(Zatoshi(SHIELDED + 1L)))
        assertEquals(false, account.canSpend(Zatoshi(SHIELDED + PQ + 1L)))
    }

    @Test
    fun aWalletWithShieldedAndPqFundsAndNothingPendingCountsAsFullyShielded() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(0L)))

        assertEquals(true, account.isAllShielded)
        assertEquals(true, account.loadedBalances?.isAllShielded)
    }

    @Test
    fun aFullyShieldedWalletWithSpendablePqFundsCountsAsFullyShielded() {
        val account =
            account(
                PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(PQ_PENDING)),
                isPqSpendingEnabled = true
            )

        assertTrue(account.isAllShielded == true)
        assertEquals(Zatoshi(SHIELDED), account.spendableShieldedOnlyBalance)
        assertEquals(Zatoshi(SHIELDED), account.loadedBalances?.spendableShieldedOnlyBalance)
        assertEquals(Zatoshi(SHIELDED + PQ), account.loadedBalances?.spendableShieldedBalance)
    }

    @Test
    fun pendingShieldedFundsNextToPqFundsAreNotFullyShielded() {
        val account = account(PqTransparentBalance(Zatoshi(PQ), Zatoshi(0L)), shieldedPending = PQ_PENDING)

        assertEquals(false, account.isAllShielded)
    }

    @Test
    fun pendingChangeWithSpendablePqFundsIsNotFullyShielded() {
        val account =
            account(
                PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(0L)),
                isPqSpendingEnabled = true,
                shielded = SHIELDED - PENDING_CHANGE,
                shieldedPending = PENDING_CHANGE
            )

        assertFalse(account.isAllShielded == true)
        assertEquals(Zatoshi(SHIELDED - PENDING_CHANGE), account.spendableShieldedOnlyBalance)
        assertEquals(Zatoshi(SHIELDED - PENDING_CHANGE + PQ), account.spendableShieldedBalance)
    }

    @Test
    fun aFullyShieldedWalletWithoutPqFundsCountsAsFullyShieldedWithSpendingEnabled() {
        val account = account(PqTransparentBalance.ZERO, isPqSpendingEnabled = true)

        assertTrue(account.isAllShielded == true)
        assertEquals(Zatoshi(SHIELDED), account.spendableShieldedBalance)
    }

    @Test
    fun pqFundsAloneNeverMakeShieldingAvailable() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(PQ * 10), pending = Zatoshi(PQ)))

        assertFalse(account.isShieldingAvailable == true)
    }

    @Test
    fun legacyTransparentFundsStillMakeShieldingAvailableNextToPqFunds() {
        val account = account(PqTransparentBalance(Zatoshi(PQ), Zatoshi(0L)), transparent = LEGACY_TRANSPARENT)

        assertTrue(account.isShieldingAvailable == true)
    }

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

private const val SHIELDED = 500_000L

private const val PQ = 200_000L

private const val PQ_PENDING = 30_000L

private const val PENDING_CHANGE = 200_000L

private const val LEGACY_TRANSPARENT = 300_000L
