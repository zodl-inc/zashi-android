package co.electriccoin.zcash.ui.screen.home.pqmigration

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.design.component.BlankSurface
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.ZashiButton
import co.electriccoin.zcash.ui.design.newcomponent.PreviewScreens
import co.electriccoin.zcash.ui.design.theme.ZcashTheme
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.home.HomeMessageState
import co.electriccoin.zcash.ui.screen.home.HomeMessageWrapper
import co.electriccoin.zcash.ui.design.R as DesignR

/**
 * "New: Post Quantum Address" prompt in the wallet-status widget. Optional and not dismissible; the View button
 * opens the announcement sheet. Same shape as the Coinholder Polling prompt.
 */
@Suppress("ModifierNaming")
@Composable
fun PqMigrationMessage(
    contentPadding: PaddingValues,
    state: PqMigrationMessageState,
    innerModifier: Modifier = Modifier,
) {
    HomeMessageWrapper(
        innerModifier = innerModifier,
        contentPadding = contentPadding,
        onClick = state.onClick,
        contentHorizontalPadding = 24.dp,
        contentVerticalPadding = 14.dp,
        start = {
            Image(
                painter = painterResource(R.drawable.ic_message_quantum_safe),
                contentDescription = null,
                colorFilter = ColorFilter.tint(LocalContentColor.current)
            )
        },
        title = { Text(stringResource(DesignR.string.home_message_pqMigration_title)) },
        subtitle = { Text(stringResource(DesignR.string.home_message_pqMigration_subtitle)) },
        end = {
            ZashiButton(
                minHeight = 36.dp,
                state =
                    ButtonState(
                        onClick = state.onButtonClick,
                        text = stringRes(DesignR.string.home_message_pqMigration_button)
                    )
            )
        }
    )
}

class PqMigrationMessageState(
    val onClick: () -> Unit,
    val onButtonClick: () -> Unit,
) : HomeMessageState

@PreviewScreens
@Composable
private fun Preview() =
    ZcashTheme {
        BlankSurface {
            PqMigrationMessage(
                state = PqMigrationMessageState(onClick = {}, onButtonClick = {}),
                contentPadding = PaddingValues()
            )
        }
    }
