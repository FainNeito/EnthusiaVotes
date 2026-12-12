package net.badgersmc.votes.infrastructure.papi

import java.util.UUID

/** Short-lived display snapshots only. Never use these to authorize a vote or pay a reward. */
internal class PlaceholderReadCache<T : Any>(private val clock: () -> Long = System::nanoTime) {
    private data class Reading<T>(val value: T, val at: Long)
    private val entries = LinkedHashMap<UUID, Reading<T>>(64, 0.75f, true)

    fun read(id: UUID, load: () -> T): T {
        val now = clock()
        synchronized(entries) {
            entries[id]?.let { if (now - it.at < 5_000_000_000L) return it.value }
        }
        // Concurrent requests can miss together. Never hold the global lock during SQL.
        val value = load()
        synchronized(entries) {
            val existing = entries[id]
            if (existing != null && existing.at - now >= 0) return existing.value
            entries[id] = Reading(value, now)
            if (entries.size > 1024) entries.remove(entries.keys.first())
        }
        return value
    }
}
