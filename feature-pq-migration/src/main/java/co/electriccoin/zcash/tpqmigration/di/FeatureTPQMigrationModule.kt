package co.electriccoin.zcash.tpqmigration.di

import co.electriccoin.zcash.tpqmigration.TPQMigrationEntryImpl
import co.electriccoin.zcash.tpqmigration.TPQMigrationNavContributorImpl
import co.electriccoin.zcash.ui.common.repository.TPQMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.TPQMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.tpqmigration.TPQMigrationEntry
import co.electriccoin.zcash.ui.common.tpqmigration.TPQMigrationNavContributor
import co.electriccoin.zcash.ui.common.usecase.CreateTPQMigrationProposalUseCase
import co.electriccoin.zcash.ui.common.usecase.GetTPQMinMovableUseCase
import co.electriccoin.zcash.ui.screen.tpqmigration.addressinfo.TPQAddressInfoVM
import co.electriccoin.zcash.ui.screen.tpqmigration.announcement.TPQAnnouncementVM
import co.electriccoin.zcash.ui.screen.tpqmigration.editamount.TPQEditAmountVM
import co.electriccoin.zcash.ui.screen.tpqmigration.help.TPQHelpVM
import co.electriccoin.zcash.ui.screen.tpqmigration.selectfunds.TPQSelectFundsVM
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * [GetTPQMinMovableUseCase] is registered with explicit arguments: its fee lookups have defaults, which Koin's
 * constructor reference would try to resolve.
 */
val featureTPQMigrationModule =
    module {
        singleOf(::TPQMigrationNavContributorImpl) bind TPQMigrationNavContributor::class
        singleOf(::TPQMigrationEntryImpl) bind TPQMigrationEntry::class

        singleOf(::TPQMigrationSelectionRepositoryImpl) bind TPQMigrationSelectionRepository::class

        single { GetTPQMinMovableUseCase(get(), get()) }
        factoryOf(::CreateTPQMigrationProposalUseCase)

        viewModelOf(::TPQSelectFundsVM)
        viewModelOf(::TPQEditAmountVM)
        viewModelOf(::TPQAnnouncementVM)
        viewModelOf(::TPQHelpVM)
        viewModelOf(::TPQAddressInfoVM)
    }
