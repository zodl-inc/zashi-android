package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.runningFold

/**
 * The amount a move has to reach: what lands in PQ after the move fee must still pay the fee to spend that coin later
 * (MOB-2976, MOB-2974). It is [pqCoinSpendFee], the fee of spending one PQ coin in full to a transparent address, plus
 * [moveFee], the fee of the move itself, both from the SDK's ZIP 317 rule
 * ([Zip317.pqCoinSpendFee][cash.z.ecc.android.sdk.model.Zip317.pqCoinSpendFee] and
 * [Zip317.minimumFee][cash.z.ecc.android.sdk.model.Zip317.minimumFee]), so they follow the network and the ZIP 2009
 * fee reduction. Each Select Funds row must reach it on its own (Transparent its balance, Shielded the sum of Sapling,
 * Orchard and Ironwood), so a dust row is not shown; the Home banner needs Transparent alone, or Sapling and Orchard
 * together, to reach it.
 */
fun pqMinMovable(
    pqCoinSpendFee: Zatoshi,
    moveFee: Zatoshi
) = pqCoinSpendFee + moveFee

/** Whether a balance is large enough to move to the PQ transparent address, given [minMovable]. */
fun Zatoshi.isMovable(minMovable: Zatoshi) = value >= minMovable.value

/** Whether the Transparent row of Select Funds is shown: its balance can move on its own. */
fun BalancePools.showsTransparent(minMovable: Zatoshi) = transparent.isMovable(minMovable)

/** Whether the Shielded row of Select Funds is shown: Sapling, Orchard and Ironwood together can move on their own. */
fun BalancePools.showsShielded(minMovable: Zatoshi) = shielded.isMovable(minMovable)

/** Whether Select Funds shows any row, which the More row and the pool balances tile require. */
fun BalancePools.showsAnyRow(minMovable: Zatoshi) = showsTransparent(minMovable) || showsShielded(minMovable)

/**
 * Balances for the PQ screens that keep the last non-empty value while a sync or a rebuild briefly reports all zero,
 * so the pool selection does not vanish and come back under the user's fingers.
 */
fun Flow<BalancePools?>.heldWhileEmpty(): Flow<BalancePools> =
    filterNotNull()
        .runningFold<BalancePools, BalancePools?>(null) { previous, new ->
            if (previous != null && previous.total.value > 0 && new.total.value == 0L) previous else new
        }.filterNotNull()
