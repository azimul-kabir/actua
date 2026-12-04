package com.azimulkabir.actua.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.data.schedules.ActualScheduleSummary
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.data.schedules.ScheduleAmountOp
import com.azimulkabir.actua.data.schedules.ScheduleDateCondition
import com.azimulkabir.actua.data.schedules.ScheduleListItem
import com.azimulkabir.actua.data.schedules.ScheduleStatus
import com.azimulkabir.actua.data.schedules.ScheduledAmount
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.danger
import com.azimulkabir.actua.ui.theme.success
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SchedulesAmountColorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun scheduledAmountsUseTheColorForTheirSign() {
        val colors = lightColorScheme()
        var danger = Color.Unspecified
        var success = Color.Unspecified

        compose.setContent {
            MaterialTheme(colorScheme = colors) {
                danger = colors.danger
                success = colors.success
                SchedulesScreen(
                    schedules = listOf(schedule("Rent", -1_250L), schedule("Income", 9_350L), schedule("Zero", 0L)),
                    hideDecimalPlaces = false,
                    canAdd = true,
                    onBack = {},
                    onAdd = {},
                    onFind = {},
                    onCalendar = {},
                    onEdit = {},
                    onPost = { _, _ -> },
                    onSkip = {},
                    onSetCompleted = { _, _ -> },
                    onDelete = {},
                )
            }
        }

        fun assertColor(amount: Long, expected: Color) {
            val pixels = compose.onNodeWithText(formatMoneyCents(amount, false), useUnmergedTree = true)
                .captureToImage().toPixelMap()
            assertTrue((0 until pixels.height).any { y ->
                (0 until pixels.width).any { x -> pixels[x, y] == expected }
            })
        }

        assertColor(-1_250L, danger)
        assertColor(9_350L, success)
        assertColor(0L, colors.onSurface)
    }

    private fun schedule(name: String, amount: Long): ScheduleListItem {
        val day = DayDate(2026, 10, 15)
        return ScheduleListItem(
            ActualScheduleSummary(
                name, name, null, day, null, null, "checking", null,
                ScheduledAmount.Fixed(amount), ScheduleAmountOp.EXACT, "is", ScheduleDateCondition.Fixed(day),
                false, false, null, null, false, null, null, null,
            ),
            ScheduleStatus.UPCOMING,
            "Checking",
            null,
        )
    }
}
