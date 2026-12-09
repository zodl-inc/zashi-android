package co.electriccoin.zcash.ui.screen.receive.info

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.electriccoin.zcash.ui.NavigationRouter
import co.electriccoin.zcash.ui.R
import co.electriccoin.zcash.ui.design.component.ButtonState
import co.electriccoin.zcash.ui.design.component.Spacer
import co.electriccoin.zcash.ui.design.component.ZashiBulletText
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.stringRes
import co.electriccoin.zcash.ui.screen.common.ZodlInfoBottomSheetView
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import co.electriccoin.zcash.ui.design.R as DesignR

/** Explains the Quantum Safe address; it is information only, the migration is started from More or Pool Balances. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PqAddressInfoScreen() {
    val navigationRouter = koinInject<NavigationRouter>()
    BackHandler { navigationRouter.back() }
    ZodlInfoBottomSheetView(
        onBack = navigationRouter::back,
        primaryButton =
            ButtonState(
                text = stringRes(DesignR.string.general_ok),
                onClick = navigationRouter::back,
            ),
    ) {
        Image(painterResource(R.drawable.ic_receive_info_transparent), contentDescription = null)
        Spacer(12.dp)
        Text(
            text = stringResource(DesignR.string.pqMigration_receive_title),
            color = ZashiColors.Text.textPrimary,
            style = ZashiTypography.textXl,
            fontWeight = FontWeight.SemiBold,
        )
        listOf(
            DesignR.string.pqMigration_receive_help_desc1,
            DesignR.string.pqMigration_receive_help_desc2,
            DesignR.string.pqMigration_receive_help_desc3,
            DesignR.string.pqMigration_receive_help_desc4,
        ).forEach {
            Spacer(8.dp)
            ZashiBulletText(
                stringResource(it),
                color = ZashiColors.Text.textTertiary,
                style = ZashiTypography.textSm,
            )
        }
    }
}

@Serializable
data object PqAddressInfoArgs
