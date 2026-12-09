package co.electriccoin.zcash.ui.screen.pqmigration.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.electriccoin.zcash.ui.design.theme.colors.ZashiColors
import co.electriccoin.zcash.ui.design.theme.typography.ZashiTypography
import co.electriccoin.zcash.ui.design.util.StringResource
import co.electriccoin.zcash.ui.design.util.getValue

/** One icon, title and line of the PQ announcement and help sheets. */
data class PqInfoPointState(
    @param:DrawableRes val icon: Int,
    val title: StringResource,
    val text: StringResource,
)

@Composable
fun PqInfoPoint(
    state: PqInfoPointState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(state.icon),
            contentDescription = null,
            // The vectors carry a fixed stroke colour; tint them with the text colour so they follow the theme.
            colorFilter = ColorFilter.tint(ZashiColors.Text.textPrimary),
            modifier = Modifier.padding(top = 1.dp).size(20.dp)
        )
        Column {
            Text(
                text = state.title.getValue(),
                color = ZashiColors.Text.textPrimary,
                style = ZashiTypography.textSm,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = state.text.getValue(),
                color = ZashiColors.Text.textTertiary,
                style = ZashiTypography.textSm,
            )
        }
    }
}
