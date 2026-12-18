package co.electriccoin.zcash.tpqmigration

import co.electriccoin.zcash.tpqmigration.di.featureTPQMigrationModule
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.migration.MigrationNavigator
import co.electriccoin.zcash.ui.common.provider.IsTPQBannerDismissedStorageProvider
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.ExchangeRateRepository
import co.electriccoin.zcash.ui.common.repository.SwapRepository
import co.electriccoin.zcash.ui.common.repository.ZashiProposalRepository
import co.electriccoin.zcash.ui.common.tpqmigration.TPQMigrationEntry
import co.electriccoin.zcash.ui.common.tpqmigration.TPQMigrationNavContributor
import co.electriccoin.zcash.ui.common.usecase.GetSelectedAccountBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.usecase.GetTPQBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveIsTPQAvailableUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveIsTPQMovePendingUseCase
import co.electriccoin.zcash.ui.screen.error.NavigateToErrorUseCase
import co.electriccoin.zcash.ui.screen.tpqmigration.addressinfo.TPQAddressInfoVM
import co.electriccoin.zcash.ui.screen.tpqmigration.announcement.TPQAnnouncementArgs
import co.electriccoin.zcash.ui.screen.tpqmigration.announcement.TPQAnnouncementVM
import co.electriccoin.zcash.ui.screen.tpqmigration.editamount.TPQEditAmountVM
import co.electriccoin.zcash.ui.screen.tpqmigration.help.TPQHelpVM
import co.electriccoin.zcash.ui.screen.tpqmigration.selectfunds.TPQSelectFundsVM
import io.mockk.mockk
import io.mockk.verify
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

class TPQMigrationKoinGraphSmokeTest {
    private val router = mockk<NavigationRouter>(relaxed = true)

    private val koin =
        koinApplication {
            modules(
                featureTPQMigrationModule,
                module {
                    single<NavigationRouter> { router }
                    single { mockk<NavigateToErrorUseCase>(relaxed = true) }
                    single { mockk<ZashiProposalRepository>(relaxed = true) }
                    single { mockk<AccountDataSource>(relaxed = true) }
                    single { mockk<ExchangeRateRepository>(relaxed = true) }
                    single { mockk<SwapRepository>(relaxed = true) }
                    single { mockk<GetSpendableBalancePoolsUseCase>(relaxed = true) }
                    single { mockk<GetTPQBalanceUseCase>(relaxed = true) }
                    single { mockk<GetSelectedAccountBalanceUseCase>(relaxed = true) }
                    single { mockk<ObserveIsTPQAvailableUseCase>(relaxed = true) }
                    single { mockk<ObserveIsTPQMovePendingUseCase>(relaxed = true) }
                    single { mockk<IsTPQBannerDismissedStorageProvider>(relaxed = true) }
                    single { mockk<SynchronizerProvider>(relaxed = true) }
                    single { mockk<MigrationNavigator>(relaxed = true) }
                }
            )
        }.koin

    @Test
    fun contractsResolve() {
        assertNotNull(koin.get<TPQMigrationNavContributor>())
        assertNotNull(koin.get<TPQMigrationEntry>())
    }

    @Test
    fun allViewModelsResolve() {
        assertNotNull(koin.get<TPQSelectFundsVM>())
        assertNotNull(koin.get<TPQEditAmountVM>())
        assertNotNull(koin.get<TPQAnnouncementVM>())
        assertNotNull(koin.get<TPQHelpVM>())
        assertNotNull(koin.get<TPQAddressInfoVM>())
    }

    @Test
    fun entryOpensTheAnnouncementFromTheEntryPoints() {
        koin.get<TPQMigrationEntry>().navigateToAnnouncement()

        verify(exactly = 1) { router.forward(TPQAnnouncementArgs) }
    }
}
