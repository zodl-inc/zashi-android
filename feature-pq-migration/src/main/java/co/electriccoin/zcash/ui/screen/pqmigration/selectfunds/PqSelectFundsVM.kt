package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PqSelectFundsVM(
    private val navigationRouter: NavigationRouter,
) : ViewModel() {
    private val _state = MutableStateFlow(PqSelectFundsState.create(onBack = ::onBack))
    val state: StateFlow<PqSelectFundsState> = _state.asStateFlow()

    private fun onBack() = navigationRouter.back()
}
