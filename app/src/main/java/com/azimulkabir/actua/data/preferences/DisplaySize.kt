package com.azimulkabir.actua.data.preferences

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import kotlin.math.roundToInt

/**
 * How large Actua draws itself, in percent of the phone's own display size. It scales text, icons and spacing
 * together. It stops at 85% because buttons shrink too and get harder to tap.
 */
enum class DisplaySize(val percent: Int) {
    Smaller(85),
    Small(90),
    Default(100),
    Large(110);

    /** The density to draw with on a screen of [densityDpi]. */
    fun scaledDensity(densityDpi: Int): Int = (densityDpi * percent / 100f).roundToInt()

    /**
     * The phone's own density, given the [drawnDensityDpi] this size led to. Dividing by the percentage is slightly off
     * because [scaledDensity] rounds, so [applicationDensityDpi] is used unless it belongs to another display.
     */
    fun phoneDensity(drawnDensityDpi: Int, applicationDensityDpi: Int): Int =
        if (scaledDensity(applicationDensityDpi) == drawnDensityDpi) applicationDensityDpi
        else (drawnDensityDpi * 100f / percent).roundToInt()

    companion object {
        /** The saved size; anything unknown or missing is [Default]. */
        fun fromStored(percent: Int): DisplaySize = entries.firstOrNull { it.percent == percent } ?: Default
    }
}

/**
 * This context at the chosen [DisplaySize]. Activities wrap their base context with it, so dialogs, sheets and menus,
 * which open in windows of their own, are scaled as well. Widgets and notifications are drawn from the application
 * context and keep the phone's size.
 */
fun Context.withDisplaySize(): Context {
    val size = DisplayPreferences(this).displaySize
    val phoneDensity = resources.configuration.densityDpi
    if (size == DisplaySize.Default || phoneDensity == Configuration.DENSITY_DPI_UNDEFINED) return this

    // Only the density is overridden, so rotation, night mode, language and font size still follow the system.
    val override = Configuration().apply {
        fontScale = 0f
        densityDpi = size.scaledDensity(phoneDensity)
    }
    return createConfigurationContext(override)
}

/** Opens this activity again where it was, at the size just chosen. */
fun Activity.applyDisplaySize() {
    // A widget, link or share that opened the app was handled already and must not run a second time.
    intent = Intent(this, javaClass)
    recreate()
}
