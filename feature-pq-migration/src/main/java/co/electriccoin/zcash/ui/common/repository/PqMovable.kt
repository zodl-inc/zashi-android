package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.runningFold

/**
 * What it costs to spend one PQ coin later under the NU8 spec, about 0.00053 ZEC whatever the coin holds. A move
 * creates a new PQ coin, so a balance is only worth moving when what lands there pays for this.
 */
const val PQ_SPEND_FEE_ZATOSHI = 53_000L

/** The fee of the move itself, about 0.00002 ZEC for a transparent-only move. */
const val PQ_MOVE_FEE_ZATOSHI = 2_000L

/**
 * The balance a row has to reach before it can be moved: what lands in PQ after the move fee must still pay the fee
 * to spend that coin later (MOB-2976, MOB-2974). One move is one transaction with one fee, so the banner applies it to
 * the sum of Transparent, Sapling and Orchard, and Select Funds to each row. This is the one place that defines it.
 *
 * RUST-PQ(threshold): the two fees above are the NU8 spec numbers, hardcoded until the SDK exposes its fee rule
 * (`estimate_pq_migration_fee` or `min_movable`, see docs/pq-core-dependencies.md in the SDK); then this becomes
 * a call.
 */
const val PQ_MIN_MOVABLE_ZATOSHI = PQ_SPEND_FEE_ZATOSHI + PQ_MOVE_FEE_ZATOSHI

/** Whether a balance is large enough to move to the PQ transparent address. */
fun Zatoshi.isMovable() = value >= PQ_MIN_MOVABLE_ZATOSHI

/**
 * Balances for the PQ screens that keep the last non-empty value while a sync or a rebuild briefly reports all zero,
 * so the pool selection does not vanish and come back under the user's fingers.
 */
fun Flow<BalancePools?>.heldWhileEmpty(): Flow<BalancePools> =
    filterNotNull()
        .runningFold<BalancePools, BalancePools?>(null) { previous, new ->
            if (previous != null && previous.total.value > 0 && new.total.value == 0L) previous else new
        }.filterNotNull()
