package co.electriccoin.zcash.ui.screen.pqmigration.addressinfo

import androidx.lifecycle.ViewModel
import co.electriccoin.zcash.ui.NavigationRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PqAddressInfoVM(
    private val navigationRouter: NavigationRouter,
) : ViewModel() {
    val state: StateFlow<PqAddressInfoState> = MutableStateFlow(PqAddressInfoState.create(onBack = ::onBack))

    private fun onBack() = navigationRouter.back()
}
