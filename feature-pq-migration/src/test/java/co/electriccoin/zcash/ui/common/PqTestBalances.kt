package co.electriccoin.zcash.ui.common

import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf

/** Spendable pools for tests. The defaults are those of the former fake SDK: Orchard 3.1 ZEC, Sapling 2.813 ZEC. */
fun testPools(
    transparent: Long = 10_000_000L,
    orchard: Long = 310_000_000L,
    sapling: Long = 281_300_000L,
    ironwood: Long = 0L,
) = BalancePools(
    total = Zatoshi(transparent + orchard + sapling + ironwood),
    orchard = Zatoshi(orchard),
    sapling = Zatoshi(sapling),
    transparent = Zatoshi(transparent),
    ironwood = Zatoshi(ironwood),
)

fun spendablePoolsOf(pools: BalancePools? = testPools()) =
    mockk<GetSpendableBalancePoolsUseCase> { every { observe() } returns flowOf(pools) }

/**
 * What a PQ coin costs to spend (`Zip317.pqCoinSpendFee`, 53,000) plus the move fee (`Zip317.minimumFee`, 2,000) since
 * ZIP 2009.
 */
val TEST_MIN_MOVABLE = Zatoshi(55_000L)

fun minMovableOf(min: Zatoshi = TEST_MIN_MOVABLE) =
    mockk<GetPqMinMovableUseCase> {
        every { observe() } returns flowOf(min)
        coEvery { get() } returns min
    }
