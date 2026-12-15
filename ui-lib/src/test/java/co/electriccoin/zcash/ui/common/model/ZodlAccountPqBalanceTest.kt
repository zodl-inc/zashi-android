package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.WalletBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * PQ transparent funds count in the total and, their spendable part, in the spendable balance, each once; they never
 * count as transparent funds to shield.
 */
class ZodlAccountPqBalanceTest {
    private fun wallet(
        available: Long,
        valuePending: Long = 0L
    ) = WalletBalance(Zatoshi(available), Zatoshi(0), Zatoshi(valuePending))

    private fun account(
        pq: PqTransparentBalance,
        transparent: Long = 0L,
        shieldedPending: Long = 0L,
    ) = ZodlAccount(
        sdkAccount = Account.new(AccountUuid.new(ByteArray(ACCOUNT_UUID_SIZE))),
        unifiedAddress = "u",
        transparentAddress = "t",
        saplingAddress = "s",
        orchardBalance = wallet(SHIELDED, shieldedPending),
        saplingBalance = wallet(0L),
        ironwoodBalance = wallet(0L),
        transparentBalance = Zatoshi(transparent),
        isSelected = true,
        pqTransparentBalance = pq,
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
    fun theSpendableValueIncludesTheSpendablePqFundsExactlyOnce() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(PQ), pending = Zatoshi(PQ_PENDING)))

        assertEquals(Zatoshi(SHIELDED + PQ), account.spendableShieldedBalance)
        assertEquals(Zatoshi(SHIELDED + PQ), account.loadedBalances?.spendableShieldedBalance)
        assertEquals(Zatoshi(SHIELDED), account.loadedBalances?.spendableShieldedOnlyBalance)
    }

    @Test
    fun canSpendAcceptsAnAmountAboveTheShieldedFundsThatPqFundsCover() {
        val account = account(PqTransparentBalance(Zatoshi(PQ), Zatoshi(0L)))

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
    fun pendingShieldedFundsNextToPqFundsAreNotFullyShielded() {
        val account = account(PqTransparentBalance(Zatoshi(PQ), Zatoshi(0L)), shieldedPending = PQ_PENDING)

        assertEquals(false, account.isAllShielded)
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
}

private const val ACCOUNT_UUID_SIZE = 16

private const val SHIELDED = 500_000L

private const val PQ = 200_000L

private const val PQ_PENDING = 30_000L

private const val LEGACY_TRANSPARENT = 300_000L
