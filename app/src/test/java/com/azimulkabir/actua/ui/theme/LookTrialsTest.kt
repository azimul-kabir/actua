package com.azimulkabir.actua.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LookTrialsTest {
    private var clock = 5_000L
    private val trials = LookTrials { clock }
    private val nord = LookChoice(theme = AppTheme.Nord)
    private val teal = LookChoice(accent = AccentPalette.Teal)

    @Test
    fun aTrialShowsTheLookUntilItsTimeIsUp() {
        trials.start(nord)
        assertEquals(nord, trials.running)
        assertEquals(PaletteTheme.Nord, trials.running?.appLook()?.theme)

        clock += LookTrials.DURATION_MILLIS - 1
        trials.expireIfDue()
        assertEquals(nord, trials.running)
        assertEquals(1L, trials.remainingMillis)

        clock += 1
        trials.expireIfDue()
        assertNull(trials.running)
        assertEquals(LookTrials.State.Ended, trials.state.value)
    }

    @Test
    fun stoppingEndsTheTrialWithoutTheTimeIsUpMessage() {
        trials.start(teal)
        trials.stop()
        assertEquals(LookTrials.State.Idle, trials.state.value)
        trials.expireIfDue()
        assertEquals(LookTrials.State.Idle, trials.state.value)
    }

    @Test
    fun changingTheLookBeingTriedGivesItNoMoreTime() {
        trials.start(LookChoice(accent = AccentPalette.Custom, customAccent = 1))
        clock += 60_000
        val changed = LookChoice(accent = AccentPalette.Custom, customAccent = 2)
        trials.update(changed)
        assertEquals(changed, trials.running)
        assertEquals(LookTrials.DURATION_MILLIS - 60_000, trials.remainingMillis)
    }

    @Test
    fun nothingIsBeingTriedAfterARestart() {
        trials.start(nord)
        // A new process starts with a new instance, and nothing was stored.
        assertNull(LookTrials { clock }.running)
    }

    @Test
    fun buyingSupportDuringATrialSavesTheLookOnce() {
        val saved = mutableListOf<LookChoice>()
        trials.start(nord)
        trials.keep { choice ->
            assertEquals("still shown while it is saved", nord, trials.running)
            saved += choice
        }
        trials.keep { saved += it }
        assertEquals(listOf(nord), saved)
        assertNull(trials.running)
    }
}
