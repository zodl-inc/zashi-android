package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.PqMigrationException
import cash.z.ecc.android.sdk.PqMigrationFailure
import cash.z.ecc.android.sdk.PqMigrationProposal
import cash.z.ecc.android.sdk.PqMigrationSdk
import cash.z.ecc.android.sdk.PqMigrationSelection
import cash.z.ecc.android.sdk.PqMigrationStatus
import cash.z.ecc.android.sdk.PqSourcePool
import cash.z.ecc.android.sdk.model.TransactionId
import cash.z.ecc.android.sdk.model.UnifiedSpendingKey
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * The [PqMigrationSdk] the app uses: it reads the wallet for real and simulates what core cannot do yet. One place to
 * swap each simulated part for its Rust-backed call as the capability lands in the dependencies. Keep this table
 * current:
 *
 * | member               | now                                         | replaced by                          |
 * |----------------------|---------------------------------------------|--------------------------------------|
 * | [observeBalances]    | REAL: spendable per pool of the account     | (done)                               |
 * | [defaultSelection]   | REAL: whole transparent balance             | (done)                               |
 * | [getPqAddress]       | SIMULATED: fixed placeholder address        | PQ address derivation (librustzcash) |
 * | [proposeMigration]   | REAL validation, SIMULATED fee and outputs  | a proposal with a PQ output          |
 * | [submitMigration]    | SIMULATED: nothing is signed or broadcast   | build, sign, broadcast               |
 * | [observePqBalance]   | SIMULATED: what this session "moved"        | wallet balance at the PQ address     |
 * | [observeStatus]      | SIMULATED                                   | transaction status tracking          |
 *
 * While submit is simulated, the amounts it "moves" are subtracted from [observeBalances], so the flow looks coherent;
 * the wallet itself is untouched, so a restart brings the real balances back.
 */
class WalletPqMigrationSdk(
    private val spendablePools: GetSpendableBalancePoolsUseCase,
    private val fee: Zatoshi = SIMULATED_FEE,
    private val confirmationDelayMillis: Long = SIMULATED_CONFIRMATION_MILLIS,
    private val clock: () -> Long = System::currentTimeMillis,
) : PqMigrationSdk {
    private val moved = MutableStateFlow(NOTHING_MOVED)
    private val pqBalance = MutableStateFlow(Zatoshi(0L))
    private val status = MutableStateFlow<PqMigrationStatus>(PqMigrationStatus.Idle)

    // SIMULATED until core derives the PQ address.
    override suspend fun getPqAddress(): String? = FakePqMigrationSdk.FAKE_PQ_ADDRESS

    // REAL balances, minus what a simulated submit has "moved" in this session.
    override fun observeBalances(): Flow<PqMigrationBalances> =
        combine(spendablePools.observe().filterNotNull(), moved) { pools, moved ->
            fun left(
                pool: PqSourcePool,
                balance: Zatoshi
            ) = Zatoshi((balance.value - (moved[pool]?.value ?: 0L)).coerceAtLeast(0L))
            PqMigrationBalances(
                transparent = left(PqSourcePool.TRANSPARENT, pools.transparent),
                orchard = left(PqSourcePool.ORCHARD, pools.orchard),
                sapling = left(PqSourcePool.SAPLING, pools.sapling),
                ironwood = left(PqSourcePool.IRONWOOD, pools.ironwood),
            )
        }

    // SIMULATED until the wallet tracks funds at the PQ address.
    override fun observePqBalance(): Flow<Zatoshi> = pqBalance.asStateFlow()

    override suspend fun defaultSelection() =
        PqMigrationSelection(includeTransparent = true, shieldedAmounts = emptyMap())

    override suspend fun proposeMigration(selection: PqMigrationSelection): PqMigrationProposal {
        val current = currentBalances()
        val from = mutableMapOf<PqSourcePool, Zatoshi>()
        if (selection.includeTransparent && current.transparent.value > 0) {
            from[PqSourcePool.TRANSPARENT] = current.transparent
        }
        selection.shieldedAmounts.forEach { (pool, amount) ->
            if (amount.value > current[pool].value) {
                throw PqMigrationFailure(PqMigrationException.AmountExceedsBalance(pool))
            }
            if (amount.value > 0) from[pool] = amount
        }
        val total = from.values.sumOf { it.value }
        if (total == 0L) throw PqMigrationFailure(PqMigrationException.NothingSelected)
        if (total <= fee.value) throw PqMigrationFailure(PqMigrationException.AmountBelowFee)
        return PqMigrationProposal(
            selection = selection,
            fromPools = from,
            destinationAddress = requireNotNull(getPqAddress()) { "PQ address is not available" },
            fee = fee,
            amountReceived = Zatoshi(total - fee.value)
        )
    }

    // SIMULATED: nothing is signed or broadcast; blocks for the confirmation delay like the progress screen expects.
    override suspend fun submitMigration(
        proposal: PqMigrationProposal,
        usk: UnifiedSpendingKey
    ): TransactionId {
        check(status.value !is PqMigrationStatus.Moving) { "A migration is already in flight" }
        val txId = TransactionId.new(ByteArray(TX_ID_SIZE) { (it + 1).toByte() })
        status.value = PqMigrationStatus.Moving(txId, proposal)
        delay(confirmationDelayMillis)
        moved.update { current ->
            PqSourcePool.entries.associateWith { pool ->
                Zatoshi((current[pool]?.value ?: 0L) + (proposal.fromPools[pool]?.value ?: 0L))
            }
        }
        pqBalance.update { Zatoshi(it.value + proposal.amountReceived.value) }
        status.value = PqMigrationStatus.Completed(txId, proposal, clock())
        return txId
    }

    override fun observeStatus(): Flow<PqMigrationStatus> = status.asStateFlow()

    private suspend fun currentBalances(): PqMigrationBalances = observeBalances().first()

    private companion object {
        val SIMULATED_FEE = Zatoshi(20_000L)
        const val SIMULATED_CONFIRMATION_MILLIS = 3_000L
        const val TX_ID_SIZE = 32
        val NOTHING_MOVED: Map<PqSourcePool, Zatoshi> = emptyMap()
    }
}
