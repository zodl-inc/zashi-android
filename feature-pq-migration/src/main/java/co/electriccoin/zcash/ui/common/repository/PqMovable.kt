package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.runningFold

/**
 * How many ZIP 317 logical actions it takes to spend one PQ coin later: a PQ input is large, and under the NU8 spec it
 * costs about 0.00053 ZEC at today's marginal fee of 1,000 zatoshi, whatever the coin holds. A move creates a new PQ
 * coin, so a balance is only worth moving when what lands there pays for this.
 *
 * RUST-PQ(threshold): the action count comes from core's fee sizing of PQ inputs (librustzcash #3551) and is
 * hardcoded until the SDK exposes it (`estimate_pq_migration_fee` or `min_movable`, see docs/pq-core-dependencies.md
 * in the SDK). The fees themselves are never hardcoded: see [pqMinMovable].
 */
const val PQ_SPEND_ACTIONS = 53L

/**
 * The amount a move has to reach: what lands in PQ after the move fee must still pay the fee to spend that coin later
 * (MOB-2976, MOB-2974). One move is one transaction with one fee, so the threshold applies to a sum, never to a single
 * row: the Home banner uses Transparent, Sapling and Orchard together, Select Funds the ticked total. The fees depend
 * on the network and on the height since ZIP 2009 ([Zip317][cash.z.ecc.android.sdk.model.Zip317]): [marginalFee] is
 * per logical action and [minimumFee] is what a transparent-only move costs.
 */
fun pqMinMovable(
    marginalFee: Zatoshi,
    minimumFee: Zatoshi
) = Zatoshi(marginalFee.value * PQ_SPEND_ACTIONS + minimumFee.value)

/** Whether a balance is large enough to move to the PQ transparent address, given [minMovable]. */
fun Zatoshi.isMovable(minMovable: Zatoshi) = value >= minMovable.value

/**
 * Balances for the PQ screens that keep the last non-empty value while a sync or a rebuild briefly reports all zero,
 * so the pool selection does not vanish and come back under the user's fingers.
 */
fun Flow<BalancePools?>.heldWhileEmpty(): Flow<BalancePools> =
    filterNotNull()
        .runningFold<BalancePools, BalancePools?>(null) { previous, new ->
            if (previous != null && previous.total.value > 0 && new.total.value == 0L) previous else new
        }.filterNotNull()
