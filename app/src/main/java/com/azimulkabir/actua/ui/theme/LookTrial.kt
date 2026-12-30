package com.azimulkabir.actua.ui.theme

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A choice of app colors and font as it is stored: everything behind an [AppLook]. */
data class LookChoice(
    val theme: AppTheme = AppTheme.Actua,
    val accent: AccentPalette = AccentPalette.Violet,
    val customAccent: Int? = null,
    val catppuccinFlavor: CatppuccinFlavor = CatppuccinFlavor.Mocha,
    val catppuccinAccent: CatppuccinAccent = CatppuccinAccent.Mauve,
    val font: AppFont = AppFont.System,
    /** Material You's device colors are on, over the accent and theme. */
    val materialYou: Boolean = false,
) {
    fun appLook(): AppLook = AppLook(
        accent, customAccent,
        when (theme) {
            AppTheme.Actua -> null
            AppTheme.PureBlack -> PureBlackTheme(accent, customAccent)
            AppTheme.Catppuccin -> CatppuccinTheme(catppuccinFlavor, catppuccinAccent)
            AppTheme.Nord -> PaletteTheme.Nord
            AppTheme.Gruvbox -> PaletteTheme.Gruvbox
            AppTheme.Solarized -> PaletteTheme.Solarized
            AppTheme.RosePine -> PaletteTheme.RosePine
        },
        font,
    )
}

/**
 * Lets someone who isn't a supporter see a locked look across the whole app for [DURATION_MILLIS].
 *
 * A trial lives in memory only and never touches the stored choices or the cached supporter status, so the previous
 * look is back on its own if Actua is closed or killed or the phone restarts. [now] has to be a clock that the
 * user can't set, so changing the date never extends a trial.
 */
class LookTrials(private val now: () -> Long) {
    sealed interface State {
        data object Idle : State
        data class Running(val choice: LookChoice, val endsAt: Long) : State

        /** Time is up and the user hasn't been told yet. */
        data object Ended : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    /** The look being tried now, or null. */
    val running: LookChoice? get() = (state.value as? State.Running)?.choice

    val remainingMillis: Long get() = (state.value as? State.Running)?.let { (it.endsAt - now()).coerceAtLeast(0) } ?: 0

    /** Shows [choice] for a full trial, in place of any other look being tried. */
    fun start(choice: LookChoice) {
        _state.value = State.Running(choice, now() + DURATION_MILLIS)
    }

    /** Changes the look being tried, such as its accent, without giving it more time. */
    fun update(choice: LookChoice) {
        val current = _state.value as? State.Running ?: return
        _state.value = current.copy(choice = choice)
    }

    /** Ends the trial, or puts away the message that it has ended. */
    fun stop() {
        _state.value = State.Idle
    }

    fun expireIfDue() {
        val current = _state.value as? State.Running ?: return
        if (now() >= current.endsAt) _state.value = State.Ended
    }

    /** Support was bought: hands the look being tried to [save], then ends the trial, so it stays on without a flicker. */
    fun keep(save: (LookChoice) -> Unit) {
        running?.let(save)
        stop()
    }

    companion object {
        const val DURATION_MILLIS = 10L * 60 * 1000
    }
}

/** The app's one look trial. Time since boot, sleep included, which setting the clock doesn't change. */
val LookTrial = LookTrials(SystemClock::elapsedRealtime)
