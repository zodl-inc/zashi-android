package co.electriccoin.zcash.ui.common.repository

import cash.z.ecc.android.sdk.PqMockSynchronizer
import cash.z.ecc.android.sdk.Synchronizer
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.provider.IsPqBannerDismissedStorageProvider
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PqTestToolsRepositoryImplTest {
    private val mock = mockk<PqMockSynchronizer>(relaxed = true)
    private val plain = mockk<Synchronizer>(relaxed = true)
    private val banner = mockk<IsPqBannerDismissedStorageProvider>(relaxed = true)
    private val entry = mockk<PqMigrationEntry>(relaxed = true)

    private fun provider(synchronizer: Synchronizer) =
        mockk<SynchronizerProvider>(relaxed = true) {
            every { this@mockk.synchronizer } returns MutableStateFlow(synchronizer)
            io.mockk.coEvery { getSynchronizer() } returns synchronizer
        }

    private fun repository(
        synchronizer: Synchronizer = mock,
        isEnabled: Boolean = true
    ) = PqTestToolsRepositoryImpl(provider(synchronizer), banner, entry, isEnabled)

    @Test
    fun reset_clears_the_mock_the_banner_flag_and_the_selection() =
        runTest {
            repository().resetMock()

            verify { mock.reset() }
            coVerify { banner.clear() }
            verify { entry.clearSelection() }
        }

    @Test
    fun the_simulation_cycles_off_pq_only_shielded_plus_pq_and_back() {
        val repository = repository()

        assertEquals(PqSpendSimulation.OFF, repository.spendSimulation.value)
        repository.cycleSpendSimulation()
        assertEquals(PqSpendSimulation.PQ_ONLY, repository.spendSimulation.value)
        repository.cycleSpendSimulation()
        assertEquals(PqSpendSimulation.SHIELDED_PLUS_PQ, repository.spendSimulation.value)
        repository.cycleSpendSimulation()
        assertEquals(PqSpendSimulation.OFF, repository.spendSimulation.value)
    }

    @Test
    fun toggling_the_failure_flips_the_flag_of_the_mock() =
        runTest {
            every { mock.failNextSubmit } returns false

            repository().toggleFailNextMove()

            verify { mock.failNextSubmit = true }
        }

    @Test
    fun nothing_happens_when_the_tools_are_disabled() =
        runTest {
            val repository = repository(isEnabled = false)

            repository.cycleSpendSimulation()
            repository.resetMock()
            repository.toggleFailNextMove()

            assertEquals(PqSpendSimulation.OFF, repository.spendSimulation.value)
            verify(exactly = 0) { mock.reset() }
            coVerify(exactly = 0) { banner.clear() }
            verify(exactly = 0) { entry.clearSelection() }
        }

    @Test
    fun a_plain_synchronizer_is_left_alone_but_the_banner_and_selection_are_cleared() =
        runTest {
            repository(synchronizer = plain).resetMock()

            coVerify { banner.clear() }
            verify { entry.clearSelection() }
        }
}
