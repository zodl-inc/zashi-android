package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.pqmigration.di.featurePqMigrationModule
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsVM
import io.mockk.mockk
import io.mockk.verify
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

class PqMigrationKoinGraphSmokeTest {
    private val router = mockk<NavigationRouter>(relaxed = true)

    private val koin =
        koinApplication {
            modules(featurePqMigrationModule, module { single<NavigationRouter> { router } })
        }.koin

    @Test
    fun contractsAndSdkResolve() {
        assertNotNull(koin.get<PqMigrationNavContributor>())
        assertNotNull(koin.get<PqMigrationEntry>())
        assertNotNull(koin.get<PqMigrationSdk>())
    }

    @Test
    fun selectFundsBackNavigatesBack() {
        koin
            .get<PqSelectFundsVM>()
            .state.value
            .onBack()

        verify(exactly = 1) { router.back() }
    }

    @Test
    fun entryOpensSelectFunds() {
        koin.get<PqMigrationEntry>().navigateToPqMigration()

        verify(exactly = 1) { router.forward(PqSelectFundsArgs) }
    }
}
