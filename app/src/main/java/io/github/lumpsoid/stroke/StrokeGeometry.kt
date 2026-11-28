package io.github.lumpsoid.stroke

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec(val x: Float, val y: Float) {
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y)
    fun length() = sqrt(x * x + y * y)

    companion object {
        fun polar(radius: Float, angle: Float) = Vec(radius * cos(angle), radius * sin(angle))
    }
}

/** What the finger points at during a stroke. */
sealed interface Target {
    data object None : Target
    data class App(val index: Int) : Target
    data class Letter(val letter: Char) : Target
}

/** Sizes of a stroke, in pixels. */
data class StrokeMetrics(val innerRadius: Float, val outerRadius: Float, val deadZone: Float)

/**
 * Where one stroke's app slots and letter ring sit around the touch point, and what a finger
 * position points at.
 *
 * Apps sit on an inner arc, the likeliest app straight along the arc's centre and the rest
 * alternating outwards. Letters sit on an outer ring over a wider span. The arc opens upwards,
 * away from the thumb, tilts towards the middle of the screen near the side edges, and flips
 * downwards when the touch is too close to the top for the letter ring to fit.
 */
class StrokeGeometry(
    val origin: Vec,
    bounds: Vec,
    val appCount: Int,
    val letters: List<Char>,
    private val metrics: StrokeMetrics,
) {
    private val centerAngle: Float
    private val appStep = if (appCount > 1) min(MAX_APP_STEP, APP_SPAN / (appCount - 1)) else MAX_APP_STEP
    private val letterStep = if (letters.size > 1) LETTER_SPAN / (letters.size - 1) else 0f

    init {
        val tilt = (0.5f - (origin.x / bounds.x).coerceIn(0f, 1f)) * QUARTER_TURN
        centerAngle = if (origin.y < metrics.outerRadius) DOWN - tilt else UP + tilt
    }

    fun appPosition(index: Int) = origin + Vec.polar(metrics.innerRadius, appAngle(index))

    fun letterPosition(index: Int) = origin + Vec.polar(metrics.outerRadius, letterAngle(index))

    fun targetAt(p: Vec): Target {
        val d = p - origin
        val distance = d.length()
        if (distance < metrics.deadZone) return Target.None
        val angle = atan2(d.y, d.x)
        val inLetterBand = distance > (metrics.innerRadius + metrics.outerRadius) / 2
        return if (inLetterBand && letters.isNotEmpty()) letterAt(angle) else appAt(angle)
    }

    private fun appAt(angle: Float): Target {
        if (appCount == 0) return Target.None
        val nearest = (0 until appCount).minBy { angleBetween(angle, appAngle(it)) }
        return if (angleBetween(angle, appAngle(nearest)) <= appStep) Target.App(nearest) else Target.None
    }

    private fun letterAt(angle: Float): Target {
        val nearest = letters.indices.minBy { angleBetween(angle, letterAngle(it)) }
        val tolerance = maxOf(letterStep, MIN_LETTER_TOLERANCE)
        return if (angleBetween(angle, letterAngle(nearest)) <= tolerance) Target.Letter(letters[nearest]) else Target.None
    }

    // Slot 0 on the centre line, then one step right, one left, two right, two left, ...
    private fun appAngle(index: Int): Float {
        val steps = if (index % 2 == 1) (index + 1) / 2 else -index / 2
        return centerAngle + steps * appStep
    }

    private fun letterAngle(index: Int) = centerAngle - LETTER_SPAN / 2 + index * letterStep

    private companion object {
        const val UP = (-PI / 2).toFloat()
        const val DOWN = (PI / 2).toFloat()
        const val QUARTER_TURN = (PI / 2).toFloat()
        val MAX_APP_STEP = Math.toRadians(30.0).toFloat()
        val APP_SPAN = Math.toRadians(160.0).toFloat()
        val LETTER_SPAN = Math.toRadians(170.0).toFloat()
        val MIN_LETTER_TOLERANCE = Math.toRadians(10.0).toFloat()

        fun angleBetween(a: Float, b: Float) = abs(atan2(sin(a - b), cos(a - b)))
    }
}
