package com.azimulkabir.actua.data.schedules

enum class ScheduleStatus { COMPLETED, PAID, DUE, UPCOMING, MISSED, SCHEDULED }

object ScheduleUpcomingLength {
    /**
     * The window a schedule uses, as Actual picks it: its own `custom_upcoming_length`, else the
     * budget's synced `upcomingScheduledTransactionLength` preference, else (in [days]) 7 days.
     */
    fun effective(custom: String?, budgetDefault: String?): String? =
        custom?.takeIf(String::isNotEmpty) ?: budgetDefault?.takeIf(String::isNotEmpty)

    fun days(raw: String?, today: DayDate): Int {
        val value = raw?.takeIf(String::isNotEmpty) ?: "7"
        val monthStart = DayDate(today.year, today.month, 1)
        return when (value) {
            "currentMonth" -> DayDate.lastDay(today.year, today.month) - today.day
            "oneMonth" -> monthStart.daysUntil(monthStart.addingMonths(1))
            else -> {
                if ('-' !in value) return value.toIntOrNull() ?: 7
                val parts = value.split('-', limit = 2); val amount = parts[0].toIntOrNull()?.coerceAtLeast(1) ?: return 7
                when (parts[1]) {
                    "day" -> amount; "week" -> amount * 7
                    "month" -> monthStart.daysUntil(today.addingMonths(amount)) + 1
                    "year" -> monthStart.daysUntil(today.addingMonths(amount * 12)) + 1
                    else -> 7
                }
            }
        }
    }
}

object ScheduleStatusCalculator {
    fun status(nextDate: DayDate?, completed: Boolean, hasTransaction: Boolean,
        upcomingLength: String?, today: DayDate): ScheduleStatus {
        if (completed) return ScheduleStatus.COMPLETED
        if (hasTransaction) return ScheduleStatus.PAID
        if (nextDate == null) return ScheduleStatus.SCHEDULED
        if (nextDate == today) return ScheduleStatus.DUE
        if (nextDate > today && nextDate <= today.addingDays(ScheduleUpcomingLength.days(upcomingLength, today))) return ScheduleStatus.UPCOMING
        if (nextDate < today) return ScheduleStatus.MISSED
        return ScheduleStatus.SCHEDULED
    }

    /**
     * The first day on which a linked transaction pays the occurrence on [nextDate]. An approximate date
     * accepts one up to 2 days early, but, as in Actual 27.1.0, only after the previous occurrence, so a
     * payment for yesterday doesn't also pay today.
     */
    fun occurrenceMatchStartDate(
        nextDate: DayDate,
        dateOp: String?,
        postsTransaction: Boolean,
        dateCondition: ScheduleDateCondition?,
    ): DayDate {
        if (dateOp == "is" || postsTransaction) return nextDate
        val config = (dateCondition as? ScheduleDateCondition.Recurring)?.config
        val previous = config?.let {
            (1..LOOKBACK_DAYS).map { days -> nextDate.addingDays(-days) }
                .firstOrNull { day -> ScheduleRecurrence.nextOccurrenceAfter(config, day.addingDays(-1)) == day }
        }
        return previous?.addingDays(1) ?: nextDate.addingDays(-LOOKBACK_DAYS)
    }

    const val LOOKBACK_DAYS = 2

    /**
     * The date a posted occurrence gets: the [shown] due date (the user's weekend days), unless that
     * falls before the window in which a linked transaction counts as paying [stored] (an exact-date
     * or auto-posting schedule matches from the stored date itself), in which case the stored date
     * stays so the occurrence is still recognised as paid.
     */
    fun postedDate(
        stored: DayDate,
        shown: DayDate?,
        dateOp: String?,
        postsTransaction: Boolean,
        dateCondition: ScheduleDateCondition?,
    ): DayDate = shown?.takeIf {
        it >= occurrenceMatchStartDate(stored, dateOp, postsTransaction, dateCondition)
    } ?: stored
}
