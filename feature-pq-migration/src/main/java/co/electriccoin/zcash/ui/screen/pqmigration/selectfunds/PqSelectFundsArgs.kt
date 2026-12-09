package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.design.component.BlankBgScaffold
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.component.ZashiButton
import co.electriccoin.zcash.ui.design.component.ZashiCheckbox
import co.electriccoin.zcash.ui.design.component.ZashiCheckboxCardDefaults
import co.electriccoin.zcash.ui.design.component.ZashiSmallTopAppBar
import co.electriccoin.zcash.ui.design.component.ZashiTopAppBarBackNavigation
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.dimensions.ZashiDimensions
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
    BackHandler(state != null) { state?.onBack?.invoke() }
    state?.let { PqSelectFundsView(it) }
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
        },
        bottomBar = {
            ZashiButton(
                state = state.reviewButton,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZashiDimensions.Spacing.spacing3xl, vertical = 16.dp)
            )
        }
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .scaffoldPadding(padding),
        ) {
            Text(
                text = state.title.getValue(),
                style = ZashiTypography.header6,
                fontWeight = FontWeight.SemiBold,
                color = ZashiColors.Text.textPrimary,
            )
            Spacer(4.dp)
            Text(
                text = state.subtitle.getValue(),
                style = ZashiTypography.textSm,
                color = ZashiColors.Text.textTertiary,
            )
            Spacer(24.dp)
            PoolCard(state.shielded)
            Spacer(12.dp)
            PoolCard(state.transparent)
            Spacer(24.dp)
            SummaryRow(state.totalLabel.getValue(), state.total.getValue())
            Spacer(12.dp)
            SummaryRow(state.sendToLabel.getValue(), state.sendTo.getValue())
            state.shieldedDisclaimer?.let {
                Spacer(16.dp)
                Text(
                    text = it.getValue(),
                    style = ZashiTypography.textSm,
                    color = ZashiColors.Utility.WarningYellow.utilityOrange700,
                )
            }
        }
    }
}

@Composable
private fun PoolCard(state: PqPoolCardState) {
    val colors = ZashiCheckboxCardDefaults.colors()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ZashiDimensions.Radius.radiusXl),
        color = colors.container,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ZashiCheckbox(
                state = state.checkbox,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = ZashiCheckboxCardDefaults.contentPadding,
                spacing = ZashiCheckboxCardDefaults.spacing,
                textStyles = ZashiCheckboxCardDefaults.textStyles(),
            )
            state.editAmountButton?.let {
                ZashiButton(
                    state = it,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = ZashiTypography.textSm, color = ZashiColors.Text.textTertiary)
        Text(
            text = value,
            style = ZashiTypography.textSm,
            fontWeight = FontWeight.Medium,
            color = ZashiColors.Text.textPrimary
        )
    }
}

@PreviewScreens
@Composable
private fun PqSelectFundsPreview() =
    ZcashTheme {
        PqSelectFundsView(PqSelectFundsState.preview)
    }

@PreviewScreens
@Composable
private fun PqSelectFundsBothCheckedPreview() =
    ZcashTheme {
        PqSelectFundsView(PqSelectFundsState.previewBothChecked)
    }
