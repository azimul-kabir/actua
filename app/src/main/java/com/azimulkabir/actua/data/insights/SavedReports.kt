package com.azimulkabir.actua.data.insights

import com.azimulkabir.actua.data.home.HomeSummaryPeriod
import com.azimulkabir.actua.data.home.MonthStartRule
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The report types shared with Actuali, by their key in docs/SHARED_REPORTS_FORMAT.md. */
enum class SavedReportType(val key: String) {
    CASH_FLOW("cash-flow"),
    SPENDING("spending"),
    CATEGORY_TREND("category-trend"),
    SPENDING_CALENDAR("spending-calendar"),
    TOP_PAYEES("top-payees"),
    NET_WORTH("net-worth"),
    BALANCE_FORECAST("balance-forecast"),
    BUDGET_PACE("budget-pace");

    /** The other types always show this month or the last 12. */
    val usesRange: Boolean get() = this == CASH_FLOW || this == SPENDING || this == TOP_PAYEES
    val usesAccounts: Boolean get() = this != BUDGET_PACE
    val usesCategories: Boolean
        get() = this == SPENDING || this == CATEGORY_TREND || this == SPENDING_CALENDAR || this == TOP_PAYEES
}

enum class SavedReportPeriod(val key: String) {
    THIS_MONTH("this-month"),
    LAST_MONTH("last-month"),
    LAST_3_MONTHS("last-3-months"),
    LAST_12_MONTHS("last-12-months"),
    YEAR_TO_DATE("year-to-date"),
}

sealed interface SavedReportRange {
    fun resolve(today: LocalDate, monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH): ClosedRange<LocalDate>

    /** The span the report compares with. */
    fun previous(today: LocalDate, monthStart: MonthStartRule = MonthStartRule.CALENDAR_MONTH): ClosedRange<LocalDate>

    /** Months follow the month start setting, as in the rest of Insights. */
    data class Relative(val period: SavedReportPeriod) : SavedReportRange {
        override fun resolve(today: LocalDate, monthStart: MonthStartRule): ClosedRange<LocalDate> = when (period) {
            SavedReportPeriod.THIS_MONTH -> InsightsPeriod.THIS_MONTH.range(today, monthStart)
            SavedReportPeriod.LAST_MONTH -> fullMonth(today, monthStart, back = 1)
            SavedReportPeriod.LAST_3_MONTHS -> InsightsPeriod.LAST_3_MONTHS.range(today, monthStart)
            SavedReportPeriod.LAST_12_MONTHS -> monthStart.startFor(anchor(today, monthStart).minusMonths(11))..today
            SavedReportPeriod.YEAR_TO_DATE -> InsightsPeriod.YEAR_TO_DATE.range(today, monthStart)
        }

        override fun previous(today: LocalDate, monthStart: MonthStartRule): ClosedRange<LocalDate> = when (period) {
            SavedReportPeriod.THIS_MONTH -> InsightsPeriod.THIS_MONTH.previous(today, monthStart)
            // A whole month compares with the whole month before it, however long each is.
            SavedReportPeriod.LAST_MONTH -> fullMonth(today, monthStart, back = 2)
            SavedReportPeriod.LAST_3_MONTHS -> InsightsPeriod.LAST_3_MONTHS.previous(today, monthStart)
            SavedReportPeriod.LAST_12_MONTHS ->
                monthStart.startFor(anchor(today, monthStart).minusMonths(23))..today.minusMonths(12)
            SavedReportPeriod.YEAR_TO_DATE -> InsightsPeriod.YEAR_TO_DATE.previous(today, monthStart)
        }

        private fun anchor(today: LocalDate, monthStart: MonthStartRule) =
            HomeSummaryPeriod.containing(today, monthStart).anchorMonth(monthStart)

        private fun fullMonth(today: LocalDate, monthStart: MonthStartRule, back: Long): ClosedRange<LocalDate> {
            val month = anchor(today, monthStart).minusMonths(back)
            return monthStart.startFor(month)..monthStart.startFor(month.plusMonths(1)).minusDays(1)
        }
    }

    /** Both days included. */
    data class Fixed(val start: LocalDate, val end: LocalDate) : SavedReportRange {
        override fun resolve(today: LocalDate, monthStart: MonthStartRule): ClosedRange<LocalDate> = start..end

        /** The same number of days, ending the day before [start]. */
        override fun previous(today: LocalDate, monthStart: MonthStartRule): ClosedRange<LocalDate> {
            val days = ChronoUnit.DAYS.between(start, end) + 1
            return start.minusDays(days)..start.minusDays(1)
        }
    }
}

/**
 * One saved Insights report. [type] is null when the row holds something Actua can't draw: a type,
 * period, grouping or comparison it doesn't know.
 */
data class SavedReport(
    val id: String,
    val type: SavedReportType?,
    /** Null shows the type's own title. */
    val name: String? = null,
    val range: SavedReportRange = SavedReportRange.Relative(SavedReportPeriod.THIS_MONTH),
    /** Empty means every on-budget account, or every account for net worth. */
    val accountIds: List<String> = emptyList(),
    val groupBy: InsightsGroupBy = InsightsGroupBy.CATEGORY,
    /** Empty means all spending. A category trend shows the first one. */
    val categoryIds: List<String> = emptyList(),
    val comparePrevious: Boolean = false,
)

/** [canReorder] is false when the order was written in a format version Actua doesn't know. */
data class SavedReportList(val reports: List<SavedReport>, val canReorder: Boolean) {
    companion object {
        val EMPTY = SavedReportList(emptyList(), canReorder = true)
    }
}

/**
 * Saved reports in Actual's synced `preferences` table, shared with Actuali (see
 * docs/SHARED_REPORTS_FORMAT.md): one row `actuali:report:<uuid>` per report and one for their order.
 * Rows are passed around as report id to raw value; a deleted report's value is null.
 */
internal object SavedReports {
    const val REPORT_PREFIX = "actuali:report:"
    const val LAYOUT_ID = "actuali:report_layout"
    private const val VERSION = 1

    /** Null for a deleted or unreadable row, or one in a version Actua doesn't know. */
    fun parse(id: String, value: String?): SavedReport? {
        val json = versioned(value) ?: return null
        val name = json.text("name")
        val unavailable = SavedReport(id, type = null, name = name)
        val type = SavedReportType.entries.firstOrNull { it.key == json.text("type") } ?: return unavailable
        val range = if (type.usesRange) parseRange(json) ?: return unavailable else DEFAULT_RANGE
        val spending = type == SavedReportType.SPENDING
        val groupBy = if (spending && !json.isNull("groupBy")) {
            InsightsGroupBy.entries.firstOrNull { it.key == json.text("groupBy") } ?: return unavailable
        } else {
            InsightsGroupBy.CATEGORY
        }
        val compare = spending && !json.isNull("compare")
        if (compare && json.text("compare") != COMPARE_PREVIOUS) return unavailable
        return SavedReport(
            id = id,
            type = type,
            name = name,
            range = range,
            accountIds = if (type.usesAccounts) json.strings("accounts") else emptyList(),
            groupBy = groupBy,
            categoryIds = if (type.usesCategories) json.strings("categories") else emptyList(),
            comparePrevious = compare,
        )
    }

    /**
     * The row value after saving [report] over [existing]. Only the fields that changed are touched, so
     * anything Actua doesn't know is kept. Returns [existing] when nothing changed, and null when that
     * row can't be edited here.
     */
    fun encode(existing: String?, report: SavedReport, now: Instant): String? {
        val type = report.type ?: return null
        val current = if (existing == null) null else parse(report.id, existing) ?: return null
        if (current != null && current.type != type) return null
        if (current == report) return existing
        val json = existing?.let { JSONObject(it) } ?: JSONObject().put("v", VERSION).put("type", type.key)
        if (current?.name != report.name) json.putOrRemove("name", report.name)
        if (type.usesRange && current?.range != report.range) json.put("range", encodeRange(report.range))
        if (type.usesAccounts && current?.accountIds != report.accountIds) json.putOrRemove("accounts", report.accountIds.toJson())
        if (type.usesCategories && current?.categoryIds != report.categoryIds) json.putOrRemove("categories", report.categoryIds.toJson())
        if (type == SavedReportType.SPENDING) {
            if (current?.groupBy != report.groupBy) json.put("groupBy", report.groupBy.key)
            if (current?.comparePrevious != report.comparePrevious) {
                json.putOrRemove("compare", COMPARE_PREVIOUS.takeIf { report.comparePrevious })
            }
        }
        return json.put("updated", now.truncatedTo(ChronoUnit.SECONDS).toString()).toString()
    }

    fun list(rows: Map<String, String?>, layout: String?) = SavedReportList(
        reports = order(rows, layout).mapNotNull { parse(it, rows[it]) },
        canReorder = canWriteLayout(layout),
    )

    /**
     * Every report id in order: the layout's, then the ones it doesn't list by id. Ids whose row Actua
     * can't read, or hasn't received yet, are kept; deleted ones are dropped.
     */
    fun order(rows: Map<String, String?>, layout: String?): List<String> {
        val listed = versioned(layout)?.strings("reports").orEmpty()
        return (listed + rows.keys.sorted()).distinct().filterNot { it in rows && rows[it] == null }
    }

    /** [order] with [id] moved past the next report on screen in that direction, or null if there is none. */
    fun moved(order: List<String>, visible: List<String>, id: String, up: Boolean): List<String>? {
        val position = visible.indexOf(id)
        if (position < 0) return null
        val neighbor = visible.getOrNull(if (up) position - 1 else position + 1) ?: return null
        val rest = order - id
        val target = rest.indexOf(neighbor)
        if (target < 0) return null
        return rest.toMutableList().apply { add(if (up) target else target + 1, id) }
    }

    /** The layout row's value for [ids], or null when the existing row is in a version Actua doesn't know. */
    fun encodeLayout(existing: String?, ids: List<String>): String? {
        if (!canWriteLayout(existing)) return null
        val json = versioned(existing) ?: JSONObject().put("v", VERSION)
        return json.put("reports", JSONArray(ids)).toString()
    }

    private fun canWriteLayout(existing: String?) = existing == null || versioned(existing) != null

    private fun versioned(value: String?): JSONObject? {
        val json = value?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return null
        return json.takeIf { (it.opt("v") as? Number)?.toDouble() == VERSION.toDouble() }
    }

    /** Null for a period Actua doesn't know; a report without a range shows this month. */
    private fun parseRange(json: JSONObject): SavedReportRange? {
        if (json.isNull("range")) return DEFAULT_RANGE
        val range = json.optJSONObject("range") ?: return null
        return when (range.text("mode")) {
            "relative" -> SavedReportPeriod.entries.firstOrNull { it.key == range.text("value") }
                ?.let { SavedReportRange.Relative(it) }
            "fixed" -> {
                val start = range.date("start") ?: return null
                val end = range.date("end") ?: return null
                if (end < start) null else SavedReportRange.Fixed(start, end)
            }
            else -> null
        }
    }

    private fun encodeRange(range: SavedReportRange): JSONObject = when (range) {
        is SavedReportRange.Relative -> JSONObject().put("mode", "relative").put("value", range.period.key)
        is SavedReportRange.Fixed ->
            JSONObject().put("mode", "fixed").put("start", range.start.toString()).put("end", range.end.toString())
    }

    private val InsightsGroupBy.key: String get() = name.lowercase(java.util.Locale.ROOT)

    private fun JSONObject.text(key: String): String? = (opt(key) as? String)?.takeIf(String::isNotBlank)

    private fun JSONObject.date(key: String): LocalDate? = text(key)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private fun JSONObject.strings(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { (array.opt(it) as? String)?.takeIf(String::isNotBlank) }.distinct()
    }

    private fun List<String>.toJson(): JSONArray? = takeIf { it.isNotEmpty() }?.let { JSONArray(it) }

    private fun JSONObject.putOrRemove(key: String, value: Any?) {
        if (value == null) remove(key) else put(key, value)
    }

    private const val COMPARE_PREVIOUS = "previous-period"
    private val DEFAULT_RANGE = SavedReportRange.Relative(SavedReportPeriod.THIS_MONTH)
}
