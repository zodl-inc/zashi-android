package co.electriccoin.zcash.ui.screen.pqmigration.selectfunds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.design.component.BlankBgScaffold
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.component.ZashiButton
import co.electriccoin.zcash.ui.design.component.ZashiCheckboxIndicator
import co.electriccoin.zcash.ui.design.component.ZashiIconButton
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
                title = state.appBarTitle.getValue(),
                modifier = Modifier.fillMaxWidth(),
                colors = ZcashTheme.colors.topAppBarColors.copyColors(containerColor = Color.Transparent),
                navigationAction = { ZashiTopAppBarBackNavigation(onBack = state.onBack) },
                regularActions = {
                    ZashiIconButton(state.helpButton)
                    Spacer(20.dp)
                },
            )
        },
        bottomBar = { Actions(state) }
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
                color = ZashiColors.Text.textPrimary,
            )
            Spacer(24.dp)
            listOfNotNull(state.transparent, state.shielded).forEachIndexed { index, card ->
                if (index > 0) Spacer(12.dp)
                PoolCard(card)
            }
            Spacer(24.dp)
            SummaryRow(state.totalLabel.getValue(), state.total.getValue())
            Spacer(12.dp)
            SummaryRow(state.sendToLabel.getValue(), state.sendTo.getValue())
        }
    }
}

/** The notes and the Review button, pinned to the bottom of the screen above the system gesture bar. */
@Composable
private fun Actions(state: PqSelectFundsState) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ZashiDimensions.Spacing.spacing3xl)
    ) {
        state.notes.forEach {
            Note(it)
            Spacer(12.dp)
        }
        Spacer(12.dp)
        ZashiButton(state = state.reviewButton, modifier = Modifier.fillMaxWidth())
        Spacer(16.dp)
        androidx.compose.foundation.layout
            .Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.systemBars))
    }
}

@Composable
private fun Note(state: PqNoteState) {
    val color =
        if (state.isWarning) {
            ZashiColors.Utility.WarningYellow.utilityOrange700
        } else {
            ZashiColors.Text.textTertiary
        }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Image(
            painter = painterResource(state.icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(16.dp)
        )
        Text(
            modifier = Modifier.weight(1f),
            text = state.text.getValue(),
            style = ZashiTypography.textXs,
            color = color,
        )
    }
}

@Composable
private fun PoolCard(state: PqPoolCardState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ZashiDimensions.Radius.radiusXl),
        color = ZashiColors.Surfaces.bgPrimary,
        border =
            if (state.isChecked) {
                BorderStroke(2.dp, ZashiColors.Text.textPrimary)
            } else {
                BorderStroke(1.dp, ZashiColors.Surfaces.strokeSecondary)
            },
    ) {
        val textColor = if (state.isDimmed) ZashiColors.Text.textSecondary else ZashiColors.Text.textPrimary
        Row(
            modifier =
                Modifier
                    .heightIn(min = CARD_MIN_HEIGHT)
                    .clickable(onClick = state.onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.title.getValue(),
                        style = ZashiTypography.textSm,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                    )
                    Image(
                        painter = painterResource(state.icon),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(ZashiColors.Text.textPrimary),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = state.amount.getValue(),
                    style = ZashiTypography.textLg,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
                state.caption?.let {
                    Text(
                        text = it.getValue(),
                        style = ZashiTypography.textXs,
                        color = ZashiColors.Text.textTertiary,
                    )
                }
            }
            state.editAmountButton?.let { EditAmountPill(it) }
            ZashiCheckboxIndicator(state.isChecked)
        }
    }
}

/** The small "Edit Amount" pill of the Shielded card (Figma: secondary xs button). */
@Composable
private fun EditAmountPill(state: ButtonState) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ZashiColors.Surfaces.bgSecondary,
        onClick = state.onClick,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            text = state.text.getValue(),
            style = ZashiTypography.textSm,
            fontWeight = FontWeight.SemiBold,
            color = ZashiColors.Text.textPrimary,
        )
    }
}

private val CARD_MIN_HEIGHT = 84.dp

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

@PreviewScreens
@Composable
private fun PqSelectFundsAfterDonePreview() =
    ZcashTheme {
        PqSelectFundsView(PqSelectFundsState.previewAfterDone)
    }

@PreviewScreens
@Composable
private fun PqSelectFundsNothingCheckedPreview() =
    ZcashTheme {
        PqSelectFundsView(PqSelectFundsState.previewNothingChecked)
    }

@PreviewScreens
@Composable
private fun PqSelectFundsShieldedOnlyPreview() =
    ZcashTheme {
        PqSelectFundsView(PqSelectFundsState.previewShieldedOnly)
    }
