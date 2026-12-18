package co.electriccoin.zcash.ui.screen.tpqmigration.help

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.getValue
import co.electriccoin.zcash.ui.screen.common.ZodlInfoBottomSheetView
import co.electriccoin.zcash.ui.screen.tpqmigration.common.TPQInfoPoint
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object TPQHelpArgs

@Composable
fun TPQHelpScreen() {
    val vm = koinViewModel<TPQHelpVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    TPQHelpView(state)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TPQHelpView(state: TPQHelpState) {
    ZodlInfoBottomSheetView(
        state = state,
        primaryButton = state.gotItButton,
    ) { innerState ->
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = innerState.title.getValue(),
            color = ZashiColors.Text.textPrimary,
            style = ZashiTypography.textXl,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(8.dp)
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = innerState.body.getValue(),
            color = ZashiColors.Text.textTertiary,
            style = ZashiTypography.textSm,
        )
        Spacer(24.dp)
        innerState.points.forEachIndexed { index, point ->
            if (index != 0) Spacer(16.dp)
            TPQInfoPoint(point)
        }
    }
}

@PreviewScreens
@Composable
private fun TPQHelpPreview() =
    ZcashTheme {
        TPQHelpView(TPQHelpState.preview)
    }
