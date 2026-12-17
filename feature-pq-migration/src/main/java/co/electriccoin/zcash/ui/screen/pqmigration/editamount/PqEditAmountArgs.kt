@file:Suppress("TooManyFunctions")

package co.electriccoin.zcash.ui.screen.pqmigration.editamount

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PqEditAmountView(state: PqEditAmountState?) {
    ZashiScreenModalBottomSheet(
        state = state,
        content = { innerState, contentPadding ->
            // The pool card and the "Moving X of Y" line scroll, while the warning and the buttons stay pinned at the
            // bottom, above the keyboard. The sheet always has its full height, so opening the keyboard does not move
            // it. The keyboard's action key closes the keyboard.
            val scrollState = rememberScrollState()
            val keyboardController = LocalSoftwareKeyboardController.current
            val keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done)
            val keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() })
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(CONTENT_PADDING)
            ) {
                Header(innerState)
                Spacer(16.dp)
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
                    PoolCard(it, keyboardOptions, keyboardActions)
                }
                Spacer(24.dp)
                Moving(innerState)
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
                (innerState.tooLargeError ?: innerState.minimumError)?.let {
                    Text(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        text = it.getValue(),
                        style = ZashiTypography.textXs,
                        color = ZashiColors.Inputs.ErrorDefault.hint,
                    )
                    Spacer(12.dp)
                }
                innerState.warning?.let {
                    Warning(it)
                    Spacer(24.dp)
                    it.button?.let { button ->
                        ZashiButton(state = button, modifier = Modifier.fillMaxWidth())
                        Spacer(12.dp)
                    }
                }
                ZashiButton(state = innerState.doneButton, modifier = Modifier.fillMaxWidth())
            }
        }
    )
}

/** The X on the left and the title centered, like the toolbar of the iOS sheet. */
@Composable
private fun Header(state: PqEditAmountState) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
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
private fun PoolCard(
    state: PqEditAmountState.PoolCardState,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ZashiColors.Surfaces.bgPrimary,
        // A cleared pool is collapsed to its header: nothing moves, so there is no amount to edit.
        border =
            if (state.isIncluded) {
                BorderStroke(2.dp, ZashiColors.Text.textPrimary)
            } else {
                BorderStroke(1.dp, ZashiColors.Surfaces.strokeSecondary)
            },
    ) {
        Column(
            modifier =
                Modifier.padding(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = if (state.isIncluded) 16.dp else 12.dp
                )
        ) {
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
                                ZashiColors.Inputs.ErrorDefault.hint
                            } else {
                                ZashiColors.Text.textTertiary
                            },
                    )
                }
                Box(modifier = Modifier.clickable(onClick = state.onIncludedClick)) {
                    ZashiCheckboxIndicator(state.isIncluded)
                }
            }
            if (state.isIncluded) {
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
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        prefix = {
                            Image(painter = painterResource(R.drawable.ic_send_zashi), contentDescription = null)
                        },
                    )
                    Spacer(4.dp)
                    Image(painter = painterResource(R.drawable.ic_send_convert), contentDescription = null)
                    Spacer(4.dp)
                    ZashiNumberTextField(
                        modifier = Modifier.weight(1f),
                        state = state.fiatField,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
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
}

/** The red note above the buttons: a warning icon and the text. */
@Composable
private fun Warning(state: PqEditAmountState.WarningState) {
    val color = ZashiColors.Utility.WarningYellow.utilityOrange700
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

@PreviewScreens
@Composable
private fun PqEditAmountBelowMinimumPreview() =
    ZcashTheme {
        PqEditAmountView(PqEditAmountState.previewBelowMinimum)
    }

@PreviewScreens
@Composable
private fun PqEditAmountTooLargePreview() =
    ZcashTheme {
        PqEditAmountView(PqEditAmountState.previewTooLarge)
    }
