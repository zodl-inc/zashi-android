package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.FakePqMigrationSdk
import cash.z.ecc.android.sdk.PqMigrationBalances
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.screen.pqmigration.addressinfo.PqAddressInfoArgs
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementArgs
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class PqMigrationEntryImplTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val selection = PqMigrationSelectionRepositoryImpl()

    private fun entry(
        account: WalletAccount = mockk<ZodlAccount>(),
        sdk: FakePqMigrationSdk = FakePqMigrationSdk()
    ) = PqMigrationEntryImpl(
        navigationRouter = router,
        pqMigrationSdk = sdk,
        selectionRepository = selection,
        accountDataSource = mockk<AccountDataSource> { every { selectedAccount } returns MutableStateFlow(account) },
    )

    @Test
    fun navigatesToSelectFundsWithTheDefaultSelection() {
        selection.onShieldedToggled()

        entry().navigateToPqMigration()

        verify(exactly = 1) { router.forward(PqSelectFundsArgs) }
        assertEquals(false, selection.selection.value.includeShielded)
    }

    @Test
    fun opensTheAddressExplainer() {
        entry().navigateToAddressInfo()

        verify(exactly = 1) { router.forward(PqAddressInfoArgs) }
    }

    @Test
    fun opensTheAnnouncementSheet() {
        entry().navigateToAnnouncement()

        verify(exactly = 1) { router.forward(PqAnnouncementArgs) }
    }

    @Test
    fun quantumSafeBalanceStartsAtZero() =
        runBlocking<Unit> {
            assertEquals(Zatoshi(0L), entry().observePqBalance().first())
        }

    @Test
    fun homePromptShowsForASpendableWalletWithFundsToMove() =
        runBlocking<Unit> {
            assertEquals(true, entry().observeIsHomePromptVisible().first())
        }

    @Test
    fun homePromptHidesWithoutAnythingToMoveOrWithoutASpendingKey() =
        runBlocking<Unit> {
            val empty = Zatoshi(0L)
            val noFunds = FakePqMigrationSdk(PqMigrationBalances(empty, empty, empty, empty))

            assertEquals(false, entry(sdk = noFunds).observeIsHomePromptVisible().first())
            assertEquals(false, entry(account = mockk<ViewOnlyAccount>()).observeIsHomePromptVisible().first())
        }
}
