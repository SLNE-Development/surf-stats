package dev.slne.surf.stats.microservice.db

import dev.slne.surf.api.core.serializer.adventure.key.SerializableKey
import dev.slne.surf.stats.api.model.StatEntry

internal typealias StatId = Pair<SerializableKey, SerializableKey>

private val StatEntry.id: StatId
    get() = category to key

/**
 * Selects the entries whose row is missing from [storedValues] or holds a different value.
 *
 * Of several entries with the same category and key only the last one counts, because its write
 * would overwrite the others.
 *
 * @param storedValues the stored column value per existing row, `null` for an unset value
 */
internal fun entriesToWrite(
    entries: List<StatEntry>,
    storedValues: Map<StatId, Long?>,
): List<StatEntry> {
    return entries
        .associateBy { it.id }
        .values
        .filter { entry -> storedValues[entry.id] != entry.value }
}

/**
 * Selects the entries that have no row in [storedValues], so their category and key may be unknown.
 */
internal fun entriesWithoutRow(
    entries: List<StatEntry>,
    storedValues: Map<StatId, Long?>,
): List<StatEntry> {
    return entries.filter { it.id !in storedValues }
}
