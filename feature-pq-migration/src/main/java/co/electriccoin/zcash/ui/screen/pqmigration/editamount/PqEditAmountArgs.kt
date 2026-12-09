package co.electriccoin.zcash.ui.screen.pqmigration.editamount

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.component.ZashiButton
import co.electriccoin.zcash.ui.design.component.ZashiChipButton
import co.electriccoin.zcash.ui.design.component.ZashiChipButtonDefaults
import co.electriccoin.zcash.ui.design.component.ZashiMaxChip
import co.electriccoin.zcash.ui.design.component.ZashiNumberTextField
import co.electriccoin.zcash.ui.design.component.ZashiScreenModalBottomSheet
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.getValue
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel

@Serializable
data object PqEditAmountArgs

@Composable
fun PqEditAmountScreen() {
    val vm = koinViewModel<PqEditAmountVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    PqEditAmountView(state)
}

private val CONTENT_PADDING = PaddingValues(horizontal = 24.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PqEditAmountView(state: PqEditAmountState?) {
    ZashiScreenModalBottomSheet(
        state = state,
        content = { innerState, contentPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(CONTENT_PADDING)
                        .padding(bottom = contentPadding.calculateBottomPadding())
            ) {
                Text(
                    text = innerState.title.getValue(),
                    style = ZashiTypography.textXl,
                    fontWeight = FontWeight.SemiBold,
                    color = ZashiColors.Text.textPrimary,
                )
                Spacer(4.dp)
                Text(
                    text = innerState.subtitle.getValue(),
                    style = ZashiTypography.textSm,
                    color = ZashiColors.Text.textTertiary,
                )
                Spacer(16.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    innerState.pools.forEach { PoolChip(it) }
                }
                innerState.editedPool?.let {
                    Spacer(24.dp)
                    EditedPool(it)
                }
                innerState.emptyPools?.let {
                    Spacer(16.dp)
                    EmptyPools(it)
                }
                Spacer(16.dp)
                Text(
                    text = innerState.moving.getValue(),
                    style = ZashiTypography.textSm,
                    color = ZashiColors.Text.textTertiary,
                )
                Spacer(24.dp)
                ZashiButton(state = innerState.doneButton, modifier = Modifier.fillMaxWidth())
            }
        }
    )
}

@Composable
private fun PoolChip(state: PqEditAmountState.ChipPoolState) {
    ZashiChipButton(
        state = state.chip,
        color = if (state.isSelected) ZashiColors.Btns.Primary.btnPrimaryBg else ZashiChipButtonDefaults.color,
        textStyle =
            ZashiChipButtonDefaults.textStyle.copy(
                color = if (state.isSelected) ZashiColors.Btns.Primary.btnPrimaryFg else ZashiColors.Text.textPrimary
            ),
    )
}

@Composable
private fun EditedPool(state: PqEditAmountState.EditedPoolState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.name.getValue(),
                style = ZashiTypography.textMd,
                fontWeight = FontWeight.SemiBold,
                color = ZashiColors.Text.textPrimary,
            )
            Text(
                text = state.spendable.getValue(),
                style = ZashiTypography.textSm,
                color = ZashiColors.Text.textTertiary,
            )
        }
        Spacer(12.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.amountLabel.getValue(),
                style = ZashiTypography.textSm,
                fontWeight = FontWeight.Medium,
                color = ZashiColors.Text.textPrimary,
            )
            ZashiMaxChip(state = state.maxChip)
        }
        Spacer(8.dp)
        ZashiNumberTextField(
            state = state.amount,
            modifier = Modifier.fillMaxWidth(),
            suffix = { Text(text = "ZEC", color = ZashiColors.Text.textTertiary) },
        )
    }
}

@Composable
private fun EmptyPools(state: PqEditAmountState.EmptyPoolsState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            modifier =
                Modifier
                    .clickable(onClick = state.onToggle)
                    .padding(vertical = 8.dp),
            text = (if (state.isExpanded) "− " else "+ ") + state.title.getValue(),
            style = ZashiTypography.textSm,
            fontWeight = FontWeight.Medium,
            color = ZashiColors.Text.textTertiary,
        )
        if (state.isExpanded) {
            state.pools.forEach {
                Text(
                    modifier = Modifier.padding(vertical = 4.dp),
                    text = it.getValue(),
                    style = ZashiTypography.textSm,
                    color = ZashiColors.Text.textTertiary,
                )
            }
        }
    }
}

@PreviewScreens
@Composable
private fun PqEditAmountPreview() =
    ZcashTheme {
        PqEditAmountView(PqEditAmountState.preview)
    }

@PreviewScreens
@Composable
private fun PqEditAmountExpandedPreview() =
    ZcashTheme {
        PqEditAmountView(PqEditAmountState.previewExpanded)
    }
