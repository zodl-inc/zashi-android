package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.runningFold

/**
 * The balance a row has to exceed before it can be moved: below it the fee would swallow the whole amount, so Select
 * Funds hides the row (MOB-2976). This is the one place that defines it.
 *
 * RUST-PQ(threshold): a placeholder equal to the mock fee (`PqMockSynchronizer.MOCK_FEE`, 20_000 zatoshi). Core gives
 * the real number, `estimate_pq_migration_fee` or `min_movable(pool)` (see docs/pq-core-dependencies.md in the SDK),
 * and then this constant becomes a call.
 */
const val PQ_MIN_MOVABLE_ZATOSHI = 20_000L

/** Whether a balance is large enough to move to the PQ transparent address. */
fun Zatoshi.isMovable() = value > PQ_MIN_MOVABLE_ZATOSHI

/**
 * Balances for the PQ screens that keep the last non-empty value while a sync or a rebuild briefly reports all zero,
 * so the pool selection does not vanish and come back under the user's fingers.
 */
fun Flow<BalancePools?>.heldWhileEmpty(): Flow<BalancePools> =
    filterNotNull()
        .runningFold<BalancePools, BalancePools?>(null) { previous, new ->
            if (previous != null && previous.total.value > 0 && new.total.value == 0L) previous else new
        }.filterNotNull()
