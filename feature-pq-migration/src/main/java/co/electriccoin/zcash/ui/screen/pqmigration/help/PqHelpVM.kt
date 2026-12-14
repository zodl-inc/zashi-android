package co.electriccoin.zcash.ui.screen.pqmigration.help

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PqHelpVM(
    private val navigationRouter: NavigationRouter,
) : ViewModel() {
    val state: StateFlow<PqHelpState> = MutableStateFlow(PqHelpState.create(onBack = ::onBack))

    private fun onBack() = navigationRouter.back()
}
