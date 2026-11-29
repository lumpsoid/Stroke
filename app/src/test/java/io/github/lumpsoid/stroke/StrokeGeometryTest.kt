package io.github.lumpsoid.stroke

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeGeometryTest {
    private val metrics = StrokeMetrics(innerRadius = 100f, outerRadius = 200f, deadZone = 30f, edgeMargin = 16f)
    private val bounds = Vec(1000f, 2000f)
    private val letters = listOf('A', 'B', 'C')

    private val alphabet = ('A'..'Z').toList()

    private fun geometry(origin: Vec, apps: Int = 6) = StrokeGeometry(origin, bounds, apps, letters, metrics)

    private fun assertLettersOnScreen(g: StrokeGeometry, screen: Vec) {
        g.letters.indices.map(g::letterPosition).forEach {
            assertTrue("$it off a $screen screen", it.x in 16f..screen.x - 16f && it.y in 16f..screen.y - 16f)
        }
    }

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
    fun `letter ring keeps its full span when it fits`() {
        val g = StrokeGeometry(Vec(500f, 1000f), bounds, 6, alphabet, metrics)
        val first = g.letterPosition(0)
        val last = g.letterPosition(alphabet.lastIndex)
        assertEquals(first.y, last.y, 0.01f)
        assertTrue(first.x < 310f && last.x > 690f)
    }

    @Test
    fun `letter ring narrows to fit a screen narrower than itself`() {
        val narrow = Vec(380f, 2000f)
        val g = StrokeGeometry(Vec(190f, 1000f), narrow, 6, alphabet, metrics)
        assertLettersOnScreen(g, narrow)
    }

    @Test
    fun `letter ring stays on screen from the corners`() {
        val narrow = Vec(380f, 800f)
        for (origin in listOf(Vec(0f, 800f), Vec(380f, 800f), Vec(0f, 0f), Vec(380f, 0f), Vec(20f, 400f))) {
            assertLettersOnScreen(StrokeGeometry(origin, narrow, 6, alphabet, metrics), narrow)
        }
    }

    @Test
    fun `narrowed letters are still their own targets`() {
        val narrow = Vec(380f, 2000f)
        val g = StrokeGeometry(Vec(190f, 1000f), narrow, 6, alphabet, metrics)
        alphabet.forEachIndexed { i, c -> assertEquals(Target.Letter(c), g.targetAt(g.letterPosition(i))) }
    }

    @Test
    fun `a letter's likeliest app sits straight in from it`() {
        val origin = Vec(500f, 1000f)
        val g = StrokeGeometry(origin, bounds, 3, alphabet, metrics, aim = 'H')
        val letter = g.letterPosition(alphabet.indexOf('H')) - origin
        val app = g.appPosition(0) - origin
        assertEquals(letter.x / 2, app.x, 0.01f)
        assertEquals(letter.y / 2, app.y, 0.01f)
    }

    @Test
    fun `sliding straight in from a letter keeps it until its app`() {
        val origin = Vec(500f, 1000f)
        val g = StrokeGeometry(origin, bounds, 3, alphabet, metrics, aim = 'H')
        val ray = g.letterPosition(alphabet.indexOf('H')) - origin
        fun along(t: Float) = origin + Vec(ray.x * t, ray.y * t)
        assertEquals(Target.Letter('H'), g.targetAt(along(0.8f)))
        assertEquals(Target.App(0), g.targetAt(along(0.5f)))
    }

    @Test
    fun `an aimed arc that fits the letter ring stays on screen`() {
        val narrow = Vec(380f, 800f)
        for (origin in listOf(Vec(0f, 800f), Vec(380f, 800f), Vec(0f, 0f), Vec(190f, 400f))) {
            for (apps in 1..3) for (aim in alphabet) {
                val g = StrokeGeometry(origin, narrow, apps, alphabet, metrics, aim)
                (0 until apps).map(g::appPosition).forEach {
                    assertTrue("$it off screen from $origin aiming at $aim", it.x in 0f..narrow.x && it.y in 0f..narrow.y)
                }
            }
        }
    }

    @Test
    fun `no apps means no app target`() {
        val g = geometry(Vec(500f, 1000f), apps = 0)
        assertEquals(Target.None, g.targetAt(Vec(500f, 900f)))
    }
}
