package co.electriccoin.zcash.pqmigration.di

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.pqmigration.PqMigrationEntryImpl
import co.electriccoin.zcash.pqmigration.PqMigrationNavContributorImpl
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepository
import co.electriccoin.zcash.ui.common.repository.PqMigrationRepositoryImpl
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.usecase.CreatePqMigrationProposalUseCase
import co.electriccoin.zcash.ui.common.usecase.SubmitPqMigrationUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountVM
import co.electriccoin.zcash.ui.screen.pqmigration.progress.PqProgressVM
import co.electriccoin.zcash.ui.screen.pqmigration.review.PqReviewVM
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsVM
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val featurePqMigrationModule =
    module {
        // Contract implementations (the ui-lib seam)
        singleOf(::PqMigrationNavContributorImpl) bind PqMigrationNavContributor::class
        singleOf(::PqMigrationEntryImpl) bind PqMigrationEntry::class

        // Replace with the real SDK implementation once core supports PQ transparent funds.
        single<PqMigrationSdk> { FakePqMigrationSdk() }

        singleOf(::PqMigrationSelectionRepositoryImpl) bind PqMigrationSelectionRepository::class

        singleOf(::PqMigrationRepositoryImpl) bind PqMigrationRepository::class

        factoryOf(::CreatePqMigrationProposalUseCase)
        singleOf(::SubmitPqMigrationUseCase)

        viewModelOf(::PqSelectFundsVM)
        viewModelOf(::PqReviewVM)
        viewModelOf(::PqProgressVM)
        viewModelOf(::PqEditAmountVM)
    }
