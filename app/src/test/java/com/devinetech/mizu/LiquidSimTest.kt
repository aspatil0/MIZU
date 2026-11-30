package com.devinetech.mizu

import com.devinetech.mizu.ui.fill.LiquidSim
import com.devinetech.mizu.ui.fill.quarter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidSimTest {

    private fun LiquidSim.run(seconds: Float) = repeat((seconds * 60).toInt()) { step(1f / 60f) }

    @Test
    fun `the level settles on the target`() {
        val sim = LiquidSim().apply { target = 0.6f }
        sim.run(4f)
        assertEquals(0.6f, sim.level, 0.005f)
        assertTrue(sim.isSettled)
    }

    @Test
    fun `a drink raises the waves and they calm down again`() {
        val sim = LiquidSim().apply { target = 0.5f }
        sim.run(4f)
        val calm = sim.waveAmp
        sim.splash(1f)
        sim.run(0.2f)
        assertTrue("waves should spike", sim.waveAmp > calm * 2f)
        sim.run(6f)
        assertEquals(calm, sim.waveAmp, 0.1f)
        assertTrue(sim.isSettled)
    }

    @Test
    fun `a huge splash stays in a sensible range`() {
        val sim = LiquidSim().apply { target = 0.5f }
        repeat(10) { sim.splash(5f); sim.run(0.05f) }
        assertTrue(sim.sloshAmp <= 9f)
        sim.run(10f)
        assertTrue(sim.isSettled)
    }

    @Test
    fun `droplets fall back in`() {
        val sim = LiquidSim().apply { target = 0.5f }
        sim.run(2f)
        sim.splash(1f)
        assertTrue(sim.dropLife.all { it > 0f })
        sim.run(2f)
        assertTrue(sim.dropLife.all { it <= 0f })
    }

    @Test
    fun `waves are flat when empty and when full`() {
        val sim = LiquidSim()
        assertEquals(0f, sim.waveAmp, 0.001f)
        sim.target = 1f
        sim.run(5f)
        assertEquals(0f, sim.waveAmp, 0.05f)
    }

    @Test
    fun `happiness wears off`() {
        val sim = LiquidSim()
        sim.celebrate()
        assertTrue(sim.isJoyful)
        sim.run(3f)
        assertFalse(sim.isJoyful)
    }

    @Test
    fun `a long pause does not make the physics blow up`() {
        val sim = LiquidSim().apply { target = 0.7f }
        sim.splash(1.6f)
        sim.step(30f)
        sim.run(5f)
        assertEquals(0.7f, sim.level, 0.01f)
    }

    @Test
    fun `milestones are quarters`() {
        assertEquals(0, quarter(0.2499f))
        assertEquals(1, quarter(0.25f))
        assertEquals(2, quarter(0.5f))
        assertEquals(3, quarter(0.99f))
        assertEquals(4, quarter(1f))
    }
}
