package com.azimulkabir.actua.data.subscriptions

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** One payment to a payee. [cents] is what was paid, above zero. */
data class Charge(
    val id: String,
    val date: LocalDate,
    val cents: Long,
    val payeeId: String,
    val payeeName: String,
    val accountId: String,
)

/** The amount an unfinished schedule for a payee expects, above zero, or null when it isn't one fixed amount. */
data class ScheduledCharge(val cents: Long?, val toleranceCents: Long = 0)

/**
 * How often a charge comes. [slackDays] is how far a charge may be from its date, for weekends and holidays;
 * a charge is missing [graceDays] after its date, and no longer worth mentioning after [forgetDays].
 */
enum class Cadence(val perYear: Int, val slackDays: Int, val graceDays: Int, val forgetDays: Int, val newDays: Int) {
    WEEKLY(52, 2, 5, 28, 50),
    EVERY_TWO_WEEKS(26, 3, 7, 45, 75),
    MONTHLY(12, 4, 10, 95, 100),
    YEARLY(1, 10, 30, 120, 0);

    fun after(date: LocalDate, periods: Long = 1): LocalDate = when (this) {
        WEEKLY -> date.plusWeeks(periods)
        EVERY_TWO_WEEKS -> date.plusWeeks(2 * periods)
        MONTHLY -> date.plusMonths(periods)
        YEARLY -> date.plusYears(periods)
    }

    /** 1 when [to] is the next charge after [from], 2 when one was skipped in between, else 0. */
    fun periodsBetween(from: LocalDate, to: LocalDate): Int = (1..if (this == YEARLY) 1 else 2)
        .firstOrNull { abs(ChronoUnit.DAYS.between(after(from, it.toLong()), to)) <= slackDays } ?: 0
}

/** A price that went up and stayed up. */
data class PriceRise(val fromCents: Long, val toCents: Long, val since: LocalDate, val cadence: Cadence) {
    val yearlyCents: Long get() = (toCents - fromCents) * cadence.perYear
}

data class Subscription(
    /** Every payment that belongs to it, oldest first. */
    val charges: List<Charge>,
    val cadence: Cadence,
    /** What it usually costs; an average when it [varies]. */
    val usualCents: Long,
    /** A bill that differs each time, such as electricity. It never has a [rise]. */
    val varies: Boolean,
    /** Only two charges so far. */
    val likely: Boolean,
    /** The payee has only just started charging. */
    val isNew: Boolean,
    /** An expected charge hasn't come, although the account has later transactions. */
    val stopped: Boolean,
    val rise: PriceRise?,
    val hasSchedule: Boolean,
) {
    val payeeId: String get() = charges.last().payeeId
    val payeeName: String get() = charges.last().payeeName
    val accountId: String get() = charges.last().accountId
    val id: String get() = "$payeeId:${charges.first().id}"
    val nextDate: LocalDate get() = cadence.after(charges.last().date)
    val yearlyCents: Long get() = usualCents * cadence.perYear

    /** One key for each change worth a notification, the same for as long as the change is the same. */
    val changeKeys: List<String> get() = listOfNotNull(
        rise?.let { "rise:$payeeId:${it.toCents}" },
        "new:$payeeId".takeIf { isNew },
    )
}

/**
 * Finds the charges that repeat (#2471). `ScheduleDiscovery` matches Actual and stays as it is; this looks for
 * something else: how a charge changes over time, which needs the whole run and not only its last three payments.
 *
 * A payee's payments are first read as one run. If they aren't regular, as with a shop that also sells a
 * subscription, each amount that repeats on its own is followed instead, across a price change.
 */
object SubscriptionWatch {
    /** How far back payments are read: enough for three yearly ones. */
    const val HISTORY_MONTHS = 38L
    private const val RECENT_RISE_DAYS = 100L

    fun find(
        charges: List<Charge>,
        /** Unfinished schedules by payee id. */
        schedules: Map<String, ScheduledCharge>,
        /** The date of the last transaction of any kind in each open account. */
        latestByAccount: Map<String, LocalDate>,
        today: LocalDate,
    ): List<Subscription> {
        val historyStart = charges.minOfOrNull { it.date } ?: return emptyList()
        return charges.groupBy { it.payeeId }.values.flatMap { payments ->
            val sorted = payments.sortedWith(compareBy({ it.date }, { it.id }))
            runs(sorted).mapNotNull { (run, cadence) ->
                describe(run, cadence, sorted, schedules[run.last().payeeId], historyStart, latestByAccount, today)
            }
        }
    }

    // --- Finding runs --------------------------------------------------------------------------------------

    private fun runs(payments: List<Charge>): List<Pair<List<Charge>, Cadence>> {
        val whole = Cadence.entries.map { regularEnd(payments, it) to it }
            .filter { (run, cadence) -> isRepeating(run, cadence, payments) }
            .maxByOrNull { it.first.size }
        if (whole != null) return listOf(whole)

        val used = mutableSetOf<String>()
        return payments.groupBy { it.cents }.values.filter { it.size >= 3 }.sortedBy { it.first().date }.mapNotNull { same ->
            if (same.any { it.id in used }) return@mapNotNull null
            Cadence.entries.map { regularEnd(same, it) to it }
                .filter { it.first.size >= 3 && it.second != Cadence.YEARLY }
                .maxByOrNull { it.first.size }
                ?.let { (run, cadence) -> followed(run, cadence, payments.filterNot { it.id in used }) to cadence }
                ?.also { (run, _) -> run.mapTo(used) { it.id } }
        }
    }

    /** The latest payments that come [cadence] apart. At most every third may be skipped. */
    private fun regularEnd(payments: List<Charge>, cadence: Cadence): List<Charge> {
        var first = payments.lastIndex
        while (first > 0 && cadence.periodsBetween(payments[first - 1].date, payments[first].date) > 0) first--
        var run = payments.drop(first)
        while (true) {
            val skips = (1..run.lastIndex).filter { cadence.periodsBetween(run[it - 1].date, run[it].date) > 1 }
            if (skips.size * 3 <= run.size - 1) return run
            run = run.drop(skips.first())
        }
    }

    private fun isRepeating(run: List<Charge>, cadence: Cadence, payments: List<Charge>): Boolean {
        val amounts = run.map { it.cents }
        return when {
            // A shop visited around the same day two years running is not a subscription.
            cadence == Cadence.YEARLY -> run.size >= 2 && run.size == payments.size &&
                amounts.zipWithNext().all { (before, after) -> after in before * 2 / 3..before * 3 / 2 }
            run.size == 2 -> payments.size == 2 && amounts[0] == amounts[1]
            isSteady(run) -> run.size >= 3
            else -> cadence == Cadence.MONTHLY && run.size >= 4
        }
    }

    /** [run] with the payments that came when its next one was due, so a price change doesn't end it. */
    private fun followed(run: List<Charge>, cadence: Cadence, payments: List<Charge>): List<Charge> {
        val result = run.toMutableList()
        while (true) {
            val last = result.last()
            val next = payments
                .filter { it.date > last.date && cadence.periodsBetween(last.date, it.date) > 0 && it.cents in last.cents / 2..last.cents * 2 }
                .minWithOrNull(compareBy({ it.cents != last.cents }, { cadence.periodsBetween(last.date, it.date) }, { abs(it.cents - last.cents) }))
                ?: return result
            result += next
        }
    }

    /** Payments in a row with the same amount, together. */
    private fun prices(run: List<Charge>): List<List<Charge>> = run.fold(mutableListOf<MutableList<Charge>>()) { prices, charge ->
        if (prices.lastOrNull()?.last()?.cents == charge.cents) prices.last() += charge else prices += mutableListOf(charge)
        prices
    }

    /** Whether the amount mostly stays the same from one payment to the next. */
    private fun isSteady(run: List<Charge>): Boolean = prices(run).size - 1 <= maxOf(1, (run.size - 1) / 3)

    // --- Describing one ------------------------------------------------------------------------------------

    private fun describe(
        run: List<Charge>,
        cadence: Cadence,
        payments: List<Charge>,
        schedule: ScheduledCharge?,
        historyStart: LocalDate,
        latestByAccount: Map<String, LocalDate>,
        today: LocalDate,
    ): Subscription? {
        val last = run.last()
        val due = cadence.after(last.date)
        // An account that hasn't been imported for a while says nothing about its subscriptions.
        val latest = latestByAccount[last.accountId] ?: latestByAccount.values.maxOrNull() ?: last.date
        val known = minOf(latest, today)
        if (known > due.plusDays(cadence.forgetDays.toLong())) return null
        val stopped = known > due.plusDays(cadence.graceDays.toLong())

        val started = run.first().date
        val isNew = !stopped && run.first() == payments.first() && cadence.newDays > 0 &&
            started > today.minusDays(cadence.newDays.toLong()) && historyStart <= started.minusDays(45)
        val likely = run.size == 2 && cadence != Cadence.YEARLY
        if (likely && !isNew) return null

        val varies = cadence != Cadence.YEARLY && !isSteady(run)
        val levels = prices(run)
        // One payment at a new price may be a one-off. A yearly one can't wait another year.
        fun lasting(price: List<Charge>) = price.size >= 2 || cadence == Cadence.YEARLY
        val current = if (levels.size == 1 || lasting(levels.last())) levels.last() else levels[levels.lastIndex - 1]
        val before = levels.getOrNull(levels.lastIndex - 1)
        fun priceRise(from: Long, price: List<Charge>, tolerance: Long = 0) = PriceRise(from, price.first().cents, price.first().date, cadence)
            // Less than one percent is rounding or an exchange rate.
            .takeIf { it.toCents - from > maxOf(tolerance, from / 100) && it.since >= today.minusDays(RECENT_RISE_DAYS) }
        val rise = when {
            varies || stopped || !lasting(levels.last()) -> null
            before != null && lasting(before) -> priceRise(before.first().cents, levels.last())
            else -> schedule?.let { expected -> expected.cents?.let { priceRise(it, levels.last(), expected.toleranceCents) } }
        }
        return Subscription(
            charges = run,
            cadence = cadence,
            usualCents = if (varies) run.takeLast(12).map { it.cents }.average().toLong() else current.first().cents,
            varies = varies,
            likely = likely,
            isNew = isNew,
            stopped = stopped,
            rise = rise,
            hasSchedule = schedule != null,
        )
    }
}
