package co.electriccoin.zcash.pqmigration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MIGRATION_ENABLED
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.shielded
import co.electriccoin.zcash.ui.common.usecase.GetPqTransparentBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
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
 * Entry points of the PQ migration. They are hidden in release builds ([PQ_MIGRATION_ENABLED]) and for every account
 * but a [ZodlAccount]: Keystone, Ledger and view-only accounts do not get the migration (no PCZT or hardware-wallet
 * path), so for them the address is never requested, the balance and the Home prompt stay empty.
 */
class PqMigrationEntryImpl(
    private val navigationRouter: NavigationRouter,
    private val synchronizerProvider: SynchronizerProvider,
    private val spendablePools: GetSpendableBalancePoolsUseCase,
    private val pqBalance: GetPqTransparentBalanceUseCase,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val accountDataSource: AccountDataSource,
) : PqMigrationEntry {
    override val isEnabled: Boolean = PQ_MIGRATION_ENABLED

    // Disabled builds and accounts without their own spending key never touch the synchronizer.
    override suspend fun getPqAddress(): String? {
        val account = accountDataSource.getSelectedAccount()
        return if (isEnabled && account is ZodlAccount) {
            synchronizerProvider.getSynchronizer().getPqTransparentAddress(account.sdkAccount)
        } else {
            null
        }
    }

    override fun observePqBalance(): Flow<Zatoshi?> =
        if (isEnabled) {
            combine(accountDataSource.selectedAccount, pqBalance.observe()) { account, balance ->
                balance?.spendable.takeIf { account is ZodlAccount }
            }.distinctUntilChanged()
        } else {
            flowOf(null)
        }

    override fun observeIsHomePromptVisible(): Flow<Boolean> =
        if (isEnabled) {
            combine(accountDataSource.selectedAccount, spendablePools.observe()) { account, pools ->
                account is ZodlAccount && pools != null && (pools.transparent.value > 0 || pools.shielded.value > 0)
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
