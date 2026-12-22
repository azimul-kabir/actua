package com.azimulkabir.actua.data.home

import org.json.JSONObject
import java.time.DayOfWeek

/**
 * The synced form of a [MonthStartRule], shared with Actuali (see docs/SETTINGS_SYNC.md):
 * `{"day":25,"adjustment":"previousWorkingDay","weekend":["fri","sat"]}`. Holidays stay on the device.
 */
internal object MonthStartSync {
    private val adjustments = mapOf(
        StartDayAdjustment.NONE to "none",
        StartDayAdjustment.PREVIOUS_WORKING_DAY to "previousWorkingDay",
        StartDayAdjustment.NEXT_WORKING_DAY to "nextWorkingDay",
    )

    // Names, not numbers: the two apps number weekdays differently.
    private val weekdays = DayOfWeek.values().associateWith { it.name.take(3).lowercase(java.util.Locale.ROOT) }

    /** Always the same text for the same rule, so encoded values can be compared. */
    fun encode(rule: MonthStartRule): String {
        val weekend = rule.weekendDays.sorted().joinToString(",") { "\"${weekdays.getValue(it)}\"" }
        return """{"day":${rule.day.coerceIn(1, 31)},"adjustment":"${adjustments.getValue(rule.adjustment)}","weekend":[$weekend]}"""
    }

    /** The rule in [value] without holidays, or null when any part of it is missing or unknown. */
    fun decode(value: String): MonthStartRule? = runCatching {
        val json = JSONObject(value)
        val day = (json.get("day") as Int).also { require(it in 1..31) }
        val adjustment = adjustments.entries.first { it.value == json.get("adjustment") }.key
        val names = json.getJSONArray("weekend")
        val weekend = (0 until names.length()).mapTo(mutableSetOf()) { index ->
            weekdays.entries.first { it.value == names.get(index) }.key
        }
        MonthStartRule(day, adjustment, weekend)
    }.getOrNull()
}
