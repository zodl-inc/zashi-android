package co.electriccoin.zcash.ui.screen.pqmigration.editamount

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.component.ZashiButton
import co.electriccoin.zcash.ui.design.component.ZashiCheckboxIndicator
import co.electriccoin.zcash.ui.design.component.ZashiMaxChip
import co.electriccoin.zcash.ui.design.component.ZashiNumberTextField
import co.electriccoin.zcash.ui.design.component.ZashiScreenModalBottomSheet
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.getValue
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import co.electriccoin.zcash.pqmigration.R as PqR

@Serializable
data object PqEditAmountArgs

@Composable
fun PqEditAmountScreen() {
    val vm = koinViewModel<PqEditAmountVM>()
    val state by vm.state.collectAsStateWithLifecycle()
    PqEditAmountView(state)
}

private val CONTENT_PADDING = PaddingValues(horizontal = 24.dp)

private const val KEYBOARD_SETTLE_MILLIS = 250L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PqEditAmountView(state: PqEditAmountState?) {
    ZashiScreenModalBottomSheet(
        state = state,
        content = { innerState, contentPadding ->
            // The pool card scrolls, while the "Moving X of Y" line and Done stay pinned right above the device
            // keyboard, so what is being moved stays visible while the user types.
            val scrollState = rememberScrollState()
            val isKeyboardVisible = WindowInsets.isImeVisible
            // With the keyboard up the scroll area is short. Once it has settled, scroll to the end so the whole
            // warning and its link are readable without the user having to find out that the area scrolls.
            LaunchedEffect(isKeyboardVisible) {
                if (isKeyboardVisible) {
                    delay(KEYBOARD_SETTLE_MILLIS)
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(CONTENT_PADDING)
            ) {
                Header(innerState)
                Spacer(24.dp)
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = innerState.subtitle.getValue(),
                    style = ZashiTypography.textSm,
                    color = ZashiColors.Text.textTertiary,
                    textAlign = TextAlign.Center,
                )
                if (innerState.pools.isNotEmpty()) {
                    Spacer(24.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        innerState.pools.forEach { PoolChip(it) }
                    }
                }
                innerState.pool?.let {
                    Spacer(24.dp)
                    PoolCard(it)
                }
                innerState.warning?.let {
                    Spacer(12.dp)
                    Warning(it)
                }
                Spacer(16.dp)
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(CONTENT_PADDING)
                        .padding(bottom = contentPadding.calculateBottomPadding())
            ) {
                Spacer(8.dp)
                Moving(innerState)
                Spacer(24.dp)
                ZashiButton(state = innerState.doneButton, modifier = Modifier.fillMaxWidth())
            }
        }
    )
}

/** The X on the left and the title centered, like the toolbar of the iOS sheet. */
@Composable
private fun Header(state: PqEditAmountState) {
    Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.align(Alignment.CenterStart).size(44.dp),
            shape = CircleShape,
            color = ZashiColors.Surfaces.bgSecondary,
            onClick = state.onBack,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(PqR.drawable.ic_pq_close),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(ZashiColors.Text.textPrimary)
                )
            }
        }
        Text(
            text = state.title.getValue(),
            style = ZashiTypography.textMd,
            fontWeight = FontWeight.SemiBold,
            color = ZashiColors.Text.textPrimary,
        )
    }
}

@Composable
private fun PoolChip(state: PqEditAmountState.ChipPoolState) {
    Surface(
        shape = CircleShape,
        color = if (state.isSelected) ZashiColors.Text.textPrimary else ZashiColors.Surfaces.bgPrimary,
        border = if (state.isSelected) null else BorderStroke(1.dp, ZashiColors.Surfaces.strokeSecondary),
        onClick = state.onClick,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            text = state.name.getValue(),
            style = ZashiTypography.textSm,
            fontWeight = FontWeight.SemiBold,
            color = if (state.isSelected) ZashiColors.Surfaces.bgPrimary else ZashiColors.Text.textPrimary,
        )
    }
}

@Composable
private fun PoolCard(state: PqEditAmountState.PoolCardState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ZashiColors.Surfaces.bgPrimary,
        border = BorderStroke(2.dp, ZashiColors.Text.textPrimary),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = state.name.getValue(),
                            style = ZashiTypography.textSm,
                            fontWeight = FontWeight.Medium,
                            color = ZashiColors.Text.textPrimary,
                        )
                        Spacer(4.dp)
                        Image(
                            painter = painterResource(R.drawable.ic_shield_tick),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(ZashiColors.Text.textPrimary),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = state.spendable.getValue(),
                        style = ZashiTypography.textXs,
                        color =
                            if (state.isError) {
                                ZashiColors.Utility.WarningYellow.utilityOrange700
                            } else {
                                ZashiColors.Text.textTertiary
                            },
                    )
                }
                Box(modifier = Modifier.clickable(onClick = state.onIncludedClick)) {
                    ZashiCheckboxIndicator(state.isIncluded)
                }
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
            Spacer(6.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The same two-way field row as the Pay screen: typing in either field fills the other.
                ZashiNumberTextField(
                    modifier = Modifier.weight(1f),
                    state = state.zecField,
                    prefix = { Image(painter = painterResource(R.drawable.ic_send_zashi), contentDescription = null) },
                )
                Spacer(4.dp)
                Image(painter = painterResource(R.drawable.ic_send_convert), contentDescription = null)
                Spacer(4.dp)
                ZashiNumberTextField(
                    modifier = Modifier.weight(1f),
                    state = state.fiatField,
                    prefix = {
                        Text(
                            text = state.fiatSymbol.getValue(),
                            style = ZashiTypography.textMd,
                            color = ZashiColors.Text.textPrimary,
                        )
                    },
                )
            }
        }
    }
}

/** The red note under the card: a warning icon and the text, then the optional link, centered. */
@Composable
private fun Warning(state: PqEditAmountState.WarningState) {
    val color = ZashiColors.Utility.WarningYellow.utilityOrange700
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Image(
                painter = painterResource(R.drawable.ic_warning_triangle),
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
        state.link?.let {
            Spacer(8.dp)
            Text(
                modifier = Modifier.fillMaxWidth().clickable(onClick = it.onClick),
                text = it.text.getValue(),
                style = ZashiTypography.textXs,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
                textAlign = TextAlign.Center,
                color = ZashiColors.Text.textPrimary,
            )
        }
    }
}

@Composable
private fun Moving(state: PqEditAmountState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = state.moving.getValue(),
            style = ZashiTypography.textSm,
            color = ZashiColors.Text.textTertiary,
        )
        state.useFullBalanceButton?.let {
            Text(
                modifier = Modifier.clickable(onClick = it.onClick),
                text = it.text.getValue(),
                style = ZashiTypography.textXs,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
                color = ZashiColors.Text.textPrimary,
            )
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
private fun PqEditAmountSinglePoolPreview() =
    ZcashTheme {
        PqEditAmountView(PqEditAmountState.previewSinglePool)
    }

@PreviewScreens
@Composable
private fun PqEditAmountErrorPreview() =
    ZcashTheme {
        PqEditAmountView(PqEditAmountState.previewError)
    }
