package co.electriccoin.zcash.pqmigration

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.Account
import cash.z.ecc.android.sdk.model.PqTransparentBalance
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.datasource.AccountDataSource
import co.electriccoin.zcash.ui.common.model.KeystoneAccount
import co.electriccoin.zcash.ui.common.model.LedgerAccount
import co.electriccoin.zcash.ui.common.model.ViewOnlyAccount
import co.electriccoin.zcash.ui.common.model.WalletAccount
import co.electriccoin.zcash.ui.common.model.ZodlAccount
import co.electriccoin.zcash.ui.common.provider.SynchronizerProvider
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.spendablePoolsOf
import co.electriccoin.zcash.ui.common.testPools
import co.electriccoin.zcash.ui.common.usecase.BalancePools
import co.electriccoin.zcash.ui.common.usecase.GetPqTransparentBalanceUseCase
import co.electriccoin.zcash.ui.screen.pqmigration.addressinfo.PqAddressInfoArgs
import co.electriccoin.zcash.ui.screen.pqmigration.announcement.PqAnnouncementArgs
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PqMigrationEntryImplTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val selection = PqMigrationSelectionRepositoryImpl()
    private val sdkAccount = mockk<Account>()
    private val fakeSynchronizer =
        mockk<Synchronizer> { coEvery { getPqTransparentAddress(any()) } returns PQ_ADDRESS }

    private fun entry(
        account: WalletAccount = zodl(),
        pools: BalancePools = testPools(),
        pq: PqTransparentBalance? = PqTransparentBalance(Zatoshi(7L), Zatoshi(3L)),
    ) = PqMigrationEntryImpl(
        navigationRouter = router,
        synchronizerProvider = mockk<SynchronizerProvider> { coEvery { getSynchronizer() } returns fakeSynchronizer },
        spendablePools = spendablePoolsOf(pools),
        pqBalance = mockk<GetPqTransparentBalanceUseCase> { every { observe() } returns flowOf(pq) },
        selectionRepository = selection,
        accountDataSource =
            mockk<AccountDataSource> {
                every { selectedAccount } returns MutableStateFlow(account)
                coEvery { getSelectedAccount() } returns account
            },
    )

    private fun zodl() = mockk<ZodlAccount> { every { sdkAccount } returns this@PqMigrationEntryImplTest.sdkAccount }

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
    fun theAddressComesFromTheSynchronizerForAZodlAccount() =
        runBlocking<Unit> {
            assertEquals(PQ_ADDRESS, entry().getPqAddress())
            coVerify(exactly = 1) { fakeSynchronizer.getPqTransparentAddress(sdkAccount) }
        }

    @Test
    fun theQuantumSafeBalanceIsTheTotalWithPendingOfTheSelectedAccount() =
        runBlocking<Unit> {
            assertEquals(Zatoshi(10L), entry().observePqBalance().first())
        }

    @Test
    fun homePromptShowsForASpendableWalletWithFundsToMove() =
        runBlocking<Unit> {
            assertEquals(true, entry().observeIsHomePromptVisible().first())
        }

    @Test
    fun homePromptHidesWithoutAnythingToMove() =
        runBlocking<Unit> {
            val empty = testPools(transparent = 0L, orchard = 0L, sapling = 0L, ironwood = 0L)

            assertEquals(false, entry(pools = empty).observeIsHomePromptVisible().first())
        }

    // Keystone, Ledger and view-only accounts do not get the PQ migration: nothing is requested, shown or counted.
    @Test
    fun everyEntryPointIsHiddenForKeystoneLedgerAndViewOnlyAccounts() =
        runBlocking<Unit> {
            listOf<WalletAccount>(mockk<KeystoneAccount>(), mockk<LedgerAccount>(), mockk<ViewOnlyAccount>())
                .forEach { account ->
                    val entry = entry(account = account)

                    assertNull(entry.getPqAddress(), "address for $account")
                    assertNull(entry.observePqBalance().first(), "balance for $account")
                    assertEquals(false, entry.observeIsHomePromptVisible().first(), "prompt for $account")
                }
            coVerify(exactly = 0) { fakeSynchronizer.getPqTransparentAddress(any()) }
        }

    private companion object {
        const val PQ_ADDRESS = "tu1pqaddress"
    }
}
