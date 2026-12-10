package co.electriccoin.zcash.ui.common.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** A [PqTestToolsRepository] for view model tests: the simulation is whatever the test sets. */
class FakePqTestToolsRepository(
    simulation: PqSpendSimulation = PqSpendSimulation.OFF,
    failArmed: Boolean = false,
) : PqTestToolsRepository {
    override val spendSimulation = MutableStateFlow(simulation)
    val failNextMoveArmed = MutableStateFlow(failArmed)
    var resets = 0

    override fun observeFailNextMoveArmed(): Flow<Boolean> = failNextMoveArmed

    override fun cycleSpendSimulation() {
        spendSimulation.value =
            when (spendSimulation.value) {
                PqSpendSimulation.OFF -> PqSpendSimulation.PQ_ONLY
                PqSpendSimulation.PQ_ONLY -> PqSpendSimulation.SHIELDED_PLUS_PQ
                PqSpendSimulation.SHIELDED_PLUS_PQ -> PqSpendSimulation.OFF
            }
    }

    override suspend fun toggleFailNextMove() {
        failNextMoveArmed.value = !failNextMoveArmed.value
    }

    override suspend fun resetMock() {
        resets++
    }
}
