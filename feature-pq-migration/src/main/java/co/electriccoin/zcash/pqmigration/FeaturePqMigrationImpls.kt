package co.electriccoin.zcash.pqmigration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import cash.z.ecc.android.sdk.PqMigrationSdk
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.dialogComposable
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountScreen
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsScreen

class PqMigrationNavContributorImpl : PqMigrationNavContributor {
    override fun contribute(navGraphBuilder: NavGraphBuilder) {
        with(navGraphBuilder) {
            composable<PqSelectFundsArgs> { PqSelectFundsScreen() }
            dialogComposable<PqEditAmountArgs> { PqEditAmountScreen() }
        }
    }
}

/**
 * Entry points stay hidden in release builds: until core supports PQ transparent funds the SDK behind the flow is
 * a fake, so it must not be reachable by users. Replace with a real flag once the real implementation lands.
 */
val PQ_MIGRATION_ENABLED = BuildConfig.DEBUG

class PqMigrationEntryImpl(
    private val navigationRouter: NavigationRouter,
    private val pqMigrationSdk: PqMigrationSdk,
    private val selectionRepository: PqMigrationSelectionRepository,
) : PqMigrationEntry {
    override val isEnabled: Boolean = PQ_MIGRATION_ENABLED

    override suspend fun getPqAddress() = pqMigrationSdk.getPqAddress().takeIf { isEnabled }

    override fun observePqBalance() = pqMigrationSdk.observePqBalance()

    override fun navigateToPqMigration() {
        // Every visit starts from the default selection (transparent only, shielded at max).
        selectionRepository.clear()
        navigationRouter.forward(PqSelectFundsArgs)
    }
}
