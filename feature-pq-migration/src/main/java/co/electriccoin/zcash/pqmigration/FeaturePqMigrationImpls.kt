package co.electriccoin.zcash.pqmigration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import cash.z.ecc.android.sdk.PqMigrationSdk
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.dialogComposable
import co.electriccoin.zcash.ui.screen.pqmigration.addressinfo.PqAddressInfoArgs
import co.electriccoin.zcash.ui.screen.pqmigration.addressinfo.PqAddressInfoScreen
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementArgs
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementScreen
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountScreen
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpArgs
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpScreen
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

class PqMigrationNavContributorImpl : PqMigrationNavContributor {
    override fun contribute(navGraphBuilder: NavGraphBuilder) {
        with(navGraphBuilder) {
            composable<PqSelectFundsArgs> { PqSelectFundsScreen() }
            dialogComposable<PqEditAmountArgs> { PqEditAmountScreen() }
            dialogComposable<PqAnnouncementArgs> { PqAnnouncementScreen() }
            dialogComposable<PqHelpArgs> { PqHelpScreen() }
            dialogComposable<PqAddressInfoArgs> { PqAddressInfoScreen() }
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
    private val accountDataSource: AccountDataSource,
) : PqMigrationEntry {
    override val isEnabled: Boolean = PQ_MIGRATION_ENABLED

    // Disabled builds and accounts without their own spending key never touch the SDK.
    override suspend fun getPqAddress(): String? =
        if (isEnabled && accountDataSource.getSelectedAccount() is ZodlAccount) pqMigrationSdk.getPqAddress() else null

    override fun observePqBalance(): Flow<Zatoshi?> =
        if (isEnabled) {
            combine(accountDataSource.selectedAccount, pqMigrationSdk.observePqBalance()) { account, balance ->
                balance.takeIf { account is ZodlAccount }
            }.distinctUntilChanged()
        } else {
            flowOf(null)
        }

    override fun observeIsHomePromptVisible(): Flow<Boolean> =
        if (isEnabled) {
            combine(accountDataSource.selectedAccount, pqMigrationSdk.observeBalances()) { account, balances ->
                account is ZodlAccount && (balances.transparent.value > 0 || balances.shielded.value > 0)
            }.distinctUntilChanged()
        } else {
            flowOf(false)
        }

    override fun navigateToHelp() = navigationRouter.forward(PqHelpArgs)

    override fun navigateToAddressInfo() = navigationRouter.forward(PqAddressInfoArgs)

    override fun navigateToAnnouncement() = navigationRouter.forward(PqAnnouncementArgs)

    override fun navigateToPqMigration() {
        // Every visit starts from the default selection (transparent only, shielded at max).
        selectionRepository.clear()
        navigationRouter.forward(PqSelectFundsArgs)
    }
}
