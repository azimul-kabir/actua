package com.azimulkabir.actua.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.material3.MotionScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActuaMotionTest {
    private val classic = ActuaMotion(null)
    private val expressive = ActuaMotion(MotionScheme.expressive())

    @Test fun classicKeepsTheTimingItIsGiven() {
        val slide = classic.spatial<Float>(260, classicDelayMillis = 120) as TweenSpec<Float>
        assertEquals(260, slide.durationMillis)
        assertEquals(120, slide.delay)
        assertEquals(180, (classic.effects<Float>(180, MotionSpeed.Slow) as TweenSpec<Float>).durationMillis)
        assertEquals(450, (classic.progress<Float>(450) as TweenSpec<Float>).durationMillis)
    }

    @Test fun expressiveUsesTheMotionScheme() {
        val scheme = MotionScheme.expressive()
        assertEquals(scheme.fastSpatialSpec<Float>(), expressive.spatial<Float>(220, MotionSpeed.Fast))
        assertEquals(scheme.defaultSpatialSpec<Float>(), expressive.spatial<Float>(220))
        assertEquals(scheme.slowSpatialSpec<Float>(), expressive.spatial<Float>(220, MotionSpeed.Slow))
        assertEquals(scheme.fastEffectsSpec<Float>(), expressive.effects<Float>(90, MotionSpeed.Fast))
        assertEquals(scheme.defaultEffectsSpec<Float>(), expressive.effects<Float>(90))
        assertEquals(scheme.slowEffectsSpec<Float>(), expressive.effects<Float>(90, MotionSpeed.Slow))
    }

    @Test fun expressiveFadesAndProgressNeverPassTheirTarget() {
        val specs: List<FiniteAnimationSpec<Float>> =
            MotionSpeed.entries.map { expressive.effects<Float>(90, it) } + expressive.progress(450)
        specs.forEach { assertTrue((it as SpringSpec<Float>).dampingRatio >= Spring.DampingRatioNoBouncy) }
    }

    @Test fun animationsFollowTheSystemDurationScale() {
        assertFalse(animationsEnabled(0f))
        assertTrue(animationsEnabled(0.5f))
        assertTrue(animationsEnabled(1f))
        assertTrue(animationsEnabled(10f))
    }
}
