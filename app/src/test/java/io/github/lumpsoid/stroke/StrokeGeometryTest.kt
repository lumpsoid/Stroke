package io.github.lumpsoid.stroke

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeGeometryTest {
    private val metrics = StrokeMetrics(innerRadius = 100f, outerRadius = 200f, deadZone = 30f)
    private val bounds = Vec(1000f, 2000f)
    private val letters = listOf('A', 'B', 'C')

    private fun geometry(origin: Vec, apps: Int = 6) = StrokeGeometry(origin, bounds, apps, letters, metrics)

    @Test
    fun `likeliest app sits straight above a touch in the middle`() {
        val g = geometry(Vec(500f, 1000f))
        val p = g.appPosition(0)
        assertEquals(500f, p.x, 0.01f)
        assertEquals(900f, p.y, 0.01f)
    }

    @Test
    fun `arc flips downwards near the top`() {
        val g = geometry(Vec(500f, 50f))
        assertTrue(g.appPosition(0).y > 50f)
    }

    @Test
    fun `arc tilts towards the middle near a side edge`() {
        val g = geometry(Vec(0f, 1000f))
        assertTrue(g.appPosition(0).x > 0f)
    }

    @Test
    fun `dead zone points at nothing`() {
        assertEquals(Target.None, geometry(Vec(500f, 1000f)).targetAt(Vec(510f, 990f)))
    }

    @Test
    fun `each app slot is its own target`() {
        val g = geometry(Vec(500f, 1000f))
        for (i in 0 until 6) assertEquals(Target.App(i), g.targetAt(g.appPosition(i)))
    }

    @Test
    fun `outer band points at letters`() {
        val g = geometry(Vec(500f, 1000f))
        letters.forEachIndexed { i, c -> assertEquals(Target.Letter(c), g.targetAt(g.letterPosition(i))) }
    }

    @Test
    fun `pulling away from the arc points at nothing`() {
        val g = geometry(Vec(500f, 1000f))
        assertEquals(Target.None, g.targetAt(Vec(500f, 1080f)))
    }

    @Test
    fun `no apps means no app target`() {
        val g = geometry(Vec(500f, 1000f), apps = 0)
        assertEquals(Target.None, g.targetAt(Vec(500f, 900f)))
    }
}
