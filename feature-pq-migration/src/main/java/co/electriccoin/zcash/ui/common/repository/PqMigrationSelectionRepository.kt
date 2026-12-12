package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.PqDraw
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * What the user picked on Select Funds / Edit Amount, shared by the screens of the flow.
 *
 * Defaults: transparent selected (always moved in full), shielded unselected (the VM unticks Transparent when its row
 * is not shown, so Select Funds then opens with nothing ticked), and every shielded pool, Ironwood included, moves its
 * whole balance until the user types a smaller amount. [customAmounts] holds only those overrides, so a changing
 * balance keeps following "max" for the pools the user never touched. A row moves only while Select Funds shows it,
 * see [showsTransparent] and [showsShielded].
 */
data class PqSelection(
    val includeTransparent: Boolean = true,
    val includeShielded: Boolean = false,
    val customAmounts: Map<TransactionPool, Zatoshi> = emptyMap(),
) {
    /** Amount that moves from [pool] given the current [balances]; never above the spendable balance. */
    fun shieldedAmount(
        pool: TransactionPool,
        balances: BalancePools
    ): Zatoshi {
        val balance = balances[pool]
        val custom = customAmounts[pool] ?: return balance
        return Zatoshi(custom.value.coerceIn(0L, balance.value))
    }

    /** Whether the transparent row is shown and ticked: a row too small to move is not shown and moves nothing. */
    fun movesTransparent(
        balances: BalancePools,
        minMovable: Zatoshi
    ) = includeTransparent && balances.showsTransparent(minMovable)

    /** Whether the shielded row is shown and ticked: a row too small to move is not shown and moves nothing. */
    fun movesShielded(
        balances: BalancePools,
        minMovable: Zatoshi
    ) = includeShielded && balances.showsShielded(minMovable)

    fun shieldedTotal(
        balances: BalancePools,
        minMovable: Zatoshi
    ) = Zatoshi(
        shieldedPools.sumOf { if (movesShielded(balances, minMovable)) shieldedAmount(it, balances).value else 0L }
    )

    /** What the ticked rows move together; Review stays disabled while it is below the movable threshold. */
    fun total(
        balances: BalancePools,
        minMovable: Zatoshi
    ) = Zatoshi(
        shieldedTotal(balances, minMovable).value +
            if (movesTransparent(balances, minMovable)) balances.transparent.value else 0L
    )

    /**
     * The request handed to the SDK: pool -> how much of it moves. Transparent always moves in full, a shielded pool
     * moves in full ([PqDraw.All]) unless the user typed a smaller amount; pools with nothing to move are left out.
     */
    fun toSources(
        balances: BalancePools,
        minMovable: Zatoshi
    ): Map<TransactionPool, PqDraw> =
        buildMap {
            if (movesTransparent(balances, minMovable)) put(TransactionPool.TRANSPARENT, PqDraw.All)
            if (movesShielded(balances, minMovable)) {
                shieldedPools.forEach { pool ->
                    val amount = shieldedAmount(pool, balances)
                    if (amount.value > 0) {
                        put(pool, if (amount == balances[pool]) PqDraw.All else PqDraw.Amount(amount))
                    }
                }
            }
        }

    companion object {
        val shieldedPools = listOf(TransactionPool.ORCHARD, TransactionPool.SAPLING, TransactionPool.IRONWOOD)
    }
}

/** The spendable balance of a source [pool]; zero for a pool that cannot be a source. */
operator fun BalancePools.get(pool: TransactionPool): Zatoshi =
    when (pool) {
        TransactionPool.TRANSPARENT -> transparent
        TransactionPool.SAPLING -> sapling
        TransactionPool.ORCHARD -> orchard
        TransactionPool.IRONWOOD -> ironwood
        TransactionPool.PQ_TRANSPARENT -> Zatoshi(0L)
    }

/** The sum of the shielded pools. */
val BalancePools.shielded: Zatoshi get() = Zatoshi(orchard.value + sapling.value + ironwood.value)

interface PqMigrationSelectionRepository {
    val selection: StateFlow<PqSelection>

    fun onTransparentToggled()

    /** Ticking Shielded selects the whole shielded balance, Ironwood included: amounts typed earlier are dropped. */
    fun onShieldedToggled()

    /** Replaces the ticks, for the starting selection (nothing ticked when the transparent row is not shown). */
    fun setTicks(
        includeTransparent: Boolean,
        includeShielded: Boolean
    )

    /** Sets (or, with null, clears back to max) the amount moved from one shielded pool. */
    fun setShieldedAmount(
        pool: TransactionPool,
        amount: Zatoshi?
    )

    fun clear()
}

class PqMigrationSelectionRepositoryImpl : PqMigrationSelectionRepository {
    override val selection = MutableStateFlow(PqSelection())

    override fun onTransparentToggled() = selection.update { it.copy(includeTransparent = !it.includeTransparent) }

    override fun onShieldedToggled() =
        selection.update {
            if (it.includeShielded) {
                it.copy(includeShielded = false)
            } else {
                it.copy(includeShielded = true, customAmounts = emptyMap())
            }
        }

    override fun setTicks(
        includeTransparent: Boolean,
        includeShielded: Boolean
    ) = selection.update { it.copy(includeTransparent = includeTransparent, includeShielded = includeShielded) }

    override fun setShieldedAmount(
        pool: TransactionPool,
        amount: Zatoshi?
    ) = selection.update {
        it.copy(customAmounts = if (amount == null) it.customAmounts - pool else it.customAmounts + (pool to amount))
    }

    override fun clear() = selection.update { PqSelection() }
}
