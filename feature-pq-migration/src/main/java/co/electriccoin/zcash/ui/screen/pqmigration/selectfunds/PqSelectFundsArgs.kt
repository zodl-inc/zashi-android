package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.design.component.BlankBgScaffold
import co.electriccoin.zcash.ui.design.component.ZashiSmallTopAppBar
import co.electriccoin.zcash.ui.design.component.ZashiTopAppBarBackNavigation
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.getValue
import co.electriccoin.zcash.ui.design.util.scaffoldPadding
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object PqSelectFundsArgs

@Composable
fun PqSelectFundsScreen() {
    val vm = koinViewModel<PqSelectFundsVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler { state.onBack() }
    PqSelectFundsView(state)
}

@Composable
fun PqSelectFundsView(state: PqSelectFundsState) {
    BlankBgScaffold(
        topBar = {
            ZashiSmallTopAppBar(
                modifier = Modifier.fillMaxWidth(),
                colors = ZcashTheme.colors.topAppBarColors.copyColors(containerColor = Color.Transparent),
                navigationAction = { ZashiTopAppBarBackNavigation(onBack = state.onBack) },
                regularActions = {},
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().scaffoldPadding(padding)) {
            Text(
                text = state.title.getValue(),
                style = ZashiTypography.header6,
                fontWeight = FontWeight.SemiBold,
                color = ZashiColors.Text.textPrimary,
            )
        }
    }
}

@PreviewScreens
@Composable
private fun PqSelectFundsPreview() =
    ZcashTheme {
        PqSelectFundsView(PqSelectFundsState.preview)
    }
