package co.electriccoin.zcash.ui.screen.tpqmigration.help

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class TPQHelpVM(
    private val navigationRouter: NavigationRouter,
) : ViewModel() {
    val state: StateFlow<TPQHelpState> = MutableStateFlow(TPQHelpState.create(onBack = ::onBack))

    private fun onBack() = navigationRouter.back()
}
