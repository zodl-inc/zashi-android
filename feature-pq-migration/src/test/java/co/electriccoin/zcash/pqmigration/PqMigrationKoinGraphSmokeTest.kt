package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.pqmigration.di.featurePqMigrationModule
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.ZashiSpendingKeyDataSource
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.repository.BiometricRepository
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountVM
import co.electriccoin.zcash.ui.screen.pqmigration.progress.PqProgressVM
import co.electriccoin.zcash.ui.screen.pqmigration.review.PqReviewVM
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
            modules(
                featurePqMigrationModule,
                module {
                    // Dependencies the module takes from ui-lib.
                    single<NavigationRouter> { router }
                    single { mockk<NavigateToErrorUseCase>(relaxed = true) }
                    single { mockk<ZashiSpendingKeyDataSource>(relaxed = true) }
                    single { mockk<BiometricRepository>(relaxed = true) }
                }
            )
        }.koin

    @Test
    fun contractsAndSdkResolve() {
        assertNotNull(koin.get<PqMigrationNavContributor>())
        assertNotNull(koin.get<PqMigrationEntry>())
        assertNotNull(koin.get<PqMigrationSdk>())
    }

    @Test
    fun allViewModelsResolve() {
        assertNotNull(koin.get<PqSelectFundsVM>())
        assertNotNull(koin.get<PqEditAmountVM>())
        assertNotNull(koin.get<PqReviewVM>())
        assertNotNull(koin.get<PqProgressVM>())
    }

    @Test
    fun entryOpensSelectFunds() {
        koin.get<PqMigrationEntry>().navigateToPqMigration()

        verify(exactly = 1) { router.forward(PqSelectFundsArgs) }
    }
}
