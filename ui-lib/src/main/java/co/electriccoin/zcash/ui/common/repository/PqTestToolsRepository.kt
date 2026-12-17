package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.PqMockSynchronizer
import co.electriccoin.zcash.ui.common.pqmigration.PQ_TEST_TOOLS_ENABLED
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.provider.IsPqBannerDismissedStorageProvider
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

/**
 * What the debug menu forces for the PQ spending warning (MOB-2986), on top of the real detection from the proposal and
 * the account's balances, so testers can see the warning without holding PQ transparent funds. Test only.
 */
enum class PqSpendSimulation {
    /** No override: the warning follows the proposal and the account's balances. */
    OFF,

    /** Every Send, Pay and Swap from ZEC shows the warning as if PQ transparent funds alone paid for it. */
    PQ_ONLY,

    /** Every Send, Pay and Swap from ZEC shows the warning as if shielded and PQ transparent funds paid for it. */
    SHIELDED_PLUS_PQ,
}

/**
 * Debug-only tools so a tester can repeat the PQ flows and force states a wallet rarely reaches. Everything is inert
 * when [PQ_TEST_TOOLS_ENABLED] is false: the simulation stays [PqSpendSimulation.OFF] and the actions do nothing. The
 * fail-next-move switch and the faked move act only while the PQ mock is on
 * ([co.electriccoin.zcash.ui.common.pqmigration.PQ_MOCK_ENABLED]).
 */
interface PqTestToolsRepository {
    val spendSimulation: StateFlow<PqSpendSimulation>

    /** Whether the PQ mock will fail its next move. */
    fun observeFailNextMoveArmed(): Flow<Boolean>

    /** Off, PQ only, Shielded + PQ, and back to Off. */
    fun cycleSpendSimulation()

    suspend fun toggleFailNextMove()

    /**
     * Forgets the stored "banner dismissed" flag and the Select Funds choice, so the Home banner comes back, and, while
     * the PQ mock is on, the faked move, so the balances return to the wallet's real ones.
     */
    suspend fun resetMock()
}

@OptIn(ExperimentalCoroutinesApi::class)
class PqTestToolsRepositoryImpl(
    private val synchronizerProvider: SynchronizerProvider,
    private val isBannerDismissed: IsPqBannerDismissedStorageProvider,
    private val pqMigrationEntry: PqMigrationEntry,
    private val isEnabled: Boolean = PQ_TEST_TOOLS_ENABLED,
) : PqTestToolsRepository {
    override val spendSimulation = MutableStateFlow(PqSpendSimulation.OFF)

    override fun observeFailNextMoveArmed(): Flow<Boolean> =
        synchronizerProvider.synchronizer.flatMapLatest { synchronizer ->
            (synchronizer as? PqMockSynchronizer)?.failNextSubmitFlow ?: flowOf(false)
        }

    override fun cycleSpendSimulation() {
        if (!isEnabled) return
        spendSimulation.update {
            when (it) {
                PqSpendSimulation.OFF -> PqSpendSimulation.PQ_ONLY
                PqSpendSimulation.PQ_ONLY -> PqSpendSimulation.SHIELDED_PLUS_PQ
                PqSpendSimulation.SHIELDED_PLUS_PQ -> PqSpendSimulation.OFF
            }
        }
    }

    override suspend fun toggleFailNextMove() {
        if (!isEnabled) return
        val mock = synchronizerProvider.getSynchronizer() as? PqMockSynchronizer ?: return
        mock.failNextSubmit = !mock.failNextSubmit
    }

    override suspend fun resetMock() {
        if (!isEnabled) return
        (synchronizerProvider.getSynchronizer() as? PqMockSynchronizer)?.reset()
        isBannerDismissed.clear()
        pqMigrationEntry.clearSelection()
    }
}
