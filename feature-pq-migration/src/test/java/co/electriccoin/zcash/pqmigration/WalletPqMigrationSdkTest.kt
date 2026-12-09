package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.PqMigrationException
import cash.z.ecc.android.sdk.PqMigrationFailure
import cash.z.ecc.android.sdk.PqMigrationSelection
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class WalletPqMigrationSdkTest {
    private fun pools(
        transparent: Long = 10_000_000L,
        orchard: Long = 310_000_000L,
        sapling: Long = 281_300_000L,
        ironwood: Long = 406_800_000L
    ) = BalancePools(
        total = Zatoshi(transparent + orchard + sapling + ironwood),
        orchard = Zatoshi(orchard),
        sapling = Zatoshi(sapling),
        transparent = Zatoshi(transparent),
        ironwood = Zatoshi(ironwood)
    )

    private val source = MutableStateFlow<BalancePools?>(pools())

    private fun sdk() =
        WalletPqMigrationSdk(
            spendablePools = mockk<GetSpendableBalancePoolsUseCase> { every { observe() } returns source },
            confirmationDelayMillis = 0L
        )

    @Test
    fun balancesAreTheWalletsSpendablePoolsIncludingIronwood() =
        runBlocking<Unit> {
            val balances = sdk().observeBalances().first()

            assertEquals(Zatoshi(406_800_000L), balances.ironwood)
            assertEquals(Zatoshi(10_000_000L), balances.transparent)
        }

    @Test
    fun balancesFollowTheWalletWhenItChanges() =
        runBlocking<Unit> {
            val sdk = sdk()
            source.value = pools(ironwood = 5L)

            assertEquals(Zatoshi(5L), sdk.observeBalances().first().ironwood)
        }

    @Test
    fun proposalRejectsAnAmountAboveTheWalletsBalance() =
        runBlocking<Unit> {
            val failure =
                assertFailsWith<PqMigrationFailure> {
                    sdk().proposeMigration(
                        PqMigrationSelection(false, mapOf(PqSourcePool.IRONWOOD to Zatoshi(406_800_001L)))
                    )
                }

            assertEquals(PqMigrationException.AmountExceedsBalance(PqSourcePool.IRONWOOD), failure.reason)
        }

    @Test
    fun proposalCoversTransparentInFullAndTheChosenIronwoodAmount() =
        runBlocking<Unit> {
            val sdk = sdk()

            val proposal =
                sdk.proposeMigration(
                    PqMigrationSelection(true, mapOf(PqSourcePool.IRONWOOD to Zatoshi(100_000_000L)))
                )

            assertEquals(Zatoshi(110_000_000L), Zatoshi(proposal.fromPools.values.sumOf { it.value }))
            assertEquals(Zatoshi(110_000_000L - 20_000L), proposal.amountReceived)
        }

    @Test
    fun aSimulatedSubmitMovesTheAmountOutOfTheBalancesAndIntoThePqBalance() =
        runBlocking<Unit> {
            val sdk = sdk()
            val proposal = sdk.proposeMigration(sdk.defaultSelection())

            sdk.submitMigration(proposal, mockk(relaxed = true))

            assertEquals(Zatoshi(0L), sdk.observeBalances().first().transparent)
            assertEquals(proposal.amountReceived, sdk.observePqBalance().first())
            assertTrue(sdk.observeStatus().first() is cash.z.ecc.android.sdk.PqMigrationStatus.Completed)
        }
}
