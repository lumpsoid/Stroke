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

/** Sizes of a stroke, in pixels. [edgeMargin] is how far letter centres keep from the screen edges. */
data class StrokeMetrics(val innerRadius: Float, val outerRadius: Float, val deadZone: Float, val edgeMargin: Float)

/**
 * Where one stroke's app slots and letter ring sit around the touch point, and what a finger
 * position points at.
 *
 * Apps sit on an inner arc, the likeliest app straight along the arc's centre and the rest
 * alternating outwards. Letters sit on an outer ring over a wider span, narrowed to the part of
 * the ring that is on screen. The arc opens upwards, away from the thumb, tilts towards the
 * middle of the screen near the side edges, and flips downwards when the touch is too close to
 * the top for the letter ring to fit.
 *
 * With an [aim] letter the app arc turns towards that letter, as far as the letter ring's span
 * allows, so sliding straight back in from the letter lands on its likeliest app instead of
 * dragging the finger across the neighbouring letters.
 */
class StrokeGeometry(
    val origin: Vec,
    bounds: Vec,
    val appCount: Int,
    val letters: List<Char>,
    private val metrics: StrokeMetrics,
    aim: Char? = null,
) {
    private val centerAngle: Float
    private val appStep = if (appCount > 1) min(MAX_APP_STEP, APP_SPAN / (appCount - 1)) else MAX_APP_STEP
    private val letterStart: Float
    private val letterStep: Float
    private val appCenter: Float

    init {
        val tilt = (0.5f - (origin.x / bounds.x).coerceIn(0f, 1f)) * QUARTER_TURN
        centerAngle = if (origin.y < metrics.outerRadius) DOWN - tilt else UP + tilt
        val (start, span) = letterArc(bounds)
        letterStep = if (letters.size > 1) span / (letters.size - 1) else 0f
        letterStart = if (letters.size > 1) start else start + span / 2
        val aimIndex = letters.indexOf(aim)
        appCenter = if (aimIndex < 0) centerAngle else aimedCenter(letterAngle(aimIndex), start, span)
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
        return appCenter + steps * appStep
    }

    /**
     * The app arc centre nearest [angle] that keeps every slot within the letter ring's span,
     * which is on screen, so the slots inside it are too. An arc wider than the span is centred
     * on it.
     */
    private fun aimedCenter(angle: Float, start: Float, span: Float): Float {
        val lo = start + (appCount - 1) / 2 * appStep
        val hi = start + span - appCount / 2 * appStep
        return if (lo > hi) (lo + hi) / 2 else angle.coerceIn(lo, hi)
    }

    private fun letterAngle(index: Int) = letterStart + index * letterStep

    /**
     * Start angle and span of the letter ring: up to [LETTER_SPAN] of the on-screen stretch of
     * the ring nearest [centerAngle], centred on it where the screen allows.
     */
    private fun letterArc(bounds: Vec): Pair<Float, Float> {
        val m = metrics.edgeMargin
        fun onScreen(degrees: Int): Boolean {
            val p = origin + Vec.polar(metrics.outerRadius, centerAngle + degrees * ONE_DEGREE)
            return p.x in m..bounds.x - m && p.y in m..bounds.y - m
        }
        val seed = (-HALF_TURN_DEGREES..HALF_TURN_DEGREES).filter(::onScreen).minByOrNull { abs(it) }
            ?: return centerAngle - LETTER_SPAN / 2 to LETTER_SPAN
        var lo = seed
        while (lo > -HALF_TURN_DEGREES && onScreen(lo - 1)) lo--
        var hi = seed
        while (hi < HALF_TURN_DEGREES && onScreen(hi + 1)) hi++
        val from = lo * ONE_DEGREE
        val to = hi * ONE_DEGREE
        val span = min(LETTER_SPAN, to - from)
        return centerAngle + (-span / 2).coerceIn(from, to - span) to span
    }

    private companion object {
        const val UP = (-PI / 2).toFloat()
        const val DOWN = (PI / 2).toFloat()
        const val QUARTER_TURN = (PI / 2).toFloat()
        val MAX_APP_STEP = Math.toRadians(30.0).toFloat()
        val APP_SPAN = Math.toRadians(160.0).toFloat()
        val LETTER_SPAN = Math.toRadians(170.0).toFloat()
        val MIN_LETTER_TOLERANCE = Math.toRadians(10.0).toFloat()
        val ONE_DEGREE = Math.toRadians(1.0).toFloat()
        const val HALF_TURN_DEGREES = 180

        fun angleBetween(a: Float, b: Float) = abs(atan2(sin(a - b), cos(a - b)))
    }
}
