package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class PqMigrationEntryImplTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val entry = PqMigrationEntryImpl(router, FakePqMigrationSdk(), PqMigrationSelectionRepositoryImpl())

    @Test
    fun navigatesToSelectFunds() {
        entry.navigateToPqMigration()

        verify(exactly = 1) { router.forward(PqSelectFundsArgs) }
    }

    @Test
    fun quantumSafeBalanceStartsAtZero() =
        runBlocking<Unit> {
            assertEquals(Zatoshi(0L), entry.observePqBalance().first())
        }
}
