package co.electriccoin.zcash.ui.screen.connectledger.handshake

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.electriccoin.zcash.ledger.R
import co.electriccoin.zcash.ui.design.component.ZashiButton
import co.electriccoin.zcash.ui.design.component.ZashiTopAppBarBackNavigation
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.RobotoMonoFontFamily
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.getValue
import co.electriccoin.zcash.ui.screen.connectledger.common.LedgerCallout
import co.electriccoin.zcash.ui.screen.connectledger.common.LedgerDeviceSkeletons
import co.electriccoin.zcash.ui.screen.connectledger.common.LedgerErrorSheet
import co.electriccoin.zcash.ui.screen.connectledger.common.LedgerStepLayout
import co.electriccoin.zcash.ui.screen.connectledger.common.LedgerWaitingIndicator

/**
 * The Figma "Approve on Your Ledger" frame: while the Ledger is asked, the placeholder rows with
 * the waiting indicator over them; after an issue, only the header and the callout, with the
 * issue's sheet on top. Between the two exports, the account's whole viewing key from the first,
 * for the user to compare with the Ledger's second prompt before the account is added. The back
 * arrow cancels a running handshake.
 */
@Composable
fun LedgerHandshakeView(state: LedgerHandshakeState) {
    LedgerStepLayout(
        navigationAction = { ZashiTopAppBarBackNavigation(state.onBack) },
        step = 4,
        title = state.title.getValue(),
        description = state.message.getValue(),
        descriptionColor = ZashiColors.Text.textPrimary,
        bottomButton = {
            ZashiButton(
                state = state.primaryButton,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag(LedgerHandshakeTag.PRIMARY_BTN),
            )
        },
        callout =
            if (state.ufvk == null) {
                {
                    LedgerCallout(
                        title = stringResource(R.string.ledger_handshake_callout_title),
                        text = stringResource(R.string.ledger_handshake_callout_message),
                    )
                }
            } else {
                null
            },
    ) {
        state.ufvk?.let { LedgerUfvkCard(it) }
        if (state.isConnecting) {
            LedgerDeviceSkeletons(
                isShimmering = false,
                fadeStart = 0f,
                opaqueAt = SKELETON_OPAQUE_AT,
            ) {
                LedgerWaitingIndicator(
                    title = stringResource(R.string.ledger_handshake_waiting_title),
                    subtitle = stringResource(R.string.ledger_handshake_waiting_subtitle),
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = INDICATOR_BOTTOM_OFFSET.dp)
                            .testTag(LedgerHandshakeTag.WAITING_INDICATOR),
                )
            }
        }
    }

    LedgerErrorSheet(state.errorSheet)
}

/**
 * The whole key in monospace and selectable: the head and tail every Ledger model shows in the
 * primary colour and a heavier weight, the part between them, which some models leave out, muted.
 * Built as one annotated string so it wraps as a single paragraph.
 */
@Composable
private fun LedgerUfvkCard(ufvk: LedgerUfvkComparison) {
    val emphasised =
        SpanStyle(
            color = ZashiColors.Text.textPrimary,
            fontWeight = FontWeight.Medium,
        )
    val text =
        buildAnnotatedString {
            append(ufvk.ufvk)
            ufvk.emphasisedRanges.forEach { range ->
                addStyle(emphasised, range.first, range.last + 1)
            }
        }
    SelectionContainer {
        Text(
            text = text,
            style = ZashiTypography.textSm,
            fontFamily = RobotoMonoFontFamily,
            color = ZashiColors.Text.textQuaternary,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UFVK_CARD_RADIUS.dp))
                    .background(ZashiColors.Surfaces.bgSecondary)
                    .padding(16.dp)
                    .testTag(LedgerHandshakeTag.UFVK),
        )
    }
}

private const val UFVK_CARD_RADIUS = 16

private const val INDICATOR_BOTTOM_OFFSET = 16

/**
 * Figma's step 4 fade starts at the top of the placeholder list and is opaque from halfway down.
 */
private const val SKELETON_OPAQUE_AT = 0.5f

@PreviewScreens
@Composable
private fun ConnectingPreview() =
    ZcashTheme {
        LedgerHandshakeView(state = LedgerHandshakeState.previewConnecting)
    }

@PreviewScreens
@Composable
private fun ErrorPreview() =
    ZcashTheme {
        LedgerHandshakeView(state = LedgerHandshakeState.previewError)
    }

@PreviewScreens
@Composable
private fun ErrorDismissedPreview() =
    ZcashTheme {
        LedgerHandshakeView(state = LedgerHandshakeState.previewErrorDismissed)
    }

@PreviewScreens
@Composable
private fun UfvkPreview() =
    ZcashTheme {
        LedgerHandshakeView(state = LedgerHandshakeState.previewUfvk)
    }

@PreviewScreens
@Composable
private fun AlreadyAddedPreview() =
    ZcashTheme {
        LedgerHandshakeView(state = LedgerHandshakeState.previewAlreadyAdded)
    }
