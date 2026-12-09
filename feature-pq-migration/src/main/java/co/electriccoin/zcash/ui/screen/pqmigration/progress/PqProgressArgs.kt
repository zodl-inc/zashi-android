package co.electriccoin.zcash.ui.screen.pqmigration.progress

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.screen.transactionprogress.TransactionProgressView
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object PqProgressArgs

/** Reuses the regular transaction progress screen; only the state is built here. */
@Composable
fun PqProgressScreen() {
    val vm = koinViewModel<PqProgressVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler(state != null) { state?.onBack?.invoke() }
    state?.let { TransactionProgressView(it) }
}
