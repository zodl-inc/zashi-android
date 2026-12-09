package co.electriccoin.zcash.ui.screen.pqmigration.announcement

import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.common.repository.PqMigrationSelectionRepositoryImpl
import co.electriccoin.zcash.ui.screen.pqmigration.selectfunds.PqSelectFundsArgs
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertEquals

class PqAnnouncementVMTest {
    private val router = mockk<NavigationRouter>(relaxed = true)
    private val selection = PqMigrationSelectionRepositoryImpl()
    private val vm = PqAnnouncementVM(router, selection)

    @Test
    fun listsTheFourPoints() {
        assertEquals(4, vm.state.value.points.size)
    }

    @Test
    fun notNowJustClosesTheSheet() {
        vm.state.value.notNowButton
            .onClick()

        verify(exactly = 1) { router.back() }
        verify(exactly = 0) { router.replace(PqSelectFundsArgs) }
    }

    @Test
    fun moveFundsReplacesTheSheetWithSelectFundsOnTheDefaultSelection() {
        selection.onShieldedToggled()

        vm.state.value.moveFundsButton
            .onClick()

        verify(exactly = 1) { router.replace(PqSelectFundsArgs) }
        assertEquals(false, selection.selection.value.includeShielded)
    }
}
