package co.electriccoin.zcash.ui.common

import cash.z.ecc.android.sdk.model.PqDraw
import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.usecase.PqFees
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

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

fun minMovableOf(min: Zatoshi = TEST_MIN_MOVABLE) = minMovableFrom(flowOf(min))

/**
 * [minMovable] is the movable threshold (also as fees whose sum it is), [moveMinimum] what the minimum of any exact
 * request answers (the SDK's move fee plus the coin spend fee), or [moveMinimumOf] per request; an empty request has
 * no minimum, as in the use case.
 */
fun minMovableFrom(
    minMovable: Flow<Zatoshi>,
    moveMinimum: Flow<Zatoshi?> = minMovable,
    moveMinimumOf: (Sources) -> Flow<Zatoshi?> = { moveMinimum }
) = mockk<GetPqMinMovableUseCase>().also { useCase ->
    every { useCase.observe() } returns minMovable
    every { useCase.observeFees() } returns minMovable.map { PqFees(coinSpendFee = it, moveFee = Zatoshi(0L)) }
    coEvery { useCase.get() } coAnswers { minMovable.first() }
    every { useCase.observe(any()) } answers { moveMinimumFor(firstArg(), moveMinimumOf) }
    every { useCase.observe(any(), any()) } answers { moveMinimumFor(firstArg(), moveMinimumOf) }
    coEvery { useCase.get(any()) } coAnswers { moveMinimumFor(firstArg(), moveMinimumOf).first() }
}

private fun moveMinimumFor(
    sources: Sources,
    moveMinimumOf: (Sources) -> Flow<Zatoshi?>
) = if (sources.isEmpty()) flowOf(null) else moveMinimumOf(sources)

private typealias Sources = Map<TransactionPool, PqDraw>
