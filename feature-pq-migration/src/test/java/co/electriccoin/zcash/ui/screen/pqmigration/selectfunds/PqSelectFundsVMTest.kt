package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import cash.z.ecc.android.sdk.model.TransactionPool
import cash.z.ecc.android.sdk.model.Zatoshi
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.TEST_MIN_MOVABLE
import co.electriccoin.zcash.ui.common.minMovableOf
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.common.spendablePoolsOf
import co.electriccoin.zcash.ui.common.testPools
import co.electriccoin.zcash.ui.common.usecase.CreatePqMigrationProposalUseCase
import co.electriccoin.zcash.ui.design.R
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.pqmigration.editamount.PqEditAmountArgs
import co.electriccoin.zcash.ui.screen.pqmigration.help.PqHelpArgs
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PqSelectFundsVMTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val repository = PqMigrationSelectionRepositoryImpl()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val createProposal = mockk<CreatePqMigrationProposalUseCase>(relaxed = true)

    private fun vm() = PqSelectFundsVM(router, repository, spendablePoolsOf(), createProposal, minMovableOf())

    @Test
    fun startsWithTransparentCheckedShieldedUncheckedAndNoEditButton() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            val state = assertNotNull(vm.state.value)
            assertTrue(state.transparent().isChecked)
            assertFalse(state.shielded().isChecked)
            assertNull(state.transparent().editAmountButton)
            assertNull(state.shielded().editAmountButton)
            // The "limited support" hint is always there; the warning only with shielded funds.
            assertEquals(1, state.notes.size)
            assertTrue(state.notes.none { it.isWarning })
            assertTrue(state.reviewButton.isEnabled)
        }

    @Test
    fun checkingShieldedShowsEditAmountAndDisclaimer() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).shielded().onClick()

            val state = assertNotNull(vm.state.value)
            assertTrue(state.shielded().isChecked)
            assertNotNull(state.shielded().editAmountButton)
            assertTrue(state.notes.any { it.isWarning })
            // The transparent pool never offers an amount edit.
            assertNull(state.transparent().editAmountButton)
        }

    @Test
    fun theShieldedCardIsDimmedOnlyWhileItIsUnticked() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            val unticked = assertNotNull(vm.state.value)
            assertTrue(unticked.shielded().isDimmed)
            assertFalse(unticked.transparent().isDimmed)

            unticked.shielded().onClick()

            val ticked = assertNotNull(vm.state.value)
            assertFalse(ticked.shielded().isDimmed)
            assertFalse(ticked.transparent().isDimmed)

            ticked.transparent().onClick()

            assertFalse(assertNotNull(vm.state.value).transparent().isDimmed)
        }

    @Test
    fun reviewIsDisabledWhenNothingIsSelected() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).transparent().onClick()

            val state = assertNotNull(vm.state.value)
            assertFalse(state.reviewButton.isEnabled)
            // Nothing selected: the design reads "0 ZEC", not "0.000 ZEC".
            assertEquals(stringRes(R.string.pqMigration_selectFunds_zeroTotal), state.total)
        }

    @Test
    fun editAmountOpensTheDrawer() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }
            assertNotNull(vm.state.value).shielded().onClick()

            assertNotNull(assertNotNull(vm.state.value).shielded().editAmountButton).onClick()

            verify(exactly = 1) { router.forward(PqEditAmountArgs) }
        }

    @Test
    fun helpButtonOpensTheHelpSheet() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).helpButton.onClick()

            verify(exactly = 1) { router.forward(PqHelpArgs) }
        }

    @Test
    fun reviewBuildsTheProposal() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }

            assertNotNull(vm.state.value).reviewButton.onClick()

            coVerify(exactly = 1) { createProposal() }
        }

    @Test
    fun backClearsTheSelectionAndNavigatesBack() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vm()
            backgroundScope.launch { vm.state.collect() }
            repository.onShieldedToggled()

            assertNotNull(vm.state.value).onBack()

            assertEquals(false, repository.selection.value.includeShielded)
            verify(exactly = 1) { router.back() }
        }

    private fun PqSelectFundsState.transparent() = assertNotNull(transparent)

    private fun PqSelectFundsState.shielded() = assertNotNull(shielded)

    private fun orchard() = stringRes(R.string.balance_breakdown_pool_orchard)

    private fun sapling() = stringRes(R.string.balance_breakdown_pool_sapling)

    private fun ironwood() = stringRes(R.string.balance_breakdown_pool_ironwood)

    private fun vmWith(
        transparent: Long = 10_000_000L,
        orchard: Long = 0L,
        sapling: Long = 0L,
        ironwood: Long = 0L
    ) = PqSelectFundsVM(
        router,
        repository,
        spendablePoolsOf(
            testPools(transparent = transparent, orchard = orchard, sapling = sapling, ironwood = ironwood)
        ),
        createProposal,
        minMovableOf()
    )

    private fun TestScope.stateOf(vm: PqSelectFundsVM): PqSelectFundsState {
        backgroundScope.launch { vm.state.collect() }
        return assertNotNull(vm.state.value)
    }

    @Test
    fun aRowWithNoBalanceIsNotShown() =
        runTest(UnconfinedTestDispatcher()) {
            val state = stateOf(vmWith(transparent = 0L, orchard = 100_000_000L))

            assertNull(state.transparent)
            assertNotNull(state.shielded)
        }

    @Test
    fun aRowBelowTheMovableThresholdIsShownButCannotBeReviewedAlone() =
        runTest(UnconfinedTestDispatcher()) {
            val state = stateOf(vmWith(transparent = TEST_MIN_MOVABLE.value - 1, orchard = 100_000_000L))

            assertNotNull(state.transparent)
            assertTrue(state.transparent().isChecked)
            assertFalse(state.reviewButton.isEnabled)
        }

    @Test
    fun reviewIsEnabledOnceTheTickedTotalReachesTheThreshold() =
        runTest(UnconfinedTestDispatcher()) {
            val state = stateOf(vmWith(transparent = TEST_MIN_MOVABLE.value))

            assertTrue(state.reviewButton.isEnabled)
        }

    @Test
    fun tickedRowsBelowTheThresholdCountTogether() =
        runTest(UnconfinedTestDispatcher()) {
            val part = TEST_MIN_MOVABLE.value / 2 + 1
            val vm = vmWith(transparent = part, orchard = part)
            assertFalse(stateOf(vm).reviewButton.isEnabled)

            assertNotNull(vm.state.value).shielded().onClick()

            assertTrue(assertNotNull(vm.state.value).reviewButton.isEnabled)
        }

    @Test
    fun aSmallCustomAmountKeepsReviewDisabled() =
        runTest(UnconfinedTestDispatcher()) {
            repository.setTicks(includeTransparent = false, includeShielded = true)
            repository.setShieldedAmount(TransactionPool.ORCHARD, Zatoshi(TEST_MIN_MOVABLE.value - 1))

            val state = stateOf(vmWith(transparent = 0L, orchard = 100_000_000L))

            assertEquals(stringRes(Zatoshi(TEST_MIN_MOVABLE.value - 1)), state.total)
            assertFalse(state.reviewButton.isEnabled)
        }

    @Test
    fun withoutTheTransparentRowShieldedStartsTicked() =
        runTest(UnconfinedTestDispatcher()) {
            val state = stateOf(vmWith(transparent = 0L, orchard = 100_000_000L))

            assertTrue(state.shielded().isChecked)
            assertTrue(state.reviewButton.isEnabled)
        }

    @Test
    fun aSelectionTheUserAlreadyChangedKeepsItsTicks() =
        runTest(UnconfinedTestDispatcher()) {
            repository.setTicks(includeTransparent = false, includeShielded = false)

            val state = stateOf(vmWith(transparent = 0L, orchard = 100_000_000L))

            assertFalse(state.shielded().isChecked)
        }

    @Test
    fun withBothRowsHiddenNothingCanBeReviewed() =
        runTest(UnconfinedTestDispatcher()) {
            val state = stateOf(vmWith(transparent = 0L))

            assertNull(state.transparent)
            assertNull(state.shielded)
            assertFalse(state.reviewButton.isEnabled)
        }

    @Test
    fun theCaptionNamesThePoolsThatHoldFunds() =
        runTest(UnconfinedTestDispatcher()) {
            assertEquals(
                stringRes(R.string.pqMigration_selectFunds_inPool, ironwood()),
                stateOf(vmWith(ironwood = 206_800_000L)).shielded().caption
            )
            assertEquals(
                stringRes(R.string.pqMigration_selectFunds_inTwoPools, orchard(), ironwood()),
                stateOf(vmWith(orchard = 100_000_000L, ironwood = 100_000_000L)).shielded().caption
            )
            assertEquals(
                stringRes(R.string.pqMigration_selectFunds_inPools, 3),
                stateOf(vmWith(orchard = 100_000_000L, sapling = 100_000_000L, ironwood = 100_000_000L))
                    .shielded()
                    .caption
            )
        }

    @Test
    fun afterDoneTheShieldedCardShowsHowMuchMovesOfTheWhole() =
        runTest(UnconfinedTestDispatcher()) {
            repository.setTicks(includeTransparent = true, includeShielded = true)
            repository.setShieldedAmount(TransactionPool.ORCHARD, Zatoshi(100_000_000L))

            val state = stateOf(vmWith(orchard = 310_000_000L, sapling = 100_000_000L))

            val shielded = state.shielded()
            assertEquals(stringRes(Zatoshi(200_000_000L)), shielded.amount)
            assertEquals(
                stringRes(R.string.pqMigration_selectFunds_ofTotal, stringRes(Zatoshi(410_000_000L))),
                shielded.caption
            )
            assertEquals(stringRes(Zatoshi(210_000_000L)), state.total)
        }

    @Test
    fun ironwoodStartsAtZeroNextToOrchardSoItIsNotMadePublicByAccident() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = vmWith(transparent = 0L, orchard = 100_000_000L, ironwood = 50_000_000L)

            val state = stateOf(vm)

            assertEquals(Zatoshi(0L), repository.selection.value.customAmounts[TransactionPool.IRONWOOD])
            assertEquals(stringRes(Zatoshi(100_000_000L)), state.shielded().amount)
        }

    @Test
    fun ironwoodMovesInFullWhenItIsTheOnlyShieldedPool() =
        runTest(UnconfinedTestDispatcher()) {
            val state = stateOf(vmWith(transparent = 0L, ironwood = 50_000_000L))

            assertNull(repository.selection.value.customAmounts[TransactionPool.IRONWOOD])
            assertEquals(stringRes(Zatoshi(50_000_000L)), state.shielded().amount)
        }
}
