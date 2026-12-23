package com.azimulkabir.actua.data

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.data.schedules.RecurConfig
import com.azimulkabir.actua.data.schedules.ScheduleDateCondition
import com.azimulkabir.actua.data.schedules.ScheduleFormFields
import com.azimulkabir.actua.data.schedules.ScheduledAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** Insights must not count a scheduled payment as upcoming once it is entered and in the balance. */
class ActuaRepositoryInsightsSchedulesTest {
    @Test
    fun aPaymentEnteredOnItsDueDateIsNoLongerUpcoming() = withRepository { repository ->
        assertTrue(repository.createAccount("Checking", offBudget = false, startingBalance = "0"))
        val today = DayDate.today()
        assertTrue(repository.createSchedule(
            ScheduleFormFields(
                name = "Rent",
                accountId = repository.accounts().single().id,
                amount = ScheduledAmount.Fixed(-100_000),
                date = ScheduleDateCondition.Recurring(RecurConfig(RecurConfig.Frequency.WEEKLY, 1, today)),
            ),
            "",
        ))
        val before = repository.insightsData().schedules.single().dates
        assertEquals(today.localDate, before.first())

        val id = repository.schedules().single().schedule.id
        assertTrue(repository.postScheduleTransaction(id, today = false))

        // The next date stays on today until a later run, but the payment is already in the balance.
        assertEquals(today, repository.schedules().single().schedule.nextDate)
        assertEquals(before.drop(1), repository.insightsData().schedules.single().dates)
    }

    private fun withRepository(block: (ActuaRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Insights schedules ${UUID.randomUUID()}")
        val previousBudget = ActiveBudgetStore(context).budgetId
        try {
            ActiveBudgetStore(context).budgetId = budget.id
            val repository = ActuaRepository(context)
            try {
                block(repository)
            } finally {
                repository.close()
            }
        } finally {
            ActiveBudgetStore(context).budgetId = previousBudget
            runCatching { files.deleteBudget(budget.id) }
        }
    }
}
