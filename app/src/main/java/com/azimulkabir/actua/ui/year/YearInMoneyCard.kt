package com.azimulkabir.actua.ui.year

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.components.ActuaListRow

/** The way into the story of [year] from Home, where [onDismiss] puts it away, and from Insights. */
class YearInMoneyOffer(val year: Int, val onOpen: () -> Unit, val onDismiss: (() -> Unit)? = null)

/** The offer as a row, for the card it sits in. */
@Composable
internal fun YearInMoneyRow(offer: YearInMoneyOffer, modifier: Modifier = Modifier) = ActuaListRow(
    title = { Text(stringResource(R.string.year_title)) },
    subtitle = {
        Text(
            stringResource(R.string.year_caption, offer.year.toString()),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    },
    leading = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    trailing = offer.onDismiss?.let { dismiss ->
        {
            IconButton(onClick = dismiss) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.year_dismiss))
            }
        }
    },
    onClick = offer.onOpen,
    modifier = modifier.testTag("yearInMoney"),
)

/** The last year whose card was dismissed on Home. On this device only. */
internal class YearInMoneyPreferences(context: Context) {
    private val values = context.applicationContext.getSharedPreferences("year_in_money", Context.MODE_PRIVATE)

    var dismissedYear: Int
        get() = values.getInt("dismissed_year", 0)
        set(value) = values.edit { putInt("dismissed_year", value) }
}
