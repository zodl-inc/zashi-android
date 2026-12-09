package co.electriccoin.zcash.ui.screen.pqmigration.announcement

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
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
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object PqAnnouncementArgs

@Composable
fun PqAnnouncementScreen() {
    val vm = koinViewModel<PqAnnouncementVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    PqAnnouncementView(state)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PqAnnouncementView(state: PqAnnouncementState) {
    ZodlInfoBottomSheetView(
        state = state,
        primaryButton = state.moveFundsButton,
        secondaryButton = state.notNowButton,
    ) { innerState ->
        Text(
            text = innerState.title.getValue(),
            color = ZashiColors.Text.textPrimary,
            style = ZashiTypography.textXl,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(8.dp)
        Text(
            text = innerState.body.getValue(),
            color = ZashiColors.Text.textTertiary,
            style = ZashiTypography.textSm,
        )
        innerState.points.forEach { point ->
            Spacer(20.dp)
            Row(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(point.icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(ZashiColors.Text.textPrimary),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(16.dp)
                androidx.compose.foundation.layout.Column {
                    Text(
                        text = point.title.getValue(),
                        color = ZashiColors.Text.textPrimary,
                        style = ZashiTypography.textSm,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = point.text.getValue(),
                        color = ZashiColors.Text.textTertiary,
                        style = ZashiTypography.textSm,
                    )
                }
            }
        }
    }
}

@PreviewScreens
@Composable
private fun PqAnnouncementPreview() =
    ZcashTheme {
        PqAnnouncementView(PqAnnouncementState.preview)
    }
