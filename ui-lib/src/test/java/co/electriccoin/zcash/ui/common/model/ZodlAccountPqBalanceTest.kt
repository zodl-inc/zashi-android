package co.electriccoin.zcash.ui.common.model

import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.AccountUuid
import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.WalletBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ZodlAccountPqBalanceTest {
    private fun wallet(value: Long) = WalletBalance(Zatoshi(value), Zatoshi(0), Zatoshi(0))

    private fun account(
        pq: PqTransparentBalance,
        isPqSpendingEnabled: Boolean = false
    ) =
        ZodlAccount(
            sdkAccount = Account.new(AccountUuid.new(ByteArray(16))),
            unifiedAddress = "u",
            transparentAddress = "t",
            saplingAddress = "s",
            orchardBalance = wallet(500_000L),
            saplingBalance = wallet(0L),
            ironwoodBalance = wallet(0L),
            transparentBalance = Zatoshi(0L),
            isSelected = true,
            pqTransparentBalance = pq,
            isPqSpendingEnabled = isPqSpendingEnabled,
        )

    @Test
    fun theTotalIncludesTheQuantumSafeFundsWithTheirPendingPart() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(200_000L), pending = Zatoshi(30_000L)))

        assertEquals(Zatoshi(730_000L), account.totalBalance)
    }

    @Test
    fun aWalletWithQuantumSafeFundsStillCountsAsFullyShielded() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(200_000L), pending = Zatoshi(0L)))

        assertTrue(account.isAllShielded == true)
    }

    @Test
    fun theSpendableValueLeavesPqFundsOutWhileCoreCannotSpendThem() {
        val account = account(PqTransparentBalance(spendable = Zatoshi(200_000L), pending = Zatoshi(0L)))

        assertEquals(Zatoshi(500_000L), account.spendableShieldedBalance)
    }

    @Test
    fun theSpendableValueIncludesSpendablePqFundsOnceSpendingIsSupported() {
        val account =
            account(
                PqTransparentBalance(spendable = Zatoshi(200_000L), pending = Zatoshi(30_000L)),
                isPqSpendingEnabled = true
            )

        assertEquals(Zatoshi(700_000L), account.spendableShieldedBalance)
    }
}
