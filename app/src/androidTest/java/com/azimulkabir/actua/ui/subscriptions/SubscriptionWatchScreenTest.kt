package com.azimulkabir.actua.ui.subscriptions

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.subscriptions.Cadence
import com.azimulkabir.actua.data.subscriptions.Charge
import com.azimulkabir.actua.data.subscriptions.PriceRise
import com.azimulkabir.actua.data.subscriptions.Subscription
import com.azimulkabir.actua.ui.components.formatMoneyCents
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SubscriptionWatchScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val streaming = Subscription(
        charges = listOf(Charge("t1", LocalDate.of(2026, 12, 10), 1_600, "streaming", "Streaming", "checking")),
        cadence = Cadence.MONTHLY, usualCents = 1_600, varies = false, likely = false, isNew = false, stopped = false,
        rise = PriceRise(1_300, 1_600, LocalDate.of(2026, 11, 10), Cadence.MONTHLY), hasSchedule = false,
    )

    private fun text(id: Int, vararg values: Any) = compose.activity.getString(id, *values)
    private fun money(cents: Long) = formatMoneyCents(cents, hideDecimalPlaces = false)

    @Test fun aPriceRiseIsShownAndAPayeeCanBeHiddenAndBroughtBack() {
        var hidden by mutableStateOf(emptySet<String>())
        val scheduled = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                SubscriptionWatchScreen(
                    subscriptions = listOf(streaming), hiddenPayees = hidden, hideDecimalPlaces = false, notify = false,
                    onNotifyChange = {}, onHiddenChange = { id, hide -> hidden = if (hide) hidden + id else hidden - id },
                    onCreateSchedule = { scheduled += it.payeeId }, onBack = {},
                )
            }
        }
        val rise = text(R.string.subscription_rise, money(1_300), money(1_600), money(3_600))
        compose.onNodeWithText(rise).assertExists()

        compose.onNodeWithText(rise).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.subscription_create_schedule)).performClick()
        compose.waitForIdle()
        assertEquals(listOf("streaming"), scheduled)

        compose.onNodeWithText(rise).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.subscription_hide)).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(rise).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.subscription_none)).assertExists()
        compose.onNodeWithText(text(R.string.subscription_show_again)).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(rise).assertExists()
    }
}
