package com.devinetech.mizu.ui.fill

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The physics behind every fill theme: springs for the level, slosh, tilt and squash, plus
 * bubble and splash particles. It's plain Kotlin with primitive fields and arrays, so
 * stepping it 60 times a second allocates nothing.
 *
 * Positions are in "art units": the 100 × 120 box every buddy is drawn in, with y
 * pointing down.
 */
class LiquidSim(seed: Int = 7) {

    private val rnd = Random(seed)

    /** Seconds since start. Drives the waves, the idle bob and the sparkles. */
    var time = 0f
        private set

    // ---- Springs ----

    /** Shown level, 0..1. It can overshoot [target] a little, so it feels like liquid. */
    var level = 0f
        private set
    private var levelV = 0f
    var target = 0f

    private var slosh = 0f
    private var sloshV = 0f

    /** Extra wave height in art units: spikes on each drink, then dies away. */
    var sloshAmp = 0f
        private set

    /** Surface lean, as the height difference (art units) between the middle and an edge. */
    var tilt = 0f
        private set
    private var tiltV = 0f

    /**
     * Where the surface settles when the phone is held at an angle, in the same units as [tilt].
     * Pro's vessels set it from the accelerometer; it stays 0 otherwise, so nothing else changes.
     */
    var phoneTilt = 0f

    /** Squash and stretch: above 0 is short and wide, below 0 is tall and thin. */
    var squash = 0f
        private set
    private var squashV = 0f

    /** Milestone pulse: a short swell that settles back to 0. */
    var pulse = 0f
        private set
    private var pulseV = 0f

    private var joyLeft = 0f

    /** True while the buddy should show its happy face. */
    val isJoyful: Boolean get() = joyLeft > 0f

    private var kickSide = 1f

    // ---- Bubbles ----

    val bubbleX = FloatArray(BUBBLES)
    val bubbleY = FloatArray(BUBBLES)
    val bubbleR = FloatArray(BUBBLES)
    private val bubbleSpeed = FloatArray(BUBBLES)
    private val bubblePhase = FloatArray(BUBBLES)

    // ---- Splash droplets (life <= 0 means unused) ----

    val dropX = FloatArray(DROPS)
    val dropY = FloatArray(DROPS)
    val dropR = FloatArray(DROPS)
    val dropLife = FloatArray(DROPS)
    private val dropVx = FloatArray(DROPS)
    private val dropVy = FloatArray(DROPS)

    init {
        for (i in 0 until BUBBLES) {
            resetBubble(i)
            bubbleY[i] = rnd.nextFloat() * HEIGHT // spread out, so they don't all start together
        }
    }

    /** Where the flat surface sits. Level 0 is just below the feet and level 1 above the head. */
    val surfaceY: Float get() = HEIGHT - level.coerceIn(0f, 1.02f) * (HEIGHT + 4f)

    /** Waves flatten out when nearly empty or nearly full, so no stray ripples show. */
    val waveAmp: Float
        get() {
            val l = level.coerceIn(0f, 1f)
            val edge = smooth(0.005f, 0.06f, l) * smooth(1f, 0.94f, l)
            return (BASE_AMP + sloshAmp) * edge
        }

    /** A drink landed. [strength] is about 0.6 for a small glass and 1.6 for a bottle. */
    fun splash(strength: Float = 1f) {
        val s = strength.coerceIn(0.4f, 2f)
        sloshV += 62f * s
        tiltV += kickSide * 46f * s
        squashV += 2.1f * s
        kickSide = -kickSide

        val y = surfaceY
        for (i in 0 until DROPS) {
            val spread = (i + 0.5f) / DROPS * 2f - 1f
            dropX[i] = 50f + spread * 30f + rnd.nextFloat() * 4f - 2f
            dropY[i] = y - 1f
            dropVx[i] = spread * 24f + rnd.nextFloat() * 10f - 5f
            dropVy[i] = -(46f + rnd.nextFloat() * 42f) * (0.7f + 0.3f * s)
            dropR[i] = 0.9f + rnd.nextFloat() * 1.6f
            dropLife[i] = 1f
        }
    }

    /** 25 / 50 / 75 % (a small pulse) or the finished goal ([big]). */
    fun celebrate(big: Boolean = false) {
        pulseV += if (big) 2.6f else 1.3f
        joyLeft = if (big) 3.2f else 1.8f
    }

    fun step(dtSeconds: Float) {
        // After a long pause (app in background) carry on smoothly instead of jumping.
        var left = dtSeconds.coerceIn(0f, 0.1f)
        while (left > 0f) {
            val dt = if (left > MAX_STEP) MAX_STEP else left
            substep(dt)
            left -= dt
        }
    }

    private fun substep(dt: Float) {
        time += dt

        levelV += ((target - level) * 46f - levelV * 8.6f) * dt
        level += levelV * dt

        // The slosh height follows the spring's energy rather than its position. That way it
        // fades smoothly instead of vanishing each time the spring swings through zero.
        sloshV += (-slosh * SLOSH_K - sloshV * 2.1f) * dt
        slosh += sloshV * dt
        sloshAmp = sqrt(slosh * slosh + sloshV * sloshV / SLOSH_K).coerceAtMost(9f)

        tiltV += (-(tilt - phoneTilt) * 52f - tiltV * 2.0f) * dt
        tilt += tiltV * dt

        squashV += (-squash * 210f - squashV * 8.5f) * dt
        squash += squashV * dt

        pulseV += (-pulse * 130f - pulseV * 9f) * dt
        pulse += pulseV * dt

        if (joyLeft > 0f) joyLeft -= dt

        stepBubbles(dt)
        stepDrops(dt)
    }

    private fun stepBubbles(dt: Float) {
        val top = surfaceY
        val fizz = 1f + sloshAmp * 0.18f // a fresh drink stirs the bubbles up
        for (i in 0 until BUBBLES) {
            bubbleY[i] -= bubbleSpeed[i] * fizz * dt
            bubbleX[i] += sin(time * 2.2f + bubblePhase[i]) * 3.2f * dt
            if (bubbleY[i] < top + bubbleR[i]) resetBubble(i)
        }
    }

    private fun resetBubble(i: Int) {
        bubbleX[i] = 14f + rnd.nextFloat() * 72f
        bubbleY[i] = HEIGHT + rnd.nextFloat() * 24f
        bubbleR[i] = 0.7f + rnd.nextFloat() * rnd.nextFloat() * 2.6f
        bubbleSpeed[i] = 7f + rnd.nextFloat() * 11f + bubbleR[i] * 2f // bigger ones rise faster
        bubblePhase[i] = rnd.nextFloat() * (2 * PI).toFloat()
    }

    private fun stepDrops(dt: Float) {
        for (i in 0 until DROPS) {
            if (dropLife[i] <= 0f) continue
            dropVy[i] += GRAVITY * dt
            dropX[i] += dropVx[i] * dt
            dropY[i] += dropVy[i] * dt
            dropLife[i] -= dt * 0.9f
            if (dropVy[i] > 0f && dropY[i] > surfaceY + 1f) dropLife[i] = 0f // fell back in
        }
    }

    /** True once nothing but the gentle idle wave is moving. */
    val isSettled: Boolean
        get() = abs(target - level) < 0.002f && sloshAmp < 0.05f && abs(squash) < 0.002f &&
            abs(tilt - phoneTilt) < 0.05f && abs(pulse) < 0.002f

    companion object {
        const val WIDTH = 100f
        const val HEIGHT = 120f
        const val BUBBLES = 16
        const val DROPS = 10
        private const val BASE_AMP = 1.7f
        private const val SLOSH_K = 60f
        private const val GRAVITY = 190f
        private const val MAX_STEP = 1f / 120f

        /** Smoothstep. Also works with [from] > [to]. */
        fun smooth(from: Float, to: Float, x: Float): Float {
            val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
