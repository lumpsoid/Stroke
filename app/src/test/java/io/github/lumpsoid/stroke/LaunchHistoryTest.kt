package io.github.lumpsoid.stroke

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.ZoneOffset

class LaunchHistoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val hour = 3_600_000L
    private val day = 24 * hour
    private val now = 100 * day + 9 * hour // 09:00 UTC

    private fun history() = LaunchHistory(tmp.root.resolve("launches.tsv"), ZoneOffset.UTC)

    private fun LaunchHistory.order(vararg keys: String) = rank(keys.toList(), now) { it }

    @Test
    fun `unused apps keep their order`() {
        assertEquals(listOf("a", "b", "c"), history().order("a", "b", "c"))
    }

    @Test
    fun `recent launches outrank old ones`() {
        val h = history()
        h.record("old", now - 20 * day)
        h.record("new", now - 1 * day)
        assertEquals(listOf("new", "old"), h.order("old", "new"))
    }

    @Test
    fun `launches at this time of day outrank other hours`() {
        val h = history()
        h.record("evening", now - day + 12 * hour) // yesterday 21:00
        h.record("morning", now - 2 * day) // two days ago 09:00
        assertEquals(listOf("morning", "evening"), h.order("evening", "morning"))
    }

    @Test
    fun `history survives a restart`() {
        history().record("b", now - hour)
        assertEquals(listOf("b", "a"), history().order("a", "b"))
    }
}
