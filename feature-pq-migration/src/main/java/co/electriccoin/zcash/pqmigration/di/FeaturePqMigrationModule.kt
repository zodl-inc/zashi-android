package co.electriccoin.zcash.pqmigration.di

import co.electriccoin.zcash.pqmigration.PqMigrationEntryImpl
import co.electriccoin.zcash.pqmigration.PqMigrationNavContributorImpl
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.usecase.CreatePqMigrationProposalUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.addressinfo.PqAddressInfoVM
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementVM
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountVM
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpVM
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsVM
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * [GetPqMinMovableUseCase] is registered with explicit arguments: its fee lookups have defaults, which Koin's
 * constructor reference would try to resolve.
 */
val featurePqMigrationModule =
    module {
        // Contract implementations (the ui-lib seam)
        singleOf(::PqMigrationNavContributorImpl) bind PqMigrationNavContributor::class
        singleOf(::PqMigrationEntryImpl) bind PqMigrationEntry::class

        singleOf(::PqMigrationSelectionRepositoryImpl) bind PqMigrationSelectionRepository::class

        single { GetPqMinMovableUseCase(get(), get()) }
        factoryOf(::CreatePqMigrationProposalUseCase)

        viewModelOf(::PqSelectFundsVM)
        viewModelOf(::PqEditAmountVM)
        viewModelOf(::PqAnnouncementVM)
        viewModelOf(::PqHelpVM)
        viewModelOf(::PqAddressInfoVM)
    }
