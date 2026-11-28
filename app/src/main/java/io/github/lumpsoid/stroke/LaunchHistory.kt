package io.github.lumpsoid.stroke

import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow

/**
 * Remembers when each app was launched, on this device only, and ranks apps by how likely they
 * are wanted right now: recent launches count more, and so do launches at this time of day.
 *
 * Stored as one line per app, `key<TAB>millis,millis,...`.
 */
class LaunchHistory(private val file: File, private val zone: ZoneId = ZoneId.systemDefault()) {
    private val launches = mutableMapOf<String, MutableList<Long>>()

    init {
        if (file.exists()) {
            file.forEachLine { line ->
                val parts = line.split('\t')
                if (parts.size == 2) {
                    launches[parts[0]] = parts[1].split(',').mapNotNull(String::toLongOrNull).toMutableList()
                }
            }
        }
    }

    fun record(key: String, at: Long) {
        val times = launches.getOrPut(key) { mutableListOf() }
        times += at
        if (times.size > MAX_PER_APP) times.subList(0, times.size - MAX_PER_APP).clear()
        save()
    }

    /** [items] likeliest first; items with equal scores keep their order. */
    fun <T> rank(items: List<T>, now: Long, key: (T) -> String): List<T> {
        val offset = zone.rules.getOffset(Instant.ofEpochMilli(now)).totalSeconds * 1000L
        val scores = items.associateWith { score(key(it), now, offset) }
        return items.sortedByDescending { scores.getValue(it) }
    }

    private fun score(key: String, now: Long, offset: Long): Double {
        val times = launches[key] ?: return 0.0
        val hourNow = hourOfDay(now, offset)
        return times.sumOf { t ->
            val recency = 0.5.pow((now - t).toDouble() / HALF_LIFE_MS)
            val hours = abs(hourOfDay(t, offset) - hourNow).let { min(it, 24 - it) }
            recency * (1 + HOUR_WEIGHT * exp(-hours * hours / (2 * HOUR_SIGMA * HOUR_SIGMA)))
        }
    }

    // Uses the current UTC offset for past launches too; an hour off across a DST change is fine here.
    private fun hourOfDay(millis: Long, offset: Long) = Math.floorMod(millis + offset, DAY_MS) / HOUR_MS

    private fun save() {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(launches.entries.joinToString("\n") { (key, times) -> "$key\t${times.joinToString(",")}" })
        tmp.renameTo(file)
    }

    private companion object {
        const val MAX_PER_APP = 50
        const val HOUR_MS = 3_600_000.0
        const val DAY_MS = 86_400_000L
        const val HALF_LIFE_MS = 3 * 86_400_000.0
        const val HOUR_WEIGHT = 2.0
        const val HOUR_SIGMA = 1.5
    }
}
