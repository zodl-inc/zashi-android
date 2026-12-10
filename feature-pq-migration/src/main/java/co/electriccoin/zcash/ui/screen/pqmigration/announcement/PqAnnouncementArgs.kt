package co.electriccoin.zcash.ui.screen.pqmigration.announcement

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.getValue
import co.electriccoin.zcash.ui.design.util.pulse
import co.electriccoin.zcash.ui.screen.common.ZodlInfoBottomSheetView
import co.electriccoin.zcash.ui.screen.pqmigration.common.PqInfoPoint
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import co.electriccoin.zcash.pqmigration.R as PqR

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
        hero = {
            Image(
                painter = painterResource(PqR.drawable.pq_hero_art),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(HERO_HEIGHT).pulse(),
                contentScale = ContentScale.Fit
            )
        },
    ) { innerState ->
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = innerState.title.getValue(),
            color = ZashiColors.Text.textPrimary,
            style = ZashiTypography.textXl,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(8.dp)
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = innerState.body.getValue(),
            color = ZashiColors.Text.textTertiary,
            style = ZashiTypography.textSm,
            textAlign = TextAlign.Center,
        )
        Spacer(24.dp)
        innerState.points.forEachIndexed { index, point ->
            if (index != 0) Spacer(16.dp)
            PqInfoPoint(point)
        }
    }
}

private val HERO_HEIGHT = 180.dp

@PreviewScreens
@Composable
private fun PqAnnouncementPreview() =
    ZcashTheme {
        PqAnnouncementView(PqAnnouncementState.preview)
    }
