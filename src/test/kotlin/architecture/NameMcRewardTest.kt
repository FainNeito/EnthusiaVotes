package architecture

import net.badgersmc.votes.application.NameMcReward
import net.badgersmc.votes.infrastructure.persistence.LocalDatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.Migrations
import net.badgersmc.votes.infrastructure.persistence.SqliteVoteRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Path
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NameMcRewardTest {
    @TempDir
    lateinit var storage: Path

    @Test
    fun `only verified likes unlock a durable cosmetic without recording votes`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repository = SqliteVoteRepository(factory)
        val player = UUID.randomUUID()
        val liked = NameMcReward(repository) { true }

        assertEquals(NameMcReward.Result.NOT_LIKED, NameMcReward(repository) { false }.verify(player))
        assertEquals(NameMcReward.Result.UNAVAILABLE, NameMcReward(repository) { throw IOException() }.verify(player))
        assertFalse(repository.hasNameMcReward(player))
        assertEquals(NameMcReward.Result.UNLOCKED, liked.verify(player))
        val reopened = SqliteVoteRepository(LocalDatabaseFactory(storage.toFile(), "votes.db"))
        assertTrue(reopened.hasNameMcReward(player))
        assertFalse(reopened.recordNameMcReward(player))
        assertEquals(NameMcReward.Result.ALREADY_UNLOCKED, NameMcReward(reopened) { error("No second lookup") }.verify(player))
        assertEquals(0, reopened.getTotalServerVotes())
    }
}
