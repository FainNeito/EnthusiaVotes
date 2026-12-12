package architecture

import net.badgersmc.votes.infrastructure.papi.PlaceholderReadCache
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlaceholderReadCacheTest {
    @Test fun repeatedPlayerReadsExpireAndNeverCacheFailures() {
        var now = 0L
        var calls = 0
        val cache = PlaceholderReadCache<Int> { now }
        val id = UUID.randomUUID()
        assertFailsWith<IllegalStateException> { cache.read(id) { error("offline") } }
        repeat(30) { assertEquals(1, cache.read(id) { ++calls }) }
        assertEquals(2, cache.read(UUID.randomUUID()) { ++calls })
        now += 5_000_000_000L
        assertEquals(3, cache.read(id) { ++calls })
    }
}
