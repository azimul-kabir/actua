package com.azimulkabir.actua.data.insights

import com.azimulkabir.actua.data.home.MonthStartRule
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** The rows follow docs/SHARED_REPORTS_FORMAT.md, which Actuali shares. */
class SavedReportsTest {
    private val now = Instant.parse("2026-12-22T10:00:00.123Z")
    private val today = LocalDate.of(2026, 12, 19)

    /** The example in the format document. */
    private val example = """
        {"v":1,"type":"spending","name":"Dining by payee","range":{"mode":"relative","value":"last-3-months"},
        "accounts":["a1"],"groupBy":"payee","categories":["c1"],"compare":"previous-period",
        "updated":"2026-12-19T11:00:00Z"}
    """.trimIndent()

    private fun relative(period: SavedReportPeriod) = SavedReportRange.Relative(period)

    @Test
    fun `reads the format document's example`() {
        assertEquals(
            SavedReport(
                id = "r1", type = SavedReportType.SPENDING, name = "Dining by payee",
                range = relative(SavedReportPeriod.LAST_3_MONTHS), accountIds = listOf("a1"),
                groupBy = InsightsGroupBy.PAYEE, categoryIds = listOf("c1"), comparePrevious = true,
            ),
            SavedReports.parse("r1", example),
        )
    }

    @Test
    fun `deleted, unreadable and unknown version rows are skipped`() {
        assertNull(SavedReports.parse("r1", null))
        assertNull(SavedReports.parse("r1", ""))
        assertNull(SavedReports.parse("r1", "not json"))
        assertNull(SavedReports.parse("r1", """{"type":"spending"}"""))
        assertNull(SavedReports.parse("r1", """{"v":2,"type":"spending"}"""))
    }

    @Test
    fun `a setup Actua doesn't know is shown as unavailable and never rewritten`() {
        listOf(
            """{"v":1,"type":"year-review","name":"2026"}""",
            """{"v":1,"type":"spending","name":"2026","groupBy":"weekday"}""",
            """{"v":1,"type":"spending","name":"2026","compare":"last-year"}""",
            """{"v":1,"type":"cash-flow","name":"2026","range":{"mode":"relative","value":"last-week"}}""",
            """{"v":1,"type":"cash-flow","name":"2026","range":{"mode":"fixed","start":"2026-02-01","end":"2026-01-01"}}""",
        ).forEach { row ->
            assertEquals(row, SavedReport("r1", type = null, name = "2026"), SavedReports.parse("r1", row))
            assertNull(row, SavedReports.encode(row, SavedReport("r1", SavedReportType.SPENDING), now))
        }
        assertNull(SavedReports.encode("""{"v":2,"type":"spending"}""", SavedReport("r1", SavedReportType.SPENDING), now))
    }

    @Test
    fun `every type round trips with the fields it uses`() {
        SavedReportType.entries.forEach { type ->
            val report = SavedReport(
                id = "r1", type = type, name = "Mine",
                range = if (type.usesRange) SavedReportRange.Fixed(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31)) else relative(SavedReportPeriod.THIS_MONTH),
                accountIds = if (type.usesAccounts) listOf("a1", "a2") else emptyList(),
                groupBy = if (type == SavedReportType.SPENDING) InsightsGroupBy.TAG else InsightsGroupBy.CATEGORY,
                categoryIds = if (type.usesCategories) listOf("c1", "c2") else emptyList(),
                comparePrevious = type == SavedReportType.SPENDING,
            )
            val value = requireNotNull(SavedReports.encode(null, report, now))
            assertEquals(report, SavedReports.parse("r1", value))
            assertEquals(type.key, JSONObject(value).getString("type"))
            assertEquals(1, JSONObject(value).getInt("v"))
            assertEquals("2026-12-22T10:00:00Z", JSONObject(value).getString("updated"))
        }
    }

    @Test
    fun `defaults are left out of a new row`() {
        val json = JSONObject(SavedReports.encode(null, SavedReport("r1", SavedReportType.SPENDING), now)!!)
        listOf("name", "accounts", "categories", "compare").forEach { assertFalse(it, json.has(it)) }
        assertEquals("category", json.getString("groupBy"))
        assertEquals("this-month", json.getJSONObject("range").getString("value"))
    }

    @Test
    fun `an edit keeps fields Actua doesn't know and an unchanged report isn't rewritten`() {
        val row = """{"v":1,"type":"top-payees","range":{"mode":"relative","value":"this-month","anchor":"x"},"graph":"bar","compare":"previous-period"}"""
        val report = SavedReports.parse("r1", row)!!
        assertEquals(row, SavedReports.encode(row, report, now))

        val edited = JSONObject(SavedReports.encode(row, report.copy(name = "Shops"), now)!!)
        assertEquals("Shops", edited.getString("name"))
        assertEquals("bar", edited.getString("graph"))
        assertEquals("previous-period", edited.getString("compare"))
        assertEquals("x", edited.getJSONObject("range").getString("anchor"))

        val cleared = JSONObject(SavedReports.encode(edited.toString(), report.copy(name = null), now)!!)
        assertFalse(cleared.has("name"))
    }

    @Test
    fun `order follows the layout, then ids it doesn't list, without deleted reports`() {
        val rows = mapOf("d" to example, "b" to example, "gone" to null, "c" to """{"v":9}""", "a" to example)
        val layout = """{"v":1,"reports":["b","gone","missing","c"]}"""
        assertEquals(listOf("b", "missing", "c", "a", "d"), SavedReports.order(rows, layout))
        assertEquals(listOf("b", "a", "d"), SavedReports.list(rows, layout).reports.map { it.id })
        assertEquals(listOf("a", "b", "c", "d"), SavedReports.order(rows, null))
    }

    @Test
    fun `moving a report passes the next one on screen and keeps hidden ids`() {
        val order = listOf("a", "hidden", "b", "c")
        val visible = listOf("a", "b", "c")
        assertEquals(listOf("hidden", "b", "a", "c"), SavedReports.moved(order, visible, "a", up = false))
        assertEquals(listOf("b", "a", "hidden", "c"), SavedReports.moved(order, visible, "b", up = true))
        assertNull(SavedReports.moved(order, visible, "a", up = true))
        assertNull(SavedReports.moved(order, visible, "c", up = false))
    }

    @Test
    fun `a layout keeps its unknown fields and one in an unknown version is left alone`() {
        val json = JSONObject(SavedReports.encodeLayout("""{"v":1,"reports":["a"],"pages":2}""", listOf("b", "a"))!!)
        assertEquals(2, json.getInt("pages"))
        assertEquals("b", json.getJSONArray("reports").getString(0))
        assertNotNull(SavedReports.encodeLayout(null, listOf("a")))
        assertNull(SavedReports.encodeLayout("""{"v":2}""", listOf("a")))
        assertFalse(SavedReports.list(emptyMap(), """{"v":2}""").canReorder)
        assertTrue(SavedReports.list(emptyMap(), null).canReorder)
    }

    @Test
    fun `periods and what they compare with`() {
        fun day(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)
        val expected = mapOf(
            SavedReportPeriod.THIS_MONTH to (day(2026, 12, 1)..today to day(2026, 11, 1)..day(2026, 11, 19)),
            SavedReportPeriod.LAST_MONTH to (day(2026, 11, 1)..day(2026, 11, 30) to day(2026, 10, 1)..day(2026, 10, 31)),
            SavedReportPeriod.LAST_3_MONTHS to (day(2026, 10, 1)..today to day(2026, 7, 1)..day(2026, 9, 19)),
            SavedReportPeriod.LAST_12_MONTHS to (day(2026, 1, 1)..today to day(2025, 1, 1)..day(2025, 12, 19)),
            SavedReportPeriod.YEAR_TO_DATE to (day(2026, 1, 1)..today to day(2025, 1, 1)..day(2025, 12, 19)),
        )
        expected.forEach { (period, ranges) ->
            assertEquals(period.name, ranges.first, relative(period).resolve(today))
            assertEquals(period.name, ranges.second, relative(period).previous(today))
        }
    }

    @Test
    fun `last month follows the month start day, and a fixed range compares with as many days before it`() {
        assertEquals(
            LocalDate.of(2026, 10, 25)..LocalDate.of(2026, 11, 24),
            relative(SavedReportPeriod.LAST_MONTH).resolve(today, MonthStartRule(day = 25)),
        )
        val fixed = SavedReportRange.Fixed(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))
        assertEquals(LocalDate.of(2026, 1, 1)..LocalDate.of(2026, 1, 31), fixed.resolve(today))
        assertEquals(LocalDate.of(2025, 12, 1)..LocalDate.of(2025, 12, 31), fixed.previous(today))
    }
}
