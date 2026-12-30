package com.azimulkabir.actua.billing

import android.content.Context
import com.azimulkabir.actua.data.preferences.AppIcons
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.SupporterPerks
import com.azimulkabir.actua.ui.theme.LookTrial
import com.azimulkabir.actua.widget.WidgetUpdater
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Registers what has to happen when support lapses or returns. Every choice is kept through a lapse and only stops
 * being applied; accent colors, themes, celebrations, the greeting and icons check the status where they are drawn,
 * so only the launcher icon and the widgets need an action. Call once at app start, before anything records the
 * supporter status. Does nothing where Play billing is unavailable.
 */
fun registerSupporterExtras(context: Context) {
    if (!supporterPerksAvailable()) return
    val appContext = context.applicationContext
    SupporterPerks.register(AppIcons.RESET_ID) { AppIcons(appContext).putAway() }
    SupporterPerks.onGained(AppIcons.RESET_ID) { AppIcons(appContext).bringBack() }
    // Support bought while trying a look keeps that look, in place of Material You and any earlier choice.
    SupporterPerks.onGained(LOOK_TRIAL_ID) {
        LookTrial.keep { choice ->
            DisplayPreferences(appContext).apply {
                useDynamicColor = false
                lookChoice = choice
            }
        }
    }
    // A widget takes its style and colors from the status when it is drawn, so either change redraws them once.
    SupporterPerks.register(WIDGETS_ID) { WidgetUpdater.requestAllAsync(appContext) }
    SupporterPerks.onGained(WIDGETS_ID) { WidgetUpdater.requestAllAsync(appContext) }
}

private const val LOOK_TRIAL_ID = "look_trial"
private const val WIDGETS_ID = "widgets"
private const val PLAY_ANSWER_TIMEOUT_MILLIS = 30_000L

/**
 * App-start check of the cached supporter status, at most once a day, so a refund or a lapsed
 * subscription is noticed without the user visiting Settings. Does nothing where Play billing is unavailable.
 * Call from the main thread: the billing manager must be started and stopped there.
 */
suspend fun refreshSupporterPerksIfDue(context: Context) {
    if (!supporterPerksAvailable()) return
    val perks = SupporterPerks(context)
    if (!perks.isCheckDue()) return
    val manager = createSupportBillingManager(context)
    manager.start()
    try {
        // No answer (offline, Play unavailable) leaves the cache as it was and tries again next start.
        val answered = withTimeoutOrNull(PLAY_ANSWER_TIMEOUT_MILLIS) { manager.state.first { it.purchasesRestored } }
        if (answered != null) perks.record(answered)
    } finally {
        manager.stop()
    }
}
