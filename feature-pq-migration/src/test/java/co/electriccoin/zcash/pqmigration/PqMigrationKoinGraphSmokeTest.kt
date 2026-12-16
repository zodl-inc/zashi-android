package co.electriccoin.zcash.pqmigration

import co.electriccoin.zcash.pqmigration.di.featurePqMigrationModule
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.migration.MigrationNavigator
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.provider.IsPqBannerDismissedStorageProvider
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.ExchangeRateRepository
import co.electriccoin.zcash.ui.common.repository.SwapRepository
import co.electriccoin.zcash.ui.common.repository.ZashiProposalRepository
import co.electriccoin.zcash.ui.common.usecase.EnsurePqReceiversProvisionedUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqTransparentBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSelectedAccountBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveIsPqAvailableUseCase
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.addressinfo.PqAddressInfoVM
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementArgs
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementVM
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountVM
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpVM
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
                    single { mockk<ZashiProposalRepository>(relaxed = true) }
                    single { mockk<AccountDataSource>(relaxed = true) }
                    single { mockk<ExchangeRateRepository>(relaxed = true) }
                    single { mockk<SwapRepository>(relaxed = true) }
                    single { mockk<GetSpendableBalancePoolsUseCase>(relaxed = true) }
                    single { mockk<GetPqTransparentBalanceUseCase>(relaxed = true) }
                    single { mockk<GetSelectedAccountBalanceUseCase>(relaxed = true) }
                    single { mockk<ObserveIsPqAvailableUseCase>(relaxed = true) }
                    single { mockk<EnsurePqReceiversProvisionedUseCase>(relaxed = true) }
                    single { mockk<IsPqBannerDismissedStorageProvider>(relaxed = true) }
                    single { mockk<SynchronizerProvider>(relaxed = true) }
                    single { mockk<MigrationNavigator>(relaxed = true) }
                }
            )
        }.koin

    @Test
    fun contractsResolve() {
        assertNotNull(koin.get<PqMigrationNavContributor>())
        assertNotNull(koin.get<PqMigrationEntry>())
    }

    @Test
    fun allViewModelsResolve() {
        assertNotNull(koin.get<PqSelectFundsVM>())
        assertNotNull(koin.get<PqEditAmountVM>())
        assertNotNull(koin.get<PqAnnouncementVM>())
        assertNotNull(koin.get<PqHelpVM>())
        assertNotNull(koin.get<PqAddressInfoVM>())
    }

    @Test
    fun entryOpensTheAnnouncementFromTheEntryPoints() {
        koin.get<PqMigrationEntry>().navigateToAnnouncement()

        verify(exactly = 1) { router.forward(PqAnnouncementArgs) }
    }
}
