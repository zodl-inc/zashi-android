package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.PqMigrationSelection
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.model.Zatoshi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * What the user picked on Select Funds / Edit Amount, shared by the screens of the flow.
 *
 * Defaults: transparent selected (always moved in full), shielded unselected, and every shielded pool moves its
 * whole balance until the user types a smaller amount. [customAmounts] holds only those overrides, so a changing
 * balance keeps following "max" for the pools the user never touched.
 */
data class PqSelection(
    val includeTransparent: Boolean = true,
    val includeShielded: Boolean = false,
    val customAmounts: Map<PqSourcePool, Zatoshi> = emptyMap(),
) {
    /** Amount that moves from [pool] given the current [balances]; never above the spendable balance. */
    fun shieldedAmount(
        pool: PqSourcePool,
        balances: PqMigrationBalances
    ): Zatoshi {
        val balance = balances[pool]
        val custom = customAmounts[pool] ?: return balance
        return Zatoshi(custom.value.coerceIn(0L, balance.value))
    }

    fun shieldedTotal(balances: PqMigrationBalances) =
        Zatoshi(shieldedPools.sumOf { if (includeShielded) shieldedAmount(it, balances).value else 0L })

    fun total(balances: PqMigrationBalances) =
        Zatoshi(
            shieldedTotal(balances).value + if (includeTransparent) balances.transparent.value else 0L
        )

    /** The request handed to the SDK; pools with nothing to move are left out. */
    fun toSdkSelection(balances: PqMigrationBalances) =
        PqMigrationSelection(
            includeTransparent = includeTransparent,
            shieldedAmounts =
                if (includeShielded) {
                    shieldedPools
                        .associateWith { shieldedAmount(it, balances) }
                        .filterValues { it.value > 0 }
                } else {
                    emptyMap()
                }
        )

    companion object {
        val shieldedPools = PqSourcePool.entries.filter { it.isShielded }
    }
}

interface PqMigrationSelectionRepository {
    val selection: StateFlow<PqSelection>

    fun onTransparentToggled()

    fun onShieldedToggled()

    /** Sets (or, with null, clears back to max) the amount moved from one shielded pool. */
    fun setShieldedAmount(
        pool: PqSourcePool,
        amount: Zatoshi?
    )

    fun clear()
}

class PqMigrationSelectionRepositoryImpl : PqMigrationSelectionRepository {
    override val selection = MutableStateFlow(PqSelection())

    override fun onTransparentToggled() = selection.update { it.copy(includeTransparent = !it.includeTransparent) }

    override fun onShieldedToggled() = selection.update { it.copy(includeShielded = !it.includeShielded) }

    override fun setShieldedAmount(
        pool: PqSourcePool,
        amount: Zatoshi?
    ) = selection.update {
        it.copy(customAmounts = if (amount == null) it.customAmounts - pool else it.customAmounts + (pool to amount))
    }

    override fun clear() = selection.update { PqSelection() }
}
