package co.electriccoin.zcash.pqmigration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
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
import co.electriccoin.zcash.ui.common.repository.shielded
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetPqMinMovableUseCase
import co.electriccoin.zcash.ui.common.usecase.GetPqTransparentBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSelectedAccountBalanceUseCase
import co.electriccoin.zcash.ui.common.usecase.GetSpendableBalancePoolsUseCase
import co.electriccoin.zcash.ui.common.usecase.ObserveIsPqAvailableUseCase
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
 * Entry points of the PQ migration. They are hidden until PQ is available ([ObserveIsPqAvailableUseCase]: the build
 * enables it and NU8 is active, or the PQ mock is on) and for every account but a [ZodlAccount]: Keystone, Ledger and
 * view-only accounts do not get the migration (no PCZT or hardware-wallet path), so for them the address is never
 * requested, the move state is null and the Home prompt stays hidden.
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

    override fun observeMoveState(): Flow<PqMoveState?> =
        combine(
            accountDataSource.selectedAccount,
            isPqAvailable.observe(),
            spendablePools.observe(),
            pqBalance.observe(),
        ) { account, isAvailable, pools, pq ->
            if (isAvailable && account is ZodlAccount && pools != null) {
                PqMoveState(
                    pqBalance = pq?.total ?: Zatoshi(0L),
                    hasMovableFunds = pools.hasMovableFunds()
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

/**
 * Any pool the move can draw from (Transparent, Sapling, Orchard or Ironwood) holds a spendable balance. The More row
 * and the pool balances tile are not gated by the movable threshold (MOB-2974): Select Funds checks it on the ticked
 * total, and only the Home prompt applies it up front.
 */
private fun BalancePools.hasMovableFunds() = transparent.value > 0 || shielded.value > 0

/** No pool of the account has a pending part: every fund the Home prompt counts is confirmed. */
private fun AccountBalance.isConfirmed() =
    listOf(sapling, orchard, ironwood).all { it.pending.value == 0L }

/**
 * Transparent, Sapling and Orchard together are movable: one move is one transaction with one fee. Ironwood (already
 * quantum recoverable) and PQ Transparent funds do not count for the prompt.
 */
private fun AccountBalance.hasMovableFunds(minMovable: Zatoshi) =
    Zatoshi(unshielded.value + sapling.available.value + orchard.available.value).isMovable(minMovable)
