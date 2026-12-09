package co.electriccoin.zcash.ui.screen.pqmigration.review

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.screen.reviewtransaction.ReviewTransactionView
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object PqReviewArgs

/** Reuses the regular send review screen; only the state is built here. */
@Composable
fun PqReviewScreen() {
    val vm = koinViewModel<PqReviewVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler(state != null) { state?.onBack?.invoke() }
    state?.let { ReviewTransactionView(it) }
}
