package co.electriccoin.zcash.pqmigration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.AccountBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.pqmigration.PQ_MIGRATION_ENABLED
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationEntry
import co.electriccoin.zcash.ui.common.pqmigration.PqMigrationNavContributor
import co.electriccoin.zcash.ui.common.pqmigration.PqMoveState
import co.electriccoin.zcash.ui.common.provider.IsPqBannerDismissedStorageProvider
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepository
import co.electriccoin.zcash.ui.common.repository.isMovable
import co.electriccoin.zcash.ui.common.repository.showsAnyRow
import co.electriccoin.zcash.ui.common.usecase.EnsurePqReceiversProvisionedUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqTransparentBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSelectedAccountBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveIsPqAvailableUseCase
import co.electriccoin.zcash.ui.common.usecase.PqProvisioning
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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
 * Entry points of the PQ migration. They are hidden until PQ is available ([ObserveIsPqAvailableUseCase]) and for
 * every account but a [ZodlAccount]: Keystone, Ledger and view-only accounts do not get the migration (no PCZT or
 * hardware-wallet path), so for them the address is never requested, the move state is null and the Home prompt stays
 * hidden.
 */
@Suppress("TooManyFunctions")
class PqMigrationEntryImpl(
    private val navigationRouter: NavigationRouter,
    private val synchronizerProvider: SynchronizerProvider,
    private val spendablePools: GetSpendableBalancePoolsUseCase,
    private val pqBalance: GetPqTransparentBalanceUseCase,
    private val selectionRepository: PqMigrationSelectionRepository,
    private val accountDataSource: AccountDataSource,
    private val isPqAvailable: ObserveIsPqAvailableUseCase,
    private val selectedAccountBalance: GetSelectedAccountBalanceUseCase,
    private val isBannerDismissed: IsPqBannerDismissedStorageProvider,
    private val getPqMinMovable: GetPqMinMovableUseCase,
    private val ensurePqReceiversProvisioned: EnsurePqReceiversProvisionedUseCase,
) : PqMigrationEntry {
    override val isEnabled: Boolean = PQ_MIGRATION_ENABLED

    // Disabled builds and accounts without their own spending key never touch the synchronizer.
    override suspend fun getPqAddress(): String? {
        val account = accountDataSource.getSelectedAccount()
        return if (isEnabled && account is ZodlAccount) {
            val synchronizer = synchronizerProvider.getSynchronizer()
            synchronizer.getPqTransparentAddress(account.sdkAccount)
                ?: provisionedPqAddress(synchronizer, account)
        } else {
            null
        }
    }

    /** The address once [EnsurePqReceiversProvisionedUseCase] has stored the receivers it is read from; null before. */
    private suspend fun provisionedPqAddress(synchronizer: Synchronizer, account: ZodlAccount): String? =
        if (ensurePqReceiversProvisioned(synchronizer) == PqProvisioning.PROVISIONED) {
            synchronizer.getPqTransparentAddress(account.sdkAccount)
        } else {
            null
        }

    override fun observeMoveState(): Flow<PqMoveState?> =
        combine(
            accountDataSource.selectedAccount,
            isPqAvailable.observe(),
            spendablePools.observe(),
            pqBalance.observe(),
            getPqMinMovable.observe(),
        ) { account, isAvailable, pools, pq, minMovable ->
            if (isAvailable && account is ZodlAccount && pools != null) {
                PqMoveState(
                    pqBalance = pq?.total ?: Zatoshi(0L),
                    hasMovableFunds = pools.showsAnyRow(minMovable)
                )
            } else {
                null
            }
        }.distinctUntilChanged()

    override fun observeIsHomePromptVisible(): Flow<Boolean> =
        combine(
            accountDataSource.selectedAccount,
            isPqAvailable.observe(),
            selectedAccountBalance.observe(),
            isBannerDismissed.observe(),
            getPqMinMovable.observe(),
        ) { account, isAvailable, balance, dismissed, minMovable ->
            isAvailable && account is ZodlAccount && dismissed != true && balance != null &&
                balance.isConfirmed() && balance.hasMovableFunds(minMovable)
        }.distinctUntilChanged()

    override fun clearSelection() = selectionRepository.clear()

    override fun navigateToHelp() = navigationRouter.forward(PqHelpArgs)

    override fun navigateToAddressInfo() = navigationRouter.forward(PqAddressInfoArgs)

    override fun navigateToAnnouncement() = navigationRouter.forward(PqAnnouncementArgs)

    override suspend fun navigateToPqMigration() {
        val pqTotal =
            pqBalance
                .observe()
                .filterNotNull()
                .first()
                .total
        if (pqTotal.value == 0L) {
            navigateToAnnouncement()
        } else {
            // Every visit starts from the default selection (transparent only, shielded at max).
            selectionRepository.clear()
            navigationRouter.forward(PqSelectFundsArgs)
        }
    }

    override fun onMoveCompleted() = dismissBanner()

    override fun onAnnouncementDismissed() = dismissBanner()

    private fun dismissBanner() {
        scope.launch { isBannerDismissed.store(true) }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

/** No pool of the account has a pending part: every fund the Home prompt counts is confirmed. */
private fun AccountBalance.isConfirmed() =
    listOf(sapling, orchard, ironwood).all { it.pending.value == 0L }

/**
 * Transparent alone is movable, or Sapling and Orchard together are. Ironwood (already quantum recoverable) and PQ
 * Transparent funds never count for the prompt.
 */
private fun AccountBalance.hasMovableFunds(minMovable: Zatoshi) =
    unshielded.isMovable(minMovable) ||
        Zatoshi(sapling.available.value + orchard.available.value).isMovable(minMovable)
