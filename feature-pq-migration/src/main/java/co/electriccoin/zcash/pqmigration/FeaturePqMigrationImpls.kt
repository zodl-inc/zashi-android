package co.electriccoin.zcash.pqmigration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.dialogComposable
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountScreen
import co.electriccoin.zcash.ui.screen.pqmigration.progress.PqProgressArgs
import co.electriccoin.zcash.ui.screen.pqmigration.progress.PqProgressScreen
import co.electriccoin.zcash.ui.screen.pqmigration.review.PqReviewArgs
import co.electriccoin.zcash.ui.screen.pqmigration.review.PqReviewScreen
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsScreen

class PqMigrationNavContributorImpl : PqMigrationNavContributor {
    override fun contribute(navGraphBuilder: NavGraphBuilder) {
        with(navGraphBuilder) {
            composable<PqSelectFundsArgs> { PqSelectFundsScreen() }
            dialogComposable<PqEditAmountArgs> { PqEditAmountScreen() }
            composable<PqReviewArgs> { PqReviewScreen() }
            composable<PqProgressArgs> { PqProgressScreen() }
        }
    }
}

class PqMigrationEntryImpl(
    private val navigationRouter: NavigationRouter
) : PqMigrationEntry {
    override fun navigateToPqMigration() = navigationRouter.forward(PqSelectFundsArgs)
}
