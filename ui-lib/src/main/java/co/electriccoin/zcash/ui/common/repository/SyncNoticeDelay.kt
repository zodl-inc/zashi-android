package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.Synchronizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * How long a sync must keep running before the app explains what waits for it (MOB-2338): today the balances sheet's
 * "You can shield once your wallet finishes syncing." The SDK refuses to shield while the wallet is behind the chain
 * tip, so Shield is disabled for the whole sync, but a quick catch-up after a new block should not flash the line.
 *
 * Product asked for 3-5 s. 4 s is the middle of that range and the value iOS uses (`SyncNoticeTiming.delay`), so both
 * apps show the line at the same moment.
 */
internal val SYNC_NOTICE_DELAY = 4.seconds

/**
 * Whether the status has been [Synchronizer.Status.SYNCING] for at least [delay] without interruption; `null`, no
 * synchronizer yet, is not syncing.
 */
internal fun Flow<Synchronizer.Status?>.isSyncingFor(delay: Duration = SYNC_NOTICE_DELAY): Flow<Boolean> =
    map { it == Synchronizer.Status.SYNCING }.isHeldFor(delay)
