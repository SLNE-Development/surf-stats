package dev.slne.surf.stats.microservice.db

import dev.slne.surf.api.core.messages.adventure.key
import dev.slne.surf.stats.api.model.StatEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatWriteSelectionTest {
    private val category = key("minecraft:mined")

    private fun entry(name: String, value: Long): StatEntry {
        return StatEntry(category, key("minecraft:$name"), value)
    }

    private fun stored(vararg values: Pair<String, Long?>): Map<StatId, Long?> {
        return values.associate { (name, value) -> (category to key("minecraft:$name")) to value }
    }

    @Test
    fun `entries without a row are written`() {
        val entries = listOf(entry("stone", 1), entry("dirt", 0))

        assertEquals(entries, entriesToWrite(entries, stored()))
    }

    @Test
    fun `only entries with a different stored value are written`() {
        val entries = listOf(entry("stone", 1), entry("dirt", 5), entry("sand", 2))

        val written = entriesToWrite(entries, stored("stone" to 1, "dirt" to 4, "sand" to 3))

        assertEquals(listOf(entry("dirt", 5), entry("sand", 2)), written)
    }

    @Test
    fun `an unset stored value is written even for zero`() {
        val entries = listOf(entry("stone", 0))

        assertEquals(entries, entriesToWrite(entries, stored("stone" to null)))
    }

    @Test
    fun `nothing is written when nothing changed`() {
        val entries = listOf(entry("stone", 1), entry("dirt", 0))

        val written = entriesToWrite(entries, stored("stone" to 1, "dirt" to 0))

        assertEquals(emptyList<StatEntry>(), written)
    }

    @Test
    fun `the last of duplicate entries decides`() {
        val entries = listOf(entry("stone", 9), entry("stone", 5))

        assertEquals(emptyList<StatEntry>(), entriesToWrite(entries, stored("stone" to 5)))
        assertEquals(listOf(entry("stone", 5)), entriesToWrite(entries, stored("stone" to 9)))
    }

    @Test
    fun `rows of the same key in another category do not count`() {
        val entries = listOf(StatEntry(key("minecraft:used"), key("minecraft:stone"), 1))

        assertEquals(entries, entriesToWrite(entries, stored("stone" to 1)))
        assertEquals(entries, entriesWithoutRow(entries, stored("stone" to 1)))
    }

    @Test
    fun `an existing row needs no category and key even when its value is unset`() {
        val entries = listOf(entry("stone", 1), entry("dirt", 2), entry("sand", 3))

        val missing = entriesWithoutRow(entries, stored("stone" to 7, "dirt" to null))

        assertEquals(listOf(entry("sand", 3)), missing)
    }
}
